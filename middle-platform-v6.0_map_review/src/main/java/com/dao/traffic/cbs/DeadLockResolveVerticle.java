package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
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
import com.dao.task.TaskDispatcher;
import com.dao.task.TaskPathService;
import com.dao.task.TaskService;
import com.dao.task.entity.TaskProcess;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.cbs.model.*;
import com.dao.traffic.cbs.util.DependencyAnalyzer;
import com.dao.util.*;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.io.StringWriter;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * @author Mireille
 * @date 2025 09
 */
@Slf4j
public class DeadLockResolveVerticle extends AbstractVerticle {

    RMSLogService rmsLogService;

    String mapId;

    Integer siteId;

    Map<Integer, ExpiringUniqueList<ConflictRelation>> conflictCircularBufferMap = new HashMap<>();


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

    private void doTask() {

        // this.rmsLogService.debug(siteId, "siteId[{}] mapId[{}] doTask", siteId, mapId);

        CommonSiteMemoryManager commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        if (commonSiteMemoryManager == null) {
            return;
        }

        DeadLockRecord deadLockRecord = CBSData.cbsConflictRelationMap.get(this.mapId);
        if (deadLockRecord == null) {
            // this.rmsLogService.debug(siteId, "siteId[{}] mapId[{}] deadLockRecord is null", siteId, mapId);
            return;
        }
        List<String> vehicleIds = deadLockRecord.getVehicleUniqueIds();
        if (CollectionUtils.isEmpty(vehicleIds)) {
            this.rmsLogService.debug(siteId, "siteId[{}] mapId[{}] vehicleIds is empty", siteId, mapId);
            return;
        }
        if (deadLockRecord.isFinish()) {
            this.rmsLogService.debug(siteId, "siteId[{}] mapId[{}] deadLockRecord is finish", siteId, mapId);
            CBSData.cbsConflictRelationMap.remove(this.mapId);
            return;
        }

        boolean isSuccess = handleDeadLockByMapId(commonSiteMemoryManager, vehicleIds);
        if (isSuccess) {
            deadLockRecord.setFinish(true);
        }
    }

    Map<String, Long> deadLockTimestamp = new HashMap<>();

    private boolean handleDeadLockByMapId(CommonSiteMemoryManager commonSiteMemoryManager, List<String> vehicleIds) {

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (CollectionUtils.isEmpty(vehicleIds)) {
            return true;
        }
        String deadLockCycleStr = String.join(",", vehicleIds);
        this.rmsLogService.debug(siteId, "view deadlock, mapId[{}] key[{}]", this.mapId, deadLockCycleStr);
        Long lastDeadLockTimestamp = deadLockTimestamp.get(deadLockCycleStr);
        Integer triggerInterval = getTriggerInterval(siteId);

        if (lastDeadLockTimestamp != null && System.currentTimeMillis() - lastDeadLockTimestamp < triggerInterval) {
            this.rmsLogService.debug(siteId, "mapId[{}] skip deadlock key[{}]", this.mapId, deadLockCycleStr);
            return false;
        }

        this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] start to handle deadlock:[{}]", siteId, this.mapId, deadLockCycleStr);

