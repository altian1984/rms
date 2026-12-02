package com.dao.traffic.cbs;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.lock.LockCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.mapc.TMap;
import com.dao.mapc.model.DynamicPathCostModel;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.SysCell;
import com.dao.matrixMap.entity.logic.Elevator;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.AbstractStepTaskHandler;
import com.dao.task.TaskPathService;
import com.dao.task.TaskService;
import com.dao.task.entity.VehicleTask;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.traffic.TrafficTaskService;
import com.dao.traffic.cbs.util.ExponentialBackoff;
import com.dao.util.NullSafeConcurrentMap;
import com.dao.util.SpringUtil;
import com.hazelcast.map.impl.MapService;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.util.*;

/**
 * @author Jie.Tan
 * @date 2025/6/28 13:57
 */
@Slf4j
public class VehiclePathOptimizerVerticle extends AbstractVerticle {

    RMSLogService rmsLogService;

    public void start() throws Exception {
        super.start();
        this.rmsLogService = new RMSLogService();
        this.rmsLogService.setLog(log);
        this.initPeriod();
    }

    public void stop() throws Exception {
        super.stop();
    }

    private long lastCalcTime = 0;
    private void initPeriod() {
        CBSManager.getCBSVertx().setPeriodic(50, id -> {
            if (System.currentTimeMillis() - this.lastCalcTime > 60) {
                doTask();
                this.lastCalcTime = System.currentTimeMillis();
            }
        });
    }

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
                boolean on = CBSData.newDynamicPathFlagMap.getOrDefault(siteId, false);
                if (!CBSManager.siteTimeInfluenceMap.containsKey(siteId)) {
                    TMap tMap = new TMap();
                    tMap.setSiteId(siteId);
                    CBSManager.siteTimeInfluenceMap.put(siteId, tMap);
                }

