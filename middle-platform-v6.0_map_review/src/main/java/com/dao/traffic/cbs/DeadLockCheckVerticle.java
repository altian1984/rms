package com.dao.traffic.cbs;

import com.dao.collision3.model.Box3;
import com.dao.collision3.util.LockUtils;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.mapc.AStarShortestPath;
import com.dao.mapc.arithmetic.Agent;
import com.dao.mapc.arithmetic.ConflictBasedSearch;
import com.dao.mapc.arithmetic.NodePoint;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.dto.CachedSiteMapDTO;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.Relation;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.MapMemory;
import com.dao.model.path.JamModel;
import com.dao.model.path.TrafficJamRelation;
import com.dao.task.TaskDispatcher;
import com.dao.task.TaskPathService;
import com.dao.task.TaskService;
import com.dao.task.entity.TaskProcess;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogService;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.cbs.model.*;
import com.dao.traffic.cbs.util.CycleFinder;
import com.dao.traffic.cbs.util.DependencyAnalyzer;
import com.dao.util.*;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.DeploymentOptions;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.io.StringWriter;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;


@Slf4j
public class DeadLockCheckVerticle extends AbstractVerticle {

    RMSLogService rmsLogService;

    Map<Integer, ExpiringUniqueList<ConflictRelation>> conflictCircularBufferMap = new HashMap<>();

    Map<String, Long> deadLockTimestamp = new HashMap<>();

    @Override
    public void start() throws Exception {
        super.start();
        this.rmsLogService = new RMSLogService();
        this.rmsLogService.setLog(log);
        this.initPeriod();
    }

    @Override
    public void stop() throws Exception {
        super.stop();
    }

    private long lastCalcTime = 0;
    private void initPeriod() {
        CBSManager.getCBSVertx().setPeriodic(500, id -> {
            if (System.currentTimeMillis() - this.lastCalcTime > 60) {
                doTask();
                this.lastCalcTime = System.currentTimeMillis();
            }
        });
    }

    private AdjacencyMatrixGraph adjacencyMatrixGraph = new AdjacencyMatrixGraph();

    private void doTask() {
        CommonSiteMemoryManager commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        if (commonSiteMemoryManager == null) {
            return;
        }
        MatrixMapService mapService = SpringUtil.getBean(MatrixMapService.class);
        if (mapService == null) {
            return;
        }

        boolean isSiteLock = commonSiteMemoryManager.isSystemLock();
        if (isSiteLock) {
            Set<Integer> siteIds = commonSiteMemoryManager.getSiteIds();
            for (Integer siteId : siteIds) {
                Boolean flagMapOrDefault = CBSData.conflictBasedSearchEffectFlagMap.getOrDefault(siteId, false);
                if (flagMapOrDefault) {
                    doDeadLockTask(commonSiteMemoryManager, siteId);
                }
            }
        }
    }

    private void doDeadLockTask(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId) {
        // 1. 检查死锁
        List<List<String>> deadLockCycles = new ArrayList<>();

        // TODO: 锁格的死锁检查没有维护好数据
//        try {
//            deadLockCycles = checkDeadLock(commonSiteMemoryManager, siteId);
//            //this.rmsLogService.debug(siteId, "find deadlock by conflict relation[{}]", Util.GSON.toJson(deadLockCycles));
//        } catch (Exception e) {
//            this.rmsLogService.debug(siteId, "check deadlock by conflict relation error", e);
//        }

        // Set<String> vehicleUniqueIds = checkVehiclePathInArea(commonSiteMemoryManager, siteId);

        List<List<String>> deadLockCyclesByPath = new ArrayList<>();
        try {
            deadLockCyclesByPath = checkDeadLockByVehiclePath(commonSiteMemoryManager, siteId);
           // this.rmsLogService.debug(siteId, "find deadlock by path relation [{}]", Util.GSON.toJson(deadLockCyclesByPath));
        } catch (Exception e) {
            this.rmsLogService.debug(siteId, "check deadlock by path relation error", e);
        }

        // 3. 合并死锁
        List<List<String>> allDeadLockCycles = new ArrayList<>();
        allDeadLockCycles.addAll(deadLockCycles);
        allDeadLockCycles.addAll(deadLockCyclesByPath);

        boolean isAllVehicleParticipate = isAllVehicleParticipate(siteId); // 是否所有车都参与计算
        if (isAllVehicleParticipate) {
            handleDeadLockByMapId(commonSiteMemoryManager, siteId, allDeadLockCycles);
        }
        else {
            handleDeadLockCycles(commonSiteMemoryManager, siteId, allDeadLockCycles, deadLockCyclesByPath);
        }
    }