        try {
            CBSSolution cbsSolution = handleDeadLock(commonSiteMemoryManager, siteId, vehicleIds);
            if (cbsSolution != null) {
                // 2.2 构建vehicleTask
                buildVehicleTask(cbsSolution, commonSiteMemory);
                return true;
            } else {
                this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, CBS path solution is null", siteId, mapId);
            }

        } catch (Exception e) {
            StringWriter sw = new StringWriter();
            String stackTrace = sw.toString();
            this.rmsLogService.debug(siteId, "mapId[{}] handle deadlock error, deadLockCycle[{}], detail [{}]", this.mapId, deadLockCycleStr, stackTrace );
        } finally {
            deadLockTimestamp.put(deadLockCycleStr, System.currentTimeMillis());
        }
        return false;
    }

    public Integer getTriggerInterval(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "triggerInterval", 8000);
    }

    private CBSSolution handleDeadLock(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId, List<String> vehicleUniqueIds) {

        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, PathActionTask> pathActionTaskMap = siteMemory.getPathActionTaskMap();
        Map<String, VehicleInfo> vehicleInfoMap = siteMemory.getVehicleInfoMap();
        MatrixMapService mapService = SpringUtil.getBean(MatrixMapService.class);
        if (mapService == null) {
            this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, mapService is null", siteId, mapId);
            return null;
        }


        CachedSiteMapDTO cachedSiteMapDTO = MapMemory.cachedSiteMapDTOMap.get(siteId);
        Layout layout = cachedSiteMapDTO.getMap();
        MatrixMap matrixMap = null;
        VehicleInfo vInfo = null;

        List<Agent> agents = new ArrayList<>();
        Map<String, PathActionTask> solutionPathActionTaskMap = new HashMap<>();
        Map<String, List<String>> heavyVehicleBlockLocationsMap = new HashMap<>();

        TaskPathService taskPathService = SpringUtil.getBean(TaskPathService.class);
        if (taskPathService == null) {
            this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, TaskPathService is null", siteId, mapId);
            return null;
        }

        // 对vehicleUniqueIds进行CBS算法
        if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {

            for (int i = 0; i < vehicleUniqueIds.size(); i++) {
                String vehicleUniqueId = vehicleUniqueIds.get(i);
                VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicleUniqueId);
                String currentLocationId = vehicleInfo.getCurrentLocationId();

                PathActionTask currentPathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                if (currentPathActionTask == null) {
                    this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, currentPathActionTask is null, vehicleUniqueId[{}]", siteId, mapId, vehicleUniqueId);
                    continue;
                }

                // 先看，正在行走点位。
                List<OrderNode> releasedAndNotFinishedOrderNodes = new ArrayList<>();
                for (int j = currentPathActionTask.getOrderNodes().size() - 1; j >= 0; j--) {
                    OrderNode orderNode = currentPathActionTask.getOrderNodes().get(j);
                    boolean isReleased = Boolean.TRUE.equals(orderNode.isReleased());
                    boolean isNotFinish = !ActionState.FINISHED.equals(orderNode.getActionState());
                    if (isReleased && isNotFinish) {
                        releasedAndNotFinishedOrderNodes.add(orderNode);
                    }
                }

                String startNodeId = currentLocationId;
                if (!releasedAndNotFinishedOrderNodes.isEmpty()) {
                    if (releasedAndNotFinishedOrderNodes.size() == 1) {
                        startNodeId = releasedAndNotFinishedOrderNodes.get(0).getNodePosition().getLocationId();
                    }
                    else {
                        startNodeId = releasedAndNotFinishedOrderNodes.get(releasedAndNotFinishedOrderNodes.size() - 1).getNodePosition().getLocationId();
                    }
                }

                PathActionTask pathActionTask = getVehicleTarget(vehicleUniqueId, startNodeId, vehicleInfo.getDirection(), siteId);
                if (pathActionTask == null) {
                    this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] getVehicleTarget failed, vehicleUniqueId[{}]", siteId, mapId, vehicleUniqueId);
                    continue;
                }

                solutionPathActionTaskMap.put(vehicleUniqueId, pathActionTask);

                Agent agent = new Agent(vehicleUniqueId);
                String goalNodeId = pathActionTask.getTargetLocationId();

                boolean isStartEmpty = StringUtils.isEmpty(startNodeId);
                boolean isGoalEmpty = StringUtils.isEmpty(goalNodeId);
                if (isStartEmpty || isGoalEmpty) {
                    this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, startNodeId or goalNodeId is empty, vehicleUniqueId[{}]", siteId, mapId, vehicleUniqueId);
                    continue;
                }
                if (startNodeId.equals(goalNodeId)) {
                    this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, startNodeId and goalNodeId are same, vehicleUniqueId[{}]", siteId, mapId, vehicleUniqueId);
                    continue;
                }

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

        this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, CBS agents[{}]", siteId, mapId, Util.GSON.toJson(agents));

        if (matrixMap == null) {
            this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, matrixMap is null", siteId, mapId);
            return null;
        }

        if (agents.size() > 6) {
            this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, CBS agents size[{}] is too large", siteId, mapId, agents.size());
            return null;
        }

        try {
            AStarShortestPath starShortestPath = taskPathService.getAStarShortest(matrixMap, vInfo,0, Constant.DEFAULT);
            GraphMap graphMap = starShortestPath.getGraphMap();

            Map<String, Line> lineDataMap = TaskPathService.getStringLineMap(starShortestPath);
            String lineJson = JsonUtils.toJson(lineDataMap);
            String agentJson = JsonUtils.toJson(agents);

            Set<String> mapStorageLocationIds = getMapStorageLocationIds(siteMemory);
            Double coefficientOfEmptyVehicleInStorage = getCoefficientOfEmptyVehicleInStorage(siteId);
            Double coefficientOfHeavyVehicleInStorage = getCoefficientOfHeavyVehicleInStorage(siteId);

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
            this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, CBS path solution cost time[{}]ms", siteId, mapId, endTime - startTime);

            String solutionId = siteId + "_" + System.currentTimeMillis();
            if (isConflictBasedSearchDebug(siteId)) {
                this.rmsLogService.debug(siteId, "solutionId[{}] mapId[{}] lineJson:[{}]", solutionId, mapId, lineJson);
                this.rmsLogService.debug(siteId, "solutionId[{}], agentJson:[{}], \n heavyVehicleBlockLocationsMap[{}], \n mapStorageLocationIds[{}], coefficientOfEmptyVehicleInStorage[{}], coefficientOfHeavyVehicleInStorage[{}]",
                        solutionId,
                        agentJson,
                        Util.GSON.toJson(heavyVehicleBlockLocationsMap),
                        Util.GSON.toJson(mapStorageLocationIds),
                        coefficientOfEmptyVehicleInStorage,
                        coefficientOfHeavyVehicleInStorage);
            }

            if (CollectionUtils.isEmpty(solution)) {
                // 没有找到解决方案
                this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, CBS path solution is null. vehicleUniqueIds[{}]", siteId, mapId, Util.GSON.toJson(vehicleUniqueIds));
                return null;
            } else {
                this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, CBS原始解[{}]", siteId, mapId, Util.GSON.toJson(solution));
            }

            Map<String, List<NodePointDependency>> dependencies = DependencyAnalyzer.analyzeDependencies(solution);
            if (CollectionUtils.isEmpty(dependencies)) {
                this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, CBS path solution dependencies is empty", siteId, mapId);
            }
            else
            {
                if (isConflictBasedSearchDebug(siteId)) {
                    this.rmsLogService.debug(siteId,"siteId:{} mapId[{}] handleDeadLock, CBS path solution dependencies[{}]", siteId, mapId, Util.GSON.toJson(dependencies));
                }
            }

            Map<String, AStarPathDTO> aStarPathDTOMap = new HashMap<>();

            for (String agentId : solution.keySet()) {
                List<String> pathLocationIds = new ArrayList<>();
                List<Relation> relations = new ArrayList<>();
                for (int i = 0; i < solution.get(agentId).size(); i++) {
                    NodePoint nodePoint = solution.get(agentId).get(i);
                    if (i == 0) {
                        pathLocationIds.add(nodePoint.getNodeId());
                    }
                    else {
                        if (nodePoint.getPreRelation() != null) {
                            pathLocationIds.add(nodePoint.getNodeId());
                            relations.add(nodePoint.getPreRelation());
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
            cbsSolution.setUpdateTime(System.currentTimeMillis());

            this.rmsLogService.debug(siteId,"siteId:{} mapId:{} handleDeadLock, CBS工程解[{}]", siteId, mapId, Util.GSON.toJson(cbsSolution));

            CBSData.cbsSolutionMap.put(solutionId,cbsSolution);

            if (!CollectionUtils.isEmpty(CBSData.cbsSolutionMap)) {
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
            }
            return cbsSolution;

        } catch (Exception e) {
            this.rmsLogService.debug(siteId, "siteId:{} mapId:{} handleDeadLock, CBS path solution error[{}], detail[{}]", siteId, mapId, e.getMessage(), LogUtil.getExceptionStackTrace(e));

//            if (isConflictBasedSearchDebug(siteId)) {
//                this.rmsLogService.debug(siteId, "lineJson:[{}]", lineJson);
//                this.rmsLogService.debug(siteId, "agentJson:[{}], \n heavyVehicleBlockLocationsMap[{}], \n mapStorageLocationIds[{}], coefficientOfEmptyVehicleInStorage[{}], coefficientOfHeavyVehicleInStorage[{}]",
//                        agentJson,
//                        Util.GSON.toJson(heavyVehicleBlockLocationsMap),
//                        Util.GSON.toJson(mapStorageLocationIds),
//                        coefficientOfEmptyVehicleInStorage,
//                        coefficientOfHeavyVehicleInStorage);
//            }
        }

        return null;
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

    // 获取目标点的
    private PathActionTask getVehicleTarget(String vehicleId,String currentLocationId,Integer currentAngle,Integer siteId) {
        TaskDispatcher taskDispatcher = SpringUtil.getBean(TaskDispatcher.class);
        assert taskDispatcher != null;
        return taskDispatcher.getStepTaskTarget(vehicleId, currentLocationId, currentAngle, siteId);
    }

    public Set<String> getMapStorageLocationIds(CommonSiteMemory commonSiteMemory) {
        return commonSiteMemory.getCellStorageMap().keySet();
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

    public void addTaskLog(String taskId, String vehicleCode,String vehicleType,String vehicleModel, Integer siteId, String solutionId, String pathLocationIds) {
        TaskService taskService = SpringUtil.getBean(TaskService.class);
        assert taskService != null;
        List<Object> arguments = new ArrayList<>();
        arguments.add(solutionId);
        arguments.add(pathLocationIds);
        taskService.formatTaskLog(taskId,vehicleCode,vehicleType,vehicleModel,siteId, TaskProcess.CBS_REEXECUTED.toString(),TaskProcess.CBS_REEXECUTED.getName(), TaskProcess.CBS_REEXECUTED.getDesc(), arguments);
    }

    public boolean isConflictBasedSearchDebug(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        if (formTemplateService == null) {
            return false;
        }
        return formTemplateService.getParamValue(siteId, "All", "isConflictBasedSearchDebug", true);
    }

    // 获取参数 validityPeriodOfTheSolution
    public Integer getValidityPeriodOfTheSolution(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "validityPeriodOfTheSolution", 60);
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

    public String getMapId() {
        return mapId;
    }

    public void setMapId(String mapId) {
        this.mapId = mapId;
    }

    public Integer getSiteId() {
        return siteId;
    }

    public void setSiteId(Integer siteId) {
        this.siteId = siteId;
    }
}