                if (on) {

                    long viewTime = System.currentTimeMillis();

                    try {
                        synchronizeVehicleData(commonSiteMemoryManager.getSiteMemory(siteId), viewTime);
                    }
                    catch (Exception e) {
                        this.rmsLogService.error(siteId, "小车路径优化,同步路径异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
                    }

                    try {
                        long startTime = System.currentTimeMillis();
                        doCalcPath(commonSiteMemoryManager, siteId, viewTime);
                        long endTime = System.currentTimeMillis();
                        if (endTime - startTime > 100) {
                            this.rmsLogService.trace(siteId, "小车路径优化计算耗时[{}]", endTime - startTime);
                        }
                    }
                    catch (Exception e) {
                        this.rmsLogService.error(siteId, "小车路径优化异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
                    }
                }
                else {
                    this.rmsLogService.trace(siteId, "小车路径优化开关[{}]", "未开启");
                    TMap tMap = CBSManager.siteTimeInfluenceMap.get(siteId);
                    tMap.getNodeStayMap().clear();
                }
            }
        }
    }

    private void synchronizeVehicleData(CommonSiteMemory commonSiteMemory, long viewTime) {

        Integer siteId = commonSiteMemory.getSiteId();
        DynamicPathCostModel dynamicPathCostModel = CBSManager.dynamicPathCostModelMap.computeIfAbsent(siteId, k -> new DynamicPathCostModel());

        Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

        Map<String, Boolean> vehicleSyncLockMap = new HashMap<>();
        Map<String, DynamicPathCostModel.VehicleAndAngle> vehicleBodyLocationMap = new NullSafeConcurrentMap<>();
        Map<String, List<DynamicPathCostModel.VehicleAndAngle>> vehiclePathLocationMap = new NullSafeConcurrentMap<>();

        for (Map.Entry<String, VehicleInfo> entry : vehicleInfoMap.entrySet()) {

            // 同步本体
            String vehicleId = entry.getKey();
            VehicleInfo vehicleInfo = entry.getValue();
            String currentLocationId = vehicleInfo.getCurrentLocationId();
            DynamicPathCostModel.VehicleAndAngle vehicleAndAngle = new DynamicPathCostModel.VehicleAndAngle();
            vehicleAndAngle.setVehicleId(vehicleId);
            vehicleAndAngle.setAngle(vehicleInfo.getDirection());

            if (currentLocationId == null) {
                continue;
            }

            dynamicPathCostModel.getVehicleBodyLocationMap().put(currentLocationId, vehicleAndAngle);

            PathActionTask pathActionTask = pathActionTaskMap.get(vehicleId);
            if (pathActionTask == null) {
                continue;
            }

            List<OrderNode> orderNodes = pathActionTask.getOrderNodes();

            // 同步任务路径
            int nodeCount = 0;
            for (OrderNode node : orderNodes) {
                if (node.isReleased()) {
                    continue;
                }
                nodeCount++;
                if (nodeCount > getViewFuturePathCount(siteId)) {
                    break;
                }

                String nodeLocation = node.getNodePosition().getLocationId();
                int nodeAngle = node.getAngle();
                DynamicPathCostModel.VehicleAndAngle vehiclePathAndAngle = new DynamicPathCostModel.VehicleAndAngle();
                vehiclePathAndAngle.setAngle(nodeAngle);
                vehiclePathAndAngle.setVehicleId(vehicleId);

                List<DynamicPathCostModel.VehicleAndAngle> vehicleAndAngleList = vehiclePathLocationMap.computeIfAbsent(nodeLocation,  k -> new ArrayList<>());
                vehicleAndAngleList.add(vehiclePathAndAngle);
            }

            // 同步锁格
            for (OrderNode node : orderNodes) {
                if (!node.isReleased()) {
                    String areaCode = node.getAreaCode();
                    boolean isSyncLock = vehicleSyncLockMap.getOrDefault(areaCode, false);
                    if (!isSyncLock) {
                        TrafficGeometricService trafficGeometricService = SpringUtil.getBean(TrafficGeometricService.class);
                        if (trafficGeometricService != null) {
                            GeometricSys3 geometricSys = trafficGeometricService.getGeometricSys(siteId, areaCode);
                            if (geometricSys != null) {
                                List<LockCell> allLockedCells = geometricSys.getAllLockedCells();
                                for (LockCell lockCell : allLockedCells) {
                                    String locationId = lockCell.getLocationId();
                                    int lockAngle = Math.round(lockCell.getGeoModel().getAngle());
                                    DynamicPathCostModel.VehicleAndAngle vehicleLockAndAngle = new DynamicPathCostModel.VehicleAndAngle();
                                    vehicleLockAndAngle.setVehicleId(lockCell.getVehicleUniqueId());
                                    vehicleLockAndAngle.setAngle(lockAngle);
                                    if (locationId != null && !locationId.isEmpty()) {
                                        vehicleBodyLocationMap.put(locationId, vehicleLockAndAngle);
                                    }
                                }
                                vehicleSyncLockMap.put(areaCode, true);
                                break;
                            }
                        }
                    }
                }
            }
        }
        dynamicPathCostModel.setVehicleBodyLocationMap(vehicleBodyLocationMap);
        dynamicPathCostModel.setVehiclePathLocationMap(vehiclePathLocationMap);

        dynamicPathCostModel.setVehicle_lock_priority_weight_a(getVehicleLockPriorityWeightA(siteId));
        dynamicPathCostModel.setConflict_cost_weight_b(getConflictCostWeightB(siteId));
        dynamicPathCostModel.setRecalc_time_weight_c(getRecalcTimeWeightC(siteId));
        dynamicPathCostModel.setTurningCostAtStartPoint(getTurningCostAtStartPoint(siteId));
        dynamicPathCostModel.setTurningCostWhileMoving(getTurningCostWhileMoving(siteId));
        dynamicPathCostModel.setBodyBlockCost(getBodyBlockCost(siteId));
        dynamicPathCostModel.setLockBlockCost(getLockBlockCost(siteId));
        dynamicPathCostModel.setPathBlockCost(getPathBlockCost(siteId));
        dynamicPathCostModel.setSameCostCoefficient(getSameCostNew(siteId));
        dynamicPathCostModel.setOppositeCostCoefficient(getOppositeCostNew(siteId));
        dynamicPathCostModel.setIntersectCostCoefficient(getIntersectCost(siteId));
        dynamicPathCostModel.setViewFuturePathCount(getViewFuturePathCount(siteId));
    }


    // 任务重算时间map
    private static Map<String, Long> taskReCalcTimeMap = new HashMap<>();

    private void doCalcPath(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId, long viewTime) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

        // 初始化Map，记录车辆的避让分数
        Map<String, Integer> vehicleTimeScoreMap = new NullSafeConcurrentMap<>();
        List<String> vehicleIds = new ArrayList<>();
        Map<String, Integer> stayCostMap = new HashMap<>();

        Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
        for (Map.Entry<String, VehicleInfo> entry : vehicleInfoMap.entrySet()) {
            String vehicleId = entry.getKey();
            VehicleInfo vehicleInfo = entry.getValue();
            vehicleIds.add(vehicleId);
            PathActionTask pathActionTask = pathActionTaskMap.get(vehicleId);

            if (pathActionTask == null) {
                vehicleTimeScoreMap.put(vehicleId, 0);
                stayCostMap.put(vehicleId, 0);
                continue;
            }

            int cost = (int) calculateYieldScoreAndAdjustCost(siteId, vehicleInfo, pathActionTask, vehicleInfoMap, pathActionTaskMap);
            vehicleTimeScoreMap.put(vehicleId, cost);

            int stayCost = checkVehicleWorkingStatus(vehicleInfo, pathActionTask);
            stayCostMap.put(vehicleId, stayCost);
        }

        TMap tMap = CBSManager.siteTimeInfluenceMap.get(siteId);
        tMap.getNodeStayMap().putAll(stayCostMap);

        // 根据避让分数对车辆进行排序，分数越高越优先
        vehicleIds.sort(Comparator.comparingInt(vehicleTimeScoreMap::get).reversed());

        long startTime = System.currentTimeMillis();
        int limitTime = getCalculationTimeLimit(siteId);

        Map<String, AStarPathDTO> aStarPathDTOMap = new NullSafeConcurrentMap<>();
        // 遍历排序后的车辆列表，为每个车计算新的路径，并且当时间超过limitTime停止计算
        for (String vehicleId : vehicleIds) {

            if (System.currentTimeMillis() - startTime > limitTime) {
                break;
            }
            // Attempt to recalculate path for the vehicle
//            AStarPathDTO aStarPathDTO = recalculateVehiclePath(vehicleInfoMap.get(vehicleId), pathActionTaskMap.get(vehicleId), commonSiteMemory);
//            if (aStarPathDTO != null && !CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
//                aStarPathDTOMap.put(vehicleId, aStarPathDTO);
//            }
            Integer score = vehicleTimeScoreMap.get(vehicleId);
            if (score < 8_000) {
                // 暂不重算
                continue;
            }

            VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicleId);
            PathActionTask pathActionTask = pathActionTaskMap.get(vehicleId);

            if (taskReCalcTimeMap.containsKey(pathActionTask.getTaskId())) {
                if (System.currentTimeMillis() - taskReCalcTimeMap.get(pathActionTask.getTaskId()) < getVehicleRecalculationInterval(siteId)) {
                    // 暂不重算
                    continue;
                }
            }

            String locationId = null;
            Integer direction = null;

            OrderNode firstUnreleasedNode = null;
            boolean isReleaseLockTagSet = false; // 已经设置了releaseLock标签
            for (int i = 0; i < pathActionTask.getOrderNodes().size(); i++) {
                OrderNode orderNode = pathActionTask.getOrderNodes().get(i);
                if (!orderNode.isReleased()) {
                    if (i > 0) {
                        OrderNode preNode = pathActionTask.getOrderNodes().get(i - 1);
                        locationId = preNode.getNodePosition().getLocationId();
                        direction = preNode.getAngle();
                        if (orderNode.isReleaseLock()) {
                            isReleaseLockTagSet = true;
                            break;
                        }
                        orderNode.setReleaseLock(true);
                        orderNode.getReleaseLockViewTime().set(viewTime);
                        orderNode.getAdditional().put("releaseLockTime", System.currentTimeMillis());
                        firstUnreleasedNode = orderNode;
                    }
                    break;
                }
            }

            if (isReleaseLockTagSet) {
                continue;
            }