    private void handleDeadLockByMapId(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId, List<List<String>> allDeadLockCycles) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

        if (!allDeadLockCycles.isEmpty()) {
            Set<String> deadLockMapIds = new HashSet<>();
            for (List<String> deadLockCycle : allDeadLockCycles) {
                for (String vehicleUniqueId : deadLockCycle) {
                    PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                    if (pathActionTask != null) {
                        deadLockMapIds.add(pathActionTask.getMatrixMapId());
                    }
                }
            }

            this.rmsLogService.debug(siteId, "check deadlock, mapId[{}] has heavy traffic", deadLockMapIds);

            HashMap<String, List<String>> vehicleIdsByMapId = new HashMap<>();
            for (String deadLockMapId : deadLockMapIds) {
                List<String> vehicleIds = pathActionTaskMap.values().stream().filter(pathActionTask -> StringUtils.equals(pathActionTask.getMatrixMapId(), deadLockMapId)).map(PathActionTask::getVehicleUniqueId).collect(Collectors.toList());
                vehicleIdsByMapId.put(deadLockMapId, vehicleIds);
                this.rmsLogService.debug(siteId, "check deadlock, mapId[{}] has vehicle[{}]", deadLockMapId, vehicleIds);
            }

            for (String deadLockMapId : deadLockMapIds) {
                List<String> vehicleIds = vehicleIdsByMapId.get(deadLockMapId);
                if (CollectionUtils.isEmpty(vehicleIds)) {
                    continue;
                }
                publishDeadlock(siteId, deadLockMapId, vehicleIds);
//
//                String deadLockCycleStr = String.join(",", vehicleIds);
//                this.rmsLogService.debug(siteId, "check deadlock mapId[{}] key[{}]", deadLockMapId, deadLockCycleStr);
//                Long lastDeadLockTimestamp = deadLockTimestamp.get(deadLockCycleStr);
//                Integer triggerInterval = getTriggerInterval(siteId);
//
//                if (lastDeadLockTimestamp != null && System.currentTimeMillis() - lastDeadLockTimestamp < triggerInterval) {
//                    this.rmsLogService.debug(siteId, "skip deadlock key[{}]", deadLockCycleStr);
//                    continue;
//                }
//                this.rmsLogService.debug(siteId,"siteId:{} start to handle deadlock:[{}]", siteId, deadLockCycleStr);
//
//                try {
//                    CBSSolution cbsSolution = handleDeadLock(commonSiteMemoryManager, siteId, vehicleIds);
//                    if (cbsSolution != null) {
//                        // 2.2 构建vehicleTask
//                        buildVehicleTask(cbsSolution, commonSiteMemory);
//                    } else {
//                        this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS path solution is null", siteId);
//                    }
//
//
//                } catch (Exception e) {
//                    StringWriter sw = new StringWriter();
//                    String stackTrace = sw.toString();
//                    this.rmsLogService.debug(siteId, "handle deadlock error, deadLockCycle[{}], detail [{}]", deadLockCycleStr, stackTrace );
//                } finally {
//                    deadLockTimestamp.put(deadLockCycleStr, System.currentTimeMillis());
//                }
            }

        }
    }

    private void publishDeadlock(Integer siteId, String deadLockMapId, List<String> vehicleIds) {
        // 1. 检查是否存在死锁记录
        DeadLockRecord deadLockRecord = CBSData.cbsConflictRelationMap.get(deadLockMapId);
        if (deadLockRecord != null) {
            // 2. 检查是否存在死锁记录
            boolean passTime = System.currentTimeMillis() - deadLockRecord.getCreateTime() < 1000 * 60;
            if (!deadLockRecord.isFinish() && passTime) {
                return;
            }
        }

        deadLockRecord = new DeadLockRecord();
        deadLockRecord.setSiteId(siteId);
        deadLockRecord.setMapId(deadLockMapId);
        deadLockRecord.setVehicleUniqueIds(vehicleIds);
        deadLockRecord.setCreateTime(System.currentTimeMillis());
        deadLockRecord.setFinish(false);
        CBSData.cbsConflictRelationMap.put(deadLockMapId, deadLockRecord);

        this.rmsLogService.debug(siteId, "handleDeadLockByMapId, mapId[{}]增加死锁记录 - vehicles[{}]", deadLockMapId, vehicleIds);

        if (!CBSData.deadLockResolveVerticleMap.containsKey(deadLockMapId)) {
            DeploymentOptions deploymentOptions = new DeploymentOptions().setWorker(true);
            deploymentOptions.setWorkerPoolName(CBSManager.dynamic_path_Key);

            DeadLockResolveVerticle deadLockResolveVerticle = new DeadLockResolveVerticle();
            deadLockResolveVerticle.setSiteId(siteId);
            deadLockResolveVerticle.setMapId(deadLockMapId);
            CBSData.deadLockResolveVerticleMap.put(deadLockMapId, deadLockResolveVerticle);
            CBSManager.getCBSVertx().deployVerticle(deadLockResolveVerticle, deploymentOptions);

            this.rmsLogService.debug(siteId, "handleDeadLockByMapId, mapId[{}] add verticle", deadLockMapId);
        } else {
            this.rmsLogService.debug(siteId, "handleDeadLockByMapId, mapId[{}] verticle exists", deadLockMapId);
        }
    }

    private void handleDeadLockCycles(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId, List<List<String>> allDeadLockCycles, List<List<String>> deadLockCyclesByPath) {
        // 4. 合并死锁, 并去重
        allDeadLockCycles = CycleFinder.removeDuplicateCycles(allDeadLockCycles);
        allDeadLockCycles = CycleFinder.mergeLists(allDeadLockCycles);

        // this.rmsLogService.debug(siteId, "merge deadlock and result[{}]", Util.GSON.toJson(deadLockCyclesByPath));

        // 5. 如果两个环形锁，是相邻的，则合并
        // 遍历allDeadLockCycles，查看是否有相邻的环形锁
        while (true) {
            int mergeCount = 0;
            List<List<String>> newDeadLockCycles = new ArrayList<>();
            for (List<String> deadLockCycle : allDeadLockCycles) {
                boolean isMerge = false;

                for (int j = 0; j < deadLockCycle.size(); j++) {
                    String nodeId = deadLockCycle.get(j);
                    for (List<String> newDeadLockCycle : newDeadLockCycles) {
                        for (String tmpNodeId : newDeadLockCycle) {
                            if (this.adjacencyMatrixGraph.areAdjacent(nodeId, tmpNodeId)) {
                                // 合并
                                newDeadLockCycle.addAll(deadLockCycle);
                                isMerge = true;
                                break;
                            }
                        }
                    }
                    if (isMerge) {
                        break;
                    }
                }

                if (!isMerge) {
                    newDeadLockCycles.add(deadLockCycle);
                } else {
                    mergeCount++;
                }
            }

            allDeadLockCycles = newDeadLockCycles;
            if (isConflictBasedSearchDebug(siteId)) {
                this.rmsLogService.debug(siteId, "merge adjacent deadlock and result[{}]", Util.GSON.toJson(allDeadLockCycles));
            }

            if (mergeCount == 0) {
                break;
            }
        }

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        // 2. 处理死锁
        if (isConflictBasedSearchDebug(siteId)) {
            this.rmsLogService.debug(siteId, "handle deadlock, deadlock size[{}]", allDeadLockCycles.size());
        }

        if (!CollectionUtils.isEmpty(allDeadLockCycles)) {
            for (List<String> deadLockCycle : allDeadLockCycles) {
                // 判断deadLockCycle内有id在vehicleUniqueIds内
//                boolean isIn = false;
//                for (String vehicleUniqueId : deadLockCycle) {
//                    if (vehicleUniqueIds.contains(vehicleUniqueId)) {
//                        isIn = true;
//                        break;
//                    }
//                }

                if (CollectionUtils.isEmpty(deadLockCycle)) {
                    continue;
                }

                String vehicleUniqueId = deadLockCycle.get(0);
                PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskMap().get(vehicleUniqueId);
                if (pathActionTask == null) {
                    continue;
                }
                String deadLockMapId = pathActionTask.getMatrixMapId();
                publishDeadlock(siteId, deadLockMapId, deadLockCycle);

//                if (true) {
//                    // 2.1 处理死锁
//                    String deadLockCycleStr = String.join(",", deadLockCycle);
//                    this.rmsLogService.debug(siteId, "check deadlock key[{}]", deadLockCycleStr);
//                    Long lastDeadLockTimestamp = deadLockTimestamp.get(deadLockCycleStr);
//                    Integer triggerInterval = getTriggerInterval(siteId);
//
//                    if (lastDeadLockTimestamp != null && System.currentTimeMillis() - lastDeadLockTimestamp < triggerInterval) {
//                        this.rmsLogService.debug(siteId, "skip deadlock key[{}]", deadLockCycleStr);
//                        continue;
//                    }
//                    this.rmsLogService.debug(siteId,"siteId:{} start to handle deadlock:[{}]", siteId, deadLockCycleStr);
//
//                    try {
//                        CBSSolution cbsSolution = handleDeadLock(commonSiteMemoryManager, siteId, deadLockCycle);
//                        if (cbsSolution != null) {
//                            // 2.2 构建vehicleTask
//                            buildVehicleTask(cbsSolution, commonSiteMemory);
//                        } else {
//                            this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS path solution is null", siteId);
//                        }
//
//
//                    } catch (Exception e) {
//                        StringWriter sw = new StringWriter();
//                        String stackTrace = sw.toString();
//                        this.rmsLogService.debug(siteId, "handle deadlock error, deadLockCycle[{}], detail [{}]", deadLockCycleStr, stackTrace );
//                    } finally {
//                        deadLockTimestamp.put(deadLockCycleStr, System.currentTimeMillis());
//                    }
//                }
            }
        }
    }


    /**
     * Checks for deadlocks within a specific site identified by the given site ID.
     * This method is called periodically to monitor the system and detect potential deadlocks.
     *
     * @param siteId The unique identifier of the site to check for deadlocks.
     */
    private List<List<String>> checkDeadLock(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId) {

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (commonSiteMemory == null) {
            return Collections.emptyList();
        }
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

        TrafficJamRelation trafficJamRelation = CBSData.trafficJamRelationMap.get(siteId);

        if (isConflictBasedSearchDebug(siteId)) {
            this.rmsLogService.debug(siteId,"siteId:{} start to check deadlock, TrafficJamRelation data[{}] ", siteId, Util.GSON.toJson(trafficJamRelation));
        }
        if (trafficJamRelation == null) {
            return Collections.emptyList();
        }
        Map<String, List<JamModel>> pathJamMap = trafficJamRelation.getPathJamMap();

        if (pathJamMap == null || pathJamMap.isEmpty()) {
            return Collections.emptyList();
        }
        pathJamMap.keySet().retainAll(pathActionTaskMap.keySet());

        List<BlockRelation> blockRelationList = LockPriorityVerticle.getBlockRelations(pathJamMap);
        List<List<String>> cycles = CycleFinder.findCycles(blockRelationList);
        for (List<String> cycle : cycles) {
            List<String> uniqueList = new ArrayList<>(new HashSet<>(cycle));
            if (uniqueList.size() > 1) {
                this.rmsLogService.debug(siteId,"siteId:{} find cycle deadlock:[{}]", siteId, String.join(",", uniqueList));
            }
            // 将cycle设置为uniqueList
            cycle.clear();
            cycle.addAll(uniqueList);
        }
        return cycles;
    }

    private List<List<String>> checkDeadLockByVehiclePath(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (commonSiteMemory == null) {
            return Collections.emptyList();
        }

        Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

        this.adjacencyMatrixGraph = new AdjacencyMatrixGraph();
        Map<String, List<JamModel>> pathJamMap = new HashMap<>();

        // 1. 遍历vehicleInfoMap，记录每个小车的位置
        Map<String, String> locationVehicleMap = new HashMap<>();
        for (VehicleInfo vehicleInfo : vehicleInfoMap.values()) {
            String vehicleUniqueId = vehicleInfo.getId();
            String currentLocationId = vehicleInfo.getCurrentLocationId();
            locationVehicleMap.put(currentLocationId, vehicleUniqueId);
        }

        // 遍历vehicleInfoMap，判断是否有死锁
        for (VehicleInfo vehicleInfo : vehicleInfoMap.values()) {
            String vehicleUniqueId = vehicleInfo.getId();
            String currentMapId = vehicleInfo.getCurrentMapId();
            String currentLocationId = vehicleInfo.getCurrentLocationId();
            String nextLocationId = null;

            PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
            if (pathActionTask != null) {
                List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                if (!CollectionUtils.isEmpty(orderNodes)) {
                    String tmpLocationId = null;
                    for (OrderNode orderNode : orderNodes) {
                        if (orderNode.isReleased()) {
                            tmpLocationId = orderNode.getNodePosition().getLocationId();
                            continue;
                        }
                        if (StringUtils.equals(currentLocationId, tmpLocationId)){
                            nextLocationId = orderNode.getNodePosition().getLocationId();
                        }
                        break;
                    }

                    // 相邻的两个点都放入adjacencyMatrixGraph
                    for (int i = 0; i < orderNodes.size() - 1; i++) {
                        OrderNode node1 = orderNodes.get(i);
                        OrderNode node2 = orderNodes.get(i + 1);
                        this.adjacencyMatrixGraph.addEdge(node1.getNodeId(), node2.getNodeId());
                    }
                }
            }

            // 被堵住了
            if (nextLocationId != null) {
                String vehicleUniqueIdInLocation = locationVehicleMap.get(nextLocationId);
                if (vehicleUniqueIdInLocation != null) {
                    JamModel jamModel = new JamModel();
                    jamModel.setVehicleUniqueId(vehicleUniqueIdInLocation);
                    jamModel.setJamScore(1);
                    List<JamModel> jamModels = pathJamMap.computeIfAbsent(vehicleUniqueId, k -> new ArrayList<>());
                    jamModels.add(jamModel);
                }
            }
        }

        List<BlockRelation> blockRelationList = LockPriorityVerticle.getBlockRelations(pathJamMap);
        List<List<String>> cycles = CycleFinder.findCycles(blockRelationList);
        for (List<String> cycle : cycles) {
            List<String> uniqueList = new ArrayList<>(new HashSet<>(cycle));
            if (uniqueList.size() > 1) {
                this.rmsLogService.debug(siteId,"siteId:{} find path cycle deadlock:[{}]", siteId, String.join(",", uniqueList));
            }
            // 将cycle设置为uniqueList
            cycle.clear();
            cycle.addAll(uniqueList);
        }
        return cycles;

    }

    private Set<String> checkVehiclePathInArea(CommonSiteMemoryManager commonSiteMemoryManager,Integer siteId) {
        // 有一个区域，判断区域内的车辆是否存在死锁

        // TODO：获取区域
        LockCell areaLockCell = new LockCell();

        //区域，
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

        Set<String> vehicleUniqueIds = new HashSet<>();
        if (!CollectionUtils.isEmpty(pathActionTaskMap)) {
            Collection<PathActionTask> pathActionTasks = pathActionTaskMap.values();
            for (PathActionTask pathActionTask : pathActionTasks) {
                String vehicleUniqueId = pathActionTask.getVehicleUniqueId();
                // 找pathActionTask的锁格
                List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                for (OrderNode orderNode : orderNodes) {
                    Map<LockLevel, LockCell> otherLevelLock = orderNode.getOtherLevelLock();
                    for (LockCell lockCell: otherLevelLock.values()) {
                        boolean intersect = LockUtils.isShapeIntersect(new Box3(lockCell), new Box3(areaLockCell));
                        if (intersect) {
                            vehicleUniqueIds.add(vehicleUniqueId);
                        }
                    }
                }
            }
        }
        return vehicleUniqueIds;
    }

    private CBSSolution handleDeadLock(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId, List<String> vehicleUniqueIds) {

        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, PathActionTask> pathActionTaskMap = siteMemory.getPathActionTaskMap();
        Map<String, VehicleInfo> vehicleInfoMap = siteMemory.getVehicleInfoMap();
        MatrixMapService mapService = SpringUtil.getBean(MatrixMapService.class);
        if (mapService == null) {
            this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, mapService is null", siteId);
            return null;
        }

        if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {
            ExpiringUniqueList<ConflictRelation> expiringUniqueList = conflictCircularBufferMap.computeIfAbsent(siteId, k -> new ExpiringUniqueList<>());

            ConflictRelation conflictRelation = new ConflictRelation();
            for (String vehicleUniqueId : vehicleUniqueIds) {
                VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicleUniqueId);
                if (vehicleInfo == null) {
                    continue;
                }
                String nodeId = vehicleInfo.getCurrentLocationId();
                ConflictRelation.VehicleConflictLocationInfo conflictLocationInfo = new ConflictRelation.VehicleConflictLocationInfo(vehicleUniqueId, nodeId);
                conflictRelation.addVehicleConflictLocationInfo(conflictLocationInfo);
            }

            boolean isAdd = expiringUniqueList.add(conflictRelation, 30, TimeUnit.SECONDS);
            if (!isAdd) {
                this.rmsLogService.debug(siteId,"siteId:{} add conflictRelation failed", siteId);
                return null;
            }
        }
        this.rmsLogService.debug(siteId,"siteId:{} add conflictRelation success, vehicleUniqueIds[{}]", siteId, Util.GSON.toJson(vehicleUniqueIds));

        CachedSiteMapDTO cachedSiteMapDTO = MapMemory.cachedSiteMapDTOMap.get(siteId);
        Layout layout = cachedSiteMapDTO.getMap();
        MatrixMap matrixMap = null;
        VehicleInfo vInfo = null;

        List<Agent> agents = new ArrayList<>();
        Map<String, PathActionTask> solutionPathActionTaskMap = new HashMap<>();
        Map<String, List<String>> heavyVehicleBlockLocationsMap = new HashMap<>();

        TaskPathService taskPathService = SpringUtil.getBean(TaskPathService.class);
        if (taskPathService == null) {
            this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, TaskPathService is null", siteId);
            return null;
        }

        // 对vehicleUniqueIds进行CBS算法
        if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {

            for (int i = 0; i < vehicleUniqueIds.size(); i++) {
                String vehicleUniqueId = vehicleUniqueIds.get(i);
                VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicleUniqueId);
                PathActionTask currentPathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                if (currentPathActionTask == null) {
                    continue;
                }
                String startNodeId = currentPathActionTask.getOrderNodes().get(0).getNodePosition().getLocationId();
                // 找到currentPathActionTask最后一个Release的点作为起始点
                for (int j = currentPathActionTask.getOrderNodes().size() - 1; j >= 0; j--) {
                    OrderNode orderNode = currentPathActionTask.getOrderNodes().get(j);
                    if (Boolean.TRUE.equals(orderNode.isReleased())) {
                        startNodeId = orderNode.getNodePosition().getLocationId();
                        break;
                    }
                }

                PathActionTask pathActionTask = getVehicleTarget(vehicleUniqueId, startNodeId, vehicleInfo.getDirection(), siteId);
                if (pathActionTask == null) {
                    this.rmsLogService.debug(siteId,"siteId:{} getVehicleTarget failed, vehicleUniqueId[{}]", siteId, vehicleUniqueId);
                    continue;
                }
                solutionPathActionTaskMap.put(vehicleUniqueId, pathActionTask);

                Agent agent = new Agent(vehicleUniqueId);
                String goalNodeId = pathActionTask.getTargetLocationId();

                SysCell startCell = layout.getSysCellMap().get(startNodeId);
                SysCell goalCell = layout.getSysCellMap().get(goalNodeId);

                VehicleModel vehicleModel = siteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                matrixMap = mapService.getVehicleLocationMap(vehicleModel, goalCell);

                agent.setStartNodeId(startNodeId);
                agent.setGoalNodeId(goalNodeId);
                agent.setStart(new com.dao.mapc.arithmetic.Point(startCell.getX(), startCell.getY()));
                agent.setGoal(new com.dao.mapc.arithmetic.Point(goalCell.getX(), goalCell.getY()));
                agent.setEmpty(true);
                // 重车
                if (!CollectionUtils.isEmpty(vehicleInfo.getContainers())) {
                    // 遍历vehicleInfo的containers
                    int loadCount = 0;
                    for (Container container : vehicleInfo.getContainers()) {
                        if (!"0".equals(container.getLoadCode())) {
                            loadCount++;
                        }
                    }
                    if (loadCount > 0) {
                        agent.setEmpty(false);
                    }
                }

                List<String> heavyVehicleBlockLocations = taskPathService.getHeavyVehicleBlockLocations(siteMemory, currentPathActionTask.getTaskId(), vehicleUniqueId, matrixMap);
                heavyVehicleBlockLocationsMap.put(vehicleUniqueId, heavyVehicleBlockLocations);

                agents.add(agent);
                vInfo = vehicleInfo;
            }
        }

        this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS agents[{}]", siteId, Util.GSON.toJson(agents));

        if (matrixMap == null) {
            this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, matrixMap is null", siteId);
            return null;
        }

        AStarShortestPath starShortestPath = taskPathService.getAStarShortest(matrixMap, vInfo,0, Constant.DEFAULT);
        GraphMap graphMap = starShortestPath.getGraphMap();
        Map<String, Line> lineDataMap = TaskPathService.getStringLineMap(starShortestPath);
        String lineJson = JsonUtils.toJson(lineDataMap);
        String agentJson = JsonUtils.toJson(agents);

        Set<String> mapStorageLocationIds = getMapStorageLocationIds(siteMemory);
        Double coefficientOfEmptyVehicleInStorage = getCoefficientOfEmptyVehicleInStorage(siteId);
        Double coefficientOfHeavyVehicleInStorage = getCoefficientOfHeavyVehicleInStorage(siteId);

        try {
            long startTime = System.currentTimeMillis();
            // 获取参数 singleSearchCountLimit
            Integer singleSearchCountLimit = getSingleSearchCountLimit(siteId);
            ConflictBasedSearch conflictBasedSearch = new ConflictBasedSearch(graphMap, agents, heavyVehicleBlockLocationsMap, mapStorageLocationIds,
                    coefficientOfEmptyVehicleInStorage, coefficientOfHeavyVehicleInStorage, singleSearchCountLimit);
            // 获取参数 searchTimeLimit
            Integer searchTimeLimit = getSearchTimeLimit(siteId);
            conflictBasedSearch.setSearchTimeLimit(searchTimeLimit);
            Map<String, List<NodePoint>> solution = conflictBasedSearch.findSolution();

            long endTime = System.currentTimeMillis();
            this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS path solution cost time[{}]ms", siteId, endTime - startTime);

            if (CollectionUtils.isEmpty(solution)) {
                // 没有找到解决方案
                this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS path solution is null. vehicleUniqueIds[{}]", siteId, Util.GSON.toJson(vehicleUniqueIds));
                if (isConflictBasedSearchDebug(siteId)) {
                    this.rmsLogService.debug(siteId, "lineJson:[{}]", lineJson);
                    this.rmsLogService.debug(siteId, "agentJson:[{}], \n heavyVehicleBlockLocationsMap[{}], \n mapStorageLocationIds[{}], coefficientOfEmptyVehicleInStorage[{}], coefficientOfHeavyVehicleInStorage[{}]",
                            agentJson,
                            Util.GSON.toJson(heavyVehicleBlockLocationsMap),
                            Util.GSON.toJson(mapStorageLocationIds),
                            coefficientOfEmptyVehicleInStorage,
                            coefficientOfHeavyVehicleInStorage);
                }

                return null;
            } else {
                this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS path solution[{}]", siteId, Util.GSON.toJson(solution));
            }

            Map<String, List<NodePointDependency>> dependencies = DependencyAnalyzer.analyzeDependencies(solution);
            if (CollectionUtils.isEmpty(dependencies)) {
                this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS path solution dependencies is empty", siteId);
            }
            else
            {
                if (isConflictBasedSearchDebug(siteId)) {
                    this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS path solution dependencies[{}]", siteId, Util.GSON.toJson(dependencies));
                }
            }

            String solutionId = siteId + "_" + System.currentTimeMillis();
            Map<String, AStarPathDTO> aStarPathDTOMap = new HashMap<>();

            for (String agentId : solution.keySet()) {
                List<String> pathLocationIds = new ArrayList<>();
                List<Relation > relations = new ArrayList<>();
                for (NodePoint point : solution.get(agentId)) {
                    if (pathLocationIds.isEmpty()) {
                        pathLocationIds.add(point.getNodeId());
                    }
                    else {
                        if (!pathLocationIds.contains(point.getNodeId())) {
                            pathLocationIds.add(point.getNodeId());
                            relations.add(point.getPreRelation());
                        }
                    }
                }
                AStarPathDTO aStarPathDTO = new AStarPathDTO(pathLocationIds,relations);

                aStarPathDTO.setCbsSolutionId(solutionId);
                aStarPathDTOMap.put(agentId,aStarPathDTO);
            }

            // 保存solution和aStarPathDTOMap
            CBSSolution cbsSolution = new CBSSolution(solutionId, solution, aStarPathDTOMap);
            cbsSolution.setPathActionTaskMap(solutionPathActionTaskMap);
            cbsSolution.setDependencies(dependencies);
            cbsSolution.setCreateTime(System.currentTimeMillis());

            this.rmsLogService.debug(siteId,"siteId:{} handleDeadLock, CBS cbsSolution[{}]", siteId, Util.GSON.toJson(cbsSolution));

            CBSData.cbsSolutionMap.put(solutionId,cbsSolution);

            Set<String> shouldRemovedKey = new HashSet<>();
            for (CBSSolution s : CBSData.cbsSolutionMap.values()) {
                // 获取参数 validityPeriodOfTheSolution
                Integer validityPeriodOfTheSolution = getValidityPeriodOfTheSolution(siteId);
                if (System.currentTimeMillis() - s.getCreateTime() > validityPeriodOfTheSolution * 60000) {
                    shouldRemovedKey.add(s.getSolutionID());
                }
            }
            for (String key : shouldRemovedKey) {
                CBSData.cbsSolutionMap.remove(key);
            }

            return cbsSolution;

        } catch (Exception e) {
            this.rmsLogService.debug(siteId, "siteId:{} handleDeadLock, CBS path solution error[{}], detail[{}]", siteId, e.getMessage(), LogUtil.getExceptionStackTrace(e));

            if (isConflictBasedSearchDebug(siteId)) {
                this.rmsLogService.debug(siteId, "lineJson:[{}]", lineJson);
                this.rmsLogService.debug(siteId, "agentJson:[{}], \n heavyVehicleBlockLocationsMap[{}], \n mapStorageLocationIds[{}], coefficientOfEmptyVehicleInStorage[{}], coefficientOfHeavyVehicleInStorage[{}]",
                        agentJson,
                        Util.GSON.toJson(heavyVehicleBlockLocationsMap),
                        Util.GSON.toJson(mapStorageLocationIds),
                        coefficientOfEmptyVehicleInStorage,
                        coefficientOfHeavyVehicleInStorage);
            }
        }

        return null;
    }

    // 获取目标点的
    private PathActionTask getVehicleTarget(String vehicleId,String currentLocationId,Integer currentAngle,Integer siteId) {
        TaskDispatcher taskDispatcher = SpringUtil.getBean(TaskDispatcher.class);
        assert taskDispatcher != null;
        return taskDispatcher.getStepTaskTarget(vehicleId, currentLocationId, currentAngle, siteId);
    }

    // build任务的
    private void buildVehicleTask(CBSSolution cbsSolution, CommonSiteMemory commonSiteMemory) {
        TaskDispatcher taskDispatcher = SpringUtil.getBean(TaskDispatcher.class);
        assert taskDispatcher != null;

        for (String vehicleId : cbsSolution.getSolution().keySet()) {
            PathActionTask pathActionTask = cbsSolution.getPathActionTaskMap().get(vehicleId);
            AStarPathDTO aStarPathDTO = cbsSolution.getaStarPathDTOMap().get(vehicleId);
            pathActionTask.setCbsSolutionId(cbsSolution.getSolutionID());
            taskDispatcher.buildStepTaskTarget(pathActionTask, aStarPathDTO, vehicleId, commonSiteMemory);
            String pathIds = "";
            if (aStarPathDTO != null) {
                pathIds = String.join(",", aStarPathDTO.getPathLocationIds());
            }
            addTaskLog(pathActionTask.getTaskId(), vehicleId, pathActionTask.getVehicleType(), pathActionTask.getVehicleModel(), commonSiteMemory.getSiteId(), cbsSolution.getSolutionID(), pathIds);
        }
    }

    // 获取参数 coefficientOfEmptyVehicleInStorage
    public Double getCoefficientOfEmptyVehicleInStorage(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "cbsCoefficientOfEmptyVehicleInStorage", 0.2);
    }

    // 获取参数 coefficientOfHeavyVehicleInStorage
    public Double getCoefficientOfHeavyVehicleInStorage(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "cbsCoefficientOfHeavyVehicleInStorage", 2.0);
    }

    public Set<String> getMapStorageLocationIds(CommonSiteMemory commonSiteMemory) {
        return commonSiteMemory.getCellStorageMap().keySet();
    }

    public Integer getTriggerInterval(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "triggerInterval", 8000);
    }

    public boolean isConflictBasedSearchDebug(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        if (formTemplateService == null) {
            return false;
        }
        return formTemplateService.getParamValue(siteId, "All", "isConflictBasedSearchDebug", true);
    }

    public boolean isAllVehicleParticipate(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        if (formTemplateService == null) {
            return true;
        }
        return formTemplateService.getParamValue(siteId, "All", "allVehicleParticipate", true);
    }

    // 获取参数 searchTimeLimit
    public Integer getSearchTimeLimit(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "searchTimeLimit", 30000);
    }

    // 获取参数 singleSearchCountLimit
    public Integer getSingleSearchCountLimit(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "singleSearchCountLimit", 50000);
    }

    // 获取参数 validityPeriodOfTheSolution
    public Integer getValidityPeriodOfTheSolution(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "validityPeriodOfTheSolution", 60);
    }

    public void addTaskLog(String taskId, String vehicleCode,String vehicleType,String vehicleModel, Integer siteId, String solutionId, String pathLocationIds) {
        TaskService taskService = SpringUtil.getBean(TaskService.class);
        assert taskService != null;
        List<Object> arguments = new ArrayList<>();
        arguments.add(solutionId);
        arguments.add(pathLocationIds);
        taskService.formatTaskLog(taskId,vehicleCode,vehicleType,vehicleModel,siteId, TaskProcess.CBS_REEXECUTED.toString(),TaskProcess.CBS_REEXECUTED.getName(), TaskProcess.CBS_REEXECUTED.getDesc(), arguments);
    }


}