//            for (OrderNode orderNode : pathActionTask.getOrderNodes()) {
//                if (!orderNode.isReleased()) {
//                    locationId = orderNode.getNodePosition().getLocationId();
//                    direction = orderNode.getAngle();
//                    orderNode.setReleaseLock(true);
//                    orderNode.getAdditional().put("releaseLockTime", System.currentTimeMillis());
//                    break;
//                }
//            }

            if (locationId == null || direction == null) {
                continue;
            }

            // 发送NoChangeDTO
            VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
            vehicleNoChangeDTO.setTaskId(pathActionTask.getTaskId());
            vehicleNoChangeDTO.setSiteId(vehicleInfo.getSiteId());
            vehicleNoChangeDTO.setVehicleCode(vehicleInfo.getVehicleCode());
            vehicleNoChangeDTO.setVehicleUniqueId(vehicleInfo.getId());
            vehicleNoChangeDTO.setVehicleModel(vehicleInfo.getVehicleModel());

            // 设置重算点位
            vehicleNoChangeDTO.setSpecifyRecalculationLocationId(locationId);
            vehicleNoChangeDTO.setSpecifyRecalculationDirection(direction);

            // 再检查一下 releaseLockViewTime 是否过期
            long releaseLockViewTime = firstUnreleasedNode.getReleaseLockViewTime().get();
            if (releaseLockViewTime != viewTime) {
                firstUnreleasedNode.setReleaseLock(false);
                continue;
            }

            TrafficTaskService trafficTaskService = SpringUtil.getBean(TrafficTaskService.class);
            assert trafficTaskService != null;
            trafficTaskService.reExecuting(vehicleNoChangeDTO);
            taskReCalcTimeMap.put(pathActionTask.getTaskId(), System.currentTimeMillis());
        }

        // aStarPathDTOMap 是在规定时间内算出来的路径
        // 遍历aStarPathDTOMap，将路径信息写入pathActionTaskMap
    }


    /**
     * Calculates the yield score for a vehicle and adjusts its path cost based on special conditions.
     * Special conditions: idle state, and prolonged lock failure.
     * @return The updated vehicle object with calculated yield score and adjusted path cost.
     */
    private double calculateYieldScoreAndAdjustCost(Integer siteId, VehicleInfo vehicleInfo, PathActionTask pathActionTask, Map<String, VehicleInfo> vehicleInfoMap, Map<String, PathActionTask> pathActionTaskMap ) {

        int pathCount = getViewFuturePathCount(siteId);
        // 1. 计算此车的锁格优先级
        int lockPriority = vehicleInfo.getLockPriority();

        // 2. 计算冲突成本。 冲突有三种情况，相同、相对、相交。 要找到前面的车，判断前车的角度和行驶角度
        double conflictCost = 0;
        // 找到第一个没有release的OrderNode
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();

        int searchIndex = 0;
        for (OrderNode node : orderNodes) {
            if (!node.isReleased()) {
                // 置信度 = (pathCount - searchIndex) / pathCount
                double confidence = (double) (pathCount - searchIndex) / pathCount;
                double nodeConflictCost = getNodeConflictCost(siteId, vehicleInfo, pathActionTask, vehicleInfoMap, pathActionTaskMap, node);
                conflictCost += nodeConflictCost * confidence;

                searchIndex++;
                if (searchIndex >= pathCount) {
                    break;
                }
            }
        }

        // 3. 计算时间成本
        long timeSinceLastRecalc = System.currentTimeMillis() - vehicleInfo.getPathCalculateTime();
        long actualRecalcDuration = Math.min(timeSinceLastRecalc, getMaxRecalculationDuration(siteId));

        return conflictCost * getConflictCostWeightB(siteId)
                - lockPriority * getVehicleLockPriorityWeightA(siteId)
                + actualRecalcDuration * getRecalcTimeWeightC(siteId);
    }

    private double getNodeConflictCost(Integer siteId, VehicleInfo vehicleInfo, PathActionTask pathActionTask, Map<String, VehicleInfo> vehicleInfoMap, Map<String, PathActionTask> pathActionTaskMap, OrderNode firstUnreleasedNode) {
        double conflictCost = 0;
        if (firstUnreleasedNode != null) {
            String nodeId = firstUnreleasedNode.getNodeId();
            String areaCode = firstUnreleasedNode.getAreaCode();
            int firstUnreleasedNodeAngle = firstUnreleasedNode.getAngle();

            // 根据firstUnreleasedNode，找到OrderEdge，判断行驶角度
            // 找到前车, 先找本体
            for (Map.Entry<String, VehicleInfo> entry : vehicleInfoMap.entrySet()) {

                VehicleInfo vehicle = entry.getValue();
                if (StringUtils.equals(vehicle.getCurrentNaviId(), nodeId)) {
                    Integer preVehicleDirection = vehicle.getNaviDirection();
                    Integer vehicleDirection  = vehicleInfo.getNaviDirection();
                    // 计算角度差
                    conflictCost = getConflictCost(siteId, preVehicleDirection, vehicleDirection);
                    break;
                }
            }

            // 再找锁格
            TrafficGeometricService trafficGeometricService = SpringUtil.getBean(TrafficGeometricService.class);
            if (trafficGeometricService != null) {
                GeometricSys3 geometricSys = trafficGeometricService.getGeometricSys(siteId, areaCode);
                if (geometricSys!= null) {
                    List<LockCell> allLockedCells = geometricSys.getAllLockedCells();
                    // 找出点位是nodeId的锁格
                    for (LockCell lockCell : allLockedCells) {
                        if (StringUtils.equals(lockCell.getNodeId(), nodeId)) {
                            // TODO: 锁格角度
                            int openAngle = (int) lockCell.getOpenAngle();
                            conflictCost = getConflictCost(siteId, openAngle, firstUnreleasedNodeAngle);
                            break;
                        }
                    }
                }
            }

            // 最后是路径. 遍历其他车的任务
            for (PathActionTask otherTask: pathActionTaskMap.values()) {
                if (StringUtils.equals(otherTask.getTaskId(), pathActionTask.getTaskId())) {
                    continue;
                }
                for(OrderNode orderNode: otherTask.getOrderNodes()) {
                    if (orderNode.isReleased()) {
                        continue;
                    }
                    String otherNodeId = orderNode.getNodeId();
                    if (StringUtils.equals(otherNodeId, nodeId)) {
                        // 再看两个点的角度差
                        Integer otherVehicleDirection = orderNode.getAngle();
                        Integer vehicleDirection  = firstUnreleasedNode.getAngle();
                        conflictCost = getConflictCost(siteId, otherVehicleDirection, vehicleDirection);
                    }
                }
            }
        }
        return conflictCost;
    }

    private double getConflictCost(Integer siteId, Integer otherVehicleDirection, Integer vehicleDirection) {
        double conflictCost = 0;
        int angleDiff = Math.abs(otherVehicleDirection - vehicleDirection);
        // 在0～45度和315～360度之间是同向
        if (angleDiff <= 45 || angleDiff >= 315) {
            conflictCost = getSameCostNew(siteId);
        }
        // 在45～135度和225～315度之间是相交
        else if (angleDiff < 135 || angleDiff > 225) {
            conflictCost = getIntersectCost(siteId);
        }
        // 在135～225度是相对
        else if (angleDiff > 135 && angleDiff < 225) {
            conflictCost = getOppositeCostNew(siteId);
        }
        return conflictCost;
    }

    // 重新规划路径
    private AStarPathDTO recalculateVehiclePath(VehicleInfo vehicleInfo, PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory) {
        Integer siteId = vehicleInfo.getSiteId();
        TaskPathService pathService = SpringUtil.getBean(TaskPathService.class);
        MatrixMapService mapService = SpringUtil.getBean(MatrixMapService.class);
        TaskService taskService = SpringUtil.getBean(TaskService.class);
        AbstractStepTaskHandler abstractStepTaskHandler = SpringUtil.getBean(AbstractStepTaskHandler.class);

        String mapScopeCode = pathActionTask.getMapScopeCode();
        String currentLocationId = vehicleInfo.getCurrentLocationId();
        String targetLocationId = pathActionTask.getTargetLocationId();
        String taskId = pathActionTask.getTaskId();

        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        SysCell currentCell = layout.getSysCellMap().get(currentLocationId);
        SysCell targetCell = layout.getSysCellMap().get(targetLocationId);

        AStarPathDTO aStarPathDTO = null;
        Elevator elevator = null;
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        MatrixMap sourceMatrixMap;
        MatrixMap targetMatrixMap;
        //如果当前点是电梯点那么取目标地图
        if(ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode())){
            sourceMatrixMap = mapService.getVehicleLocationMap(vehicleModel,targetCell);
        }else{
            sourceMatrixMap = mapService.getVehicleLocationMap(vehicleModel,currentCell);
        }

        if(ParamType.ELEVATOR.toString().equals(targetCell.getAreaCode())){
            targetMatrixMap = sourceMatrixMap;
        }else{
            targetMatrixMap = mapService.getVehicleLocationMap(vehicleModel,targetCell);
        }

        Cell startCell = currentCell.getCellMap().get(sourceMatrixMap.getId());
        Cell endCell = targetCell.getCellMap().get(targetMatrixMap.getId());
        String startScopeCode = mapService.getScopeCode(siteId,mapScopeCode,vehicleInfo,sourceMatrixMap.getId());
        String targetScopeCode = mapService.getScopeCode(siteId,mapScopeCode,vehicleInfo,targetMatrixMap.getId());
        pathActionTask.setMapScopeCode(startScopeCode);
        pathActionTask.setTargetScopeCode(targetScopeCode);
        if (currentLocationId.equals(targetLocationId)) {
            List<String> pathLocationIds = new ArrayList<>();
            pathLocationIds.add(currentLocationId);
            aStarPathDTO = new AStarPathDTO(pathLocationIds, null);
        } else {

            boolean isEmpty = true;
            if(!CollectionUtils.isEmpty(vehicleInfo.getContainers())){
                for(Container container : vehicleInfo.getContainers()){
                    if(container != null && !org.springframework.util.StringUtils.isEmpty(container.getLoadCode()) && !"0".equals(container.getLoadCode())){
                        isEmpty = false;
                    }
                }
            }

            // 只能避让分段计算路径
            List<String> passPoints = new ArrayList<>();
            VehicleNoChangeDTO vehicleNoChangeDTO = commonSiteMemory.getFormVehicleNextCellNoChange(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
            if (null != vehicleNoChangeDTO && null != vehicleNoChangeDTO.getAvoidLocationId()) {
                if (null != vehicleNoChangeDTO.getNextLocationId()) {
                    passPoints.add(vehicleNoChangeDTO.getNextLocationId());
                }
                passPoints.add(vehicleNoChangeDTO.getAvoidLocationId());
            }

            //查看是否跨楼层
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
            String vehicleCode = vehicleInfo.getVehicleCode();
            Integer agvCurrentDirection = vehicleInfo.getNaviDirection();

            assert abstractStepTaskHandler != null;

            // TODO: 先不考虑跨电梯路径
//            if (!sourceMatrixMap.getId().equals(targetMatrixMap.getId())) {
//                elevator = abstractStepTaskHandler.getCanUseElevator(startCell,endCell,sourceMatrixMap,targetMatrixMap,siteId,vehicleTask,commonSiteMemory,
//                        customAction, vehicleTask.getRequestParams(), params, vehicleType,vehicleInfo,startScopeCode,targetScopeCode,customAction.getCode());
//
//                if(elevator == null){
//                    rmsLogService.debug(siteId,"任务[{}]计算路径失败,当前点[{}]到目标点[{}]不在同一个逻辑区，未找到可用的电梯!",taskId,currentLocationId,targetLocationId);
//                }
//                aStarPathDTO = abstractStepTaskHandler.getElevatorPaths(siteId,sourceMatrixMap,targetMatrixMap,currentCell,targetCell,isEmpty,vehicleInfo,vehicleType,agvCurrentDirection,startScopeCode,targetScopeCode,vehicleCode,passPoints,elevator,taskId, vehicleNoChangeDTO, taskBuildParams);
//            }else {
//
//            }

            aStarPathDTO = abstractStepTaskHandler.getPaths(isEmpty, sourceMatrixMap, vehicleInfo,
                    agvCurrentDirection, taskId, currentLocationId, targetLocationId, startScopeCode, vehicleCode, passPoints, vehicleNoChangeDTO, null);
        }
        if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
            rmsLogService.debug(siteId, "任务[{}]起点[{}]到目标点[{}]的路径计算失败。", taskId, currentLocationId, targetLocationId);
        }
        return aStarPathDTO;
    }

    // PS：对于车辆working状态，不在锁格，在原地不动的，考虑让cost指数增长，仿真没能判断车辆变红，导致车不绕道。
    // 如果某种原因锁格很久也锁不上，并且前方没车，那这辆车也要不停增加成本。
    private int checkVehicleWorkingStatus(VehicleInfo vehicleInfo, PathActionTask pathActionTask) {
        int cost = 0;

        if (pathActionTask != null) {
            // 有任务， 看是不是原地不动
            TaskStatus taskStatus = pathActionTask.getTaskStatus();
            // 任务状态是执行中. // TODO:排除是等待点的情况
            if (taskStatus.equals(TaskStatus.Executing)) {
                // 执行中的任务，下个点锁住
                long arriveTime = vehicleInfo.getArriveTime();
                long currentTime = System.currentTimeMillis();
                long passTime = currentTime - arriveTime;
                // 车辆在原地不动
                if (passTime > 30_000) {
                    cost = ExponentialBackoff.secondsToCost(passTime);
                }
            }
        }
        return cost;
    }

    // 考虑站点快速进入待命点排队，实现以下功能：
    // 当某待命点有车时候，且所有到该等待点的箭头的另一端是非待命点时，则这个箭头的成本变为原来1000倍，
    // 当没有车辆，则恢复正常。(好处是，车辆会立刻进入正确位置等待，不会需要先在高速路排队一会儿，发现热度上去了，再重算过去)
    private void waitPoint(Integer siteId) {
        // TODO：遍历出地图的所有等待点
        MatrixMapService matrixMapService = SpringUtil.getBean(MatrixMapService.class);
        assert matrixMapService != null;

        HashSet<String> waitPointSet = new HashSet<>();
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        Map<String, LogicMap> areaList = layout.getAreaList();
        for (LogicMap logicMap : areaList.values()) {
            List<Station> stationList = logicMap.getStationList();
            for (Station station : stationList) {
                waitPointSet.addAll(station.getWaitLocations());
            }
        }

    }

    // 高速路优化器
    public void highwayOptimizer(Integer siteId) {
        // TODO：遍历出地图的所有高速路。 高速路是分析出来的？ 还是自行设置？
        // 假设高速路已经分析出来了




    }


    // 获取vehicle_lock_priority_weight_a参数值，默认值为1
    private int getVehicleLockPriorityWeightA(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        return formTemplateService.getParamValue(siteId, "All", "vehicle_lock_priority_weight_a", 1);
    }

    // 获取conflict_cost_weight_b参数值，默认值为1
    private int getConflictCostWeightB(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "conflict_cost_weight_b", 1);
    }

    // 获取recalc_time_weight_c参数值，默认值为1
    private int getRecalcTimeWeightC(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "recalc_time_weight_c", 1);
    }

    // turningCostAtStartPoint
    private int getTurningCostAtStartPoint(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "turningCostAtStartPoint", 10000);
    }

    // turningCostWhileMoving
    private int getTurningCostWhileMoving(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "turningCostWhileMoving", 10000);
    }

    private int getCalculationTimeLimit(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "calculationTimeLimit", 1);
    }

    // 获取maxRecalculationDuration，默认值为10000
    private int getMaxRecalculationDuration(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "maxRecalculationDuration", 10000);
    }

    // 获取vehicleRecalculationInterval参数值，默认值为30000
    private int getVehicleRecalculationInterval(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "vehicleRecalculationInterval", 30000);
    }

    // 获取sameCostNew参数值，默认为100
    private int getSameCostNew(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "sameCostNew", 100);
    }

    // 获取oppositeCostNew参数值，默认为50000
    private int getOppositeCostNew(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "oppositeCostNew", 50000);
    }

    // 获取intersectCost参数值，默认为10000
    private int getIntersectCost(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "intersectCost", 10000);
    }

    // 获取bodyBlockCost参数值，默认为5000
    private int getBodyBlockCost(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "bodyBlockCost", 5000);
    }

    // 获取lockBlockCost参数值，默认为3000
    private int getLockBlockCost(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "lockBlockCost", 3000);
    }

    // 获取pathBlockCost参数值，默认为1000
    private int getPathBlockCost(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "pathBlockCost", 1000);
    }

    // 获取viewFuturePathCount，默认为10
    private int getViewFuturePathCount(Integer siteId) {
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService!= null;
        return formTemplateService.getParamValue(siteId, "All", "viewFuturePathCount", 10);
    }

}
