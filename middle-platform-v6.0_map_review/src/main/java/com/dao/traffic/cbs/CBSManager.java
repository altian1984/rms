package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.lock.LockRes;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.mapc.AStarGraphBuilder;
import com.dao.mapc.TMap;
import com.dao.mapc.model.*;
import com.dao.mapc.type.CollisionType;
import com.dao.mapc.type.LaneOrder;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.traffic.TrafficTaskService;
import com.dao.traffic.cbs.model.CBSAreaNodeVector;
import com.dao.traffic.cbs.util.CBSUtil;
import com.dao.util.CpuUtil;
import com.dao.util.SpringUtil;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Vertx;
import io.vertx.core.WorkerExecutor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.dao.util.NullSafeConcurrentMap;
import java.util.concurrent.TimeUnit;

/**
 * 负责验证通道能不能用
 * @author Jie.Tan
 * @date 2025/1/10 17:23
 */
@Slf4j
@Component
@DependsOn(value = {"RMSLogService", "springUtil"})
public class CBSManager {

    public RMSLogService rmsLogService;

    public static Map<Integer, TMap> siteTimeInfluenceMap = new NullSafeConcurrentMap<>();

    public static Map<Integer, DynamicPathCostModel> dynamicPathCostModelMap = new NullSafeConcurrentMap<>();

    public CBSManager() {
        this.init();
        this.rmsLogService = new RMSLogService();
        this.rmsLogService.setLog(log);
    }

    public static Vertx getCBSVertx() {
        return GlobalMemory.vertx;
    }

    public static final String dynamic_path_Key = "dynamic_path_pool";

    private static WorkerExecutor executor;

    public static void initExecutor() {
        if (executor == null) {
            executor = GlobalMemory.vertx.createSharedWorkerExecutor(dynamic_path_Key,
                    CpuUtil.getVertxPoolSize(),
                    1000, TimeUnit.MILLISECONDS);
        }
    }

    public void init() {

        initExecutor();

        scheduleTask();

        CBSPathActionVerticle cbsPathActionVerticle = new CBSPathActionVerticle();
        DeploymentOptions deploymentOptions = new DeploymentOptions().setWorker(true);
        deploymentOptions.setWorkerPoolName(dynamic_path_Key);

        getCBSVertx().deployVerticle(cbsPathActionVerticle, deploymentOptions);
        CBSLaneVerticle cbsLaneVerticle = new CBSLaneVerticle();
        getCBSVertx().deployVerticle(cbsLaneVerticle, deploymentOptions);

        CBSRecalculatePathVerticle cbsRecalculatePathVerticle = new CBSRecalculatePathVerticle();
        getCBSVertx().deployVerticle(cbsRecalculatePathVerticle, deploymentOptions);

        SortRecalculatePathVerticle sortRecalculatePathVerticle = new SortRecalculatePathVerticle();
        getCBSVertx().deployVerticle(sortRecalculatePathVerticle, deploymentOptions);

        TimeEstimateVerticle timeEstimateVerticle = new TimeEstimateVerticle();
        getCBSVertx().deployVerticle(timeEstimateVerticle, deploymentOptions);

        LockPriorityVerticle lockPriorityVerticle = new LockPriorityVerticle();
        getCBSVertx().deployVerticle(lockPriorityVerticle, deploymentOptions);

        CellHeatVerticle cellHeatVerticle = new CellHeatVerticle();
        getCBSVertx().deployVerticle(cellHeatVerticle, deploymentOptions);

        VehiclePathOptimizerVerticle vehiclePathOptimizerVerticle = new VehiclePathOptimizerVerticle();
        getCBSVertx().deployVerticle(vehiclePathOptimizerVerticle, deploymentOptions);

        DeadLockCheckVerticle deadLockCheckVerticle = new DeadLockCheckVerticle();
        getCBSVertx().deployVerticle(deadLockCheckVerticle, deploymentOptions);

    }

//    public static void lockOrderNode(Integer siteId, String areaCode, OrderNode orderNode, List<OrderEdge> orderEdges) {
//        LockNodeInfoDTO lockNodeInfoDTO = new LockNodeInfoDTO();
//        lockNodeInfoDTO.setAreaCode(areaCode);
//        lockNodeInfoDTO.setSiteId(siteId);
//        lockNodeInfoDTO.setMapId(orderNode.getMapId());
//        lockNodeInfoDTO.setNodeId(orderNode.getNodeId());
//        lockNodeInfoDTO.setVehicleId(orderNode.getVehicleUniqueId());
//        if (!CollectionUtils.isEmpty(orderEdges)) {
//            if (orderNode.getSequenceId() < orderEdges.size()) {
//                lockNodeInfoDTO.setNextNodeId(orderEdges.get(orderNode.getSequenceId()).getEndNodeId());
//            }
//        }
//        // 锁中点位
//        CBSVertx.eventBus().send(CBSConstant.NodeLockTopic, Util.GSON.toJson(lockNodeInfoDTO));
//    }

    // 定时任务
    public void scheduleTask() {
        getCBSVertx().setPeriodic(1000, id -> {
            CBSManager.updateCBSFlag();
        });

    }

    //  更新CBSData的标志位
    public static void updateCBSFlag() {

        CommonSiteMemoryManager commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        if (commonSiteMemoryManager == null) {
            return;
        }
        if (!commonSiteMemoryManager.isSystemLock()){
            return;
        }
        MatrixMapService mapService = SpringUtil.getBean(MatrixMapService.class);
        if (mapService == null) {
            return;
        }
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        if (formTemplateService == null) {
            return;
        }

        boolean isSiteLock = commonSiteMemoryManager.isSystemLock();
        if (isSiteLock) {
            Set<Integer> siteIds = commonSiteMemoryManager.getSiteIds();
            for (Integer siteId : siteIds) {

                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
                List<PathActionTask> pathActionTaskList = new ArrayList<>(pathActionTaskMap.values());

                Boolean isDynamicPathAlgorithm = formTemplateService.getParamValue(siteId, "All", "isDynamicPathAlgorithm", false);
                Boolean dynamicallyAdjustCosts = formTemplateService.getParamValue(siteId, "All", "dynamicallyAdjustCosts", false);
                Boolean sortRecalculate = formTemplateService.getParamValue(siteId, "All", "sortRecalculate", false);
                Boolean lockPriority = formTemplateService.getParamValue(siteId, "All", "lockPriority", false);
                Boolean pointHeat = formTemplateService.getParamValue(siteId, "All", "activatePointHeat", false);
                Boolean newDynamicPath = formTemplateService.getParamValue(siteId, "All", "isNewDynamicPathEffect", false);
                Boolean conflictBasedSearchEffect = formTemplateService.getParamValue(siteId, "All", "isConflictBasedSearchEffect", false);
                Boolean isConflictBasedSearchDebug = formTemplateService.getParamValue(siteId, "All", "isConflictBasedSearchDebug", true);

                CBSData.cbsFlagMap.put(siteId, isDynamicPathAlgorithm);
                CBSData.dynamicallyAdjustCostsFlagMap.put(siteId, dynamicallyAdjustCosts);
                CBSData.sortRecalculateFlagMap.put(siteId, sortRecalculate);
                CBSData.lockPriorityFlagMap.put(siteId, lockPriority);
                CBSData.pointHeatFlagMap.put(siteId, pointHeat);
                CBSData.newDynamicPathFlagMap.put(siteId, newDynamicPath);
                CBSData.conflictBasedSearchEffectFlagMap.put(siteId, conflictBasedSearchEffect);
                CBSData.conflictBasedSearchDebugFlagMap.put(siteId, isConflictBasedSearchDebug);

                int waitingTimeCoefficient = formTemplateService.getParamValue(siteId, "All", "waitingTimeCoefficient", 1000);
                int congestionCoefficient = formTemplateService.getParamValue(siteId, "All", "congestionCoefficient", 1000);
                CBSData.waitingTimeCoefficientMap.put(siteId, waitingTimeCoefficient);
                CBSData.congestionCoefficientMap.put(siteId, congestionCoefficient);

                int basicOccupationCost = formTemplateService.getParamValue(siteId, "All", "basicOccupationCost", 100);
                int sameCost = formTemplateService.getParamValue(siteId, "All", "sameCost", -100);
                int oppositeCost = formTemplateService.getParamValue(siteId, "All", "oppositeCost", 50_000);
                int nodeHoldCost = formTemplateService.getParamValue(siteId, "All", "nodeHoldCost", 1000);

                // 判断不为空
                if (pathActionTaskList.isEmpty()) {
                    continue;
                }
//                PathActionTask pathActionTask = pathActionTaskList.get(0);
//                String id = siteId + "_" + pathActionTask.getMatrixMapId() + "_" + pathActionTask.getMapScopeCode();
//                if (!CBSManager.tMapMap.containsKey(id)) {
//                    TMap tMap = new TMap();
//                    tMap.setSiteId(siteId);
//                    CBSManager.tMapMap.put(id, tMap);
//                }
//                TMap tMap = CBSManager.tMapMap.get(id);


                if (!CBSManager.siteTimeInfluenceMap.containsKey(siteId)) {
                    TMap tMap = new TMap();
                    tMap.setSiteId(siteId);
                    CBSManager.siteTimeInfluenceMap.put(siteId, tMap);
                }
                TMap tMap = CBSManager.siteTimeInfluenceMap.get(siteId);

                if (tMap.getBaseCost() != basicOccupationCost) {
                    tMap.setBaseCost(basicOccupationCost);
                }
                if (tMap.getSameCost()!= sameCost) {
                    tMap.setSameCost(sameCost);
                }
                if (tMap.getOppositeCost()!= oppositeCost) {
                    tMap.setOppositeCost(oppositeCost);
                }
                if (tMap.getNodeHoldCost()!= nodeHoldCost) {
                    tMap.setNodeHoldCost(nodeHoldCost);
                }
            }
        }
    }

    public static LockRes checkLock(PathActionTask pathActionTask, OrderNode orderNode) {

        // 如果路径被其他车优先使用，显示等待
        String area = CBSUtil.getAreaIdByPathAction(pathActionTask);
        String vehicleUniqueId = pathActionTask.getVehicleUniqueId();
        if (CBSData.cbsAreaNodeVectorMap.containsKey(area)) {
            CBSAreaNodeVector cbsAreaNodeVector = CBSData.cbsAreaNodeVectorMap.get(area);
            if (cbsAreaNodeVector.getNodeVectorMap().containsKey(orderNode.getNodeId())) {
                NodeVector nodeVector = cbsAreaNodeVector.getNodeVectorMap().get(orderNode.getNodeId());
                // TODO: 暂时只考虑直线行驶
                if (orderNode.getNextNodePosition() != null) {
                    Vector2D vector2D = new Vector2D(orderNode.getNextNodePosition().getX() -  orderNode.getNodePosition().getX(),
                            orderNode.getNextNodePosition().getY() -  orderNode.getNodePosition().getY()
                            );
                    CollisionType collisionType = Vector2D.getCollisionType(vector2D, nodeVector.getVector2D());
                    if (CollisionType.Opposite.equals(collisionType)) { // 方向相反
                        return new LockRes(1, "wait vehicle[" + nodeVector.getVehicleId() + "] leave node[" + nodeVector.getNodeId() + "]");
                    } else if (CollisionType.Penetration.equals(collisionType)) { // 方向垂直
                        return new LockRes(2, "wait vehicle[" + nodeVector.getVehicleId() + "] leave node[" + nodeVector.getNodeId() + "]");
                    }
                }
            }
        }

        if (AStarGraphBuilder.getLaneDataListMap().containsKey(area)) {
            List<LaneData> laneDataList = AStarGraphBuilder.getLaneDataListMap().get(area);
            for (LaneData laneData: laneDataList) {
                LaneOrder laneOrder = laneData.getLaneOrder();
                boolean hasOrder = !LaneOrder.UNORDERED.equals(laneOrder);
                boolean isNodeInLane = laneData.getPointIds().contains(orderNode.getNodeId());
                if (hasOrder && isNodeInLane) {
                    Integer nextSequenceId = orderNode.getSequenceId() + 1;
                    OrderNode nextNode = null;
                    for (OrderNode node : pathActionTask.getOrderNodes()) {
                        if (CBSUtil.areIntegersEqual(node.getSequenceId(), nextSequenceId)) {
                            nextNode = node;
                        }
                    }

                    if (nextNode != null) {
                        String currentNodeId = orderNode.getNodeId();
                        String nextNodeId = nextNode.getNodeId();
                        LaneOrder vehicleOrder = CBSUtil.checkOrder(laneData.getPointIds(), currentNodeId, nextNodeId);
                        if (!LaneOrder.UNORDERED.equals(vehicleOrder)) {

                            if (!laneOrder.equals(vehicleOrder)) {

                                // 找出已经有车占用的点位
                                int depth = 0;
                                Map<String, LaneVehicleData> laneVehicleDataMap = laneData.getLaneVehicleDataMap();
                                for (String key: laneVehicleDataMap.keySet()) {
                                    LaneVehicleData laneVehicleData = laneVehicleDataMap.get(key);
                                    if (laneVehicleData.getVehicleUniqueId().equals(vehicleUniqueId)) {
                                        continue;
                                    }
                                    List<String> intersection = getIntersection(laneData, vehicleOrder, laneVehicleData.getRunningPointIds(), depth);
                                    if (!intersection.isEmpty()) {
                                        return new LockRes(1, "lane[" + laneData.getLaneId() + "] is occupied by[" + key + "]");
                                    }
                                }

                                // 因为是逆序进入，要走到避让点
                                List<String> needUsedPointIds;
                                String forkPoint;
                                if (vehicleOrder.equals(LaneOrder.ASCENDING)) {
                                    needUsedPointIds = laneData.getSubSectionPointIds().get(depth);
                                    forkPoint = needUsedPointIds.get(needUsedPointIds.size() - 1);
                                } else {
                                    needUsedPointIds = laneData.getSubSectionPointIds().get(laneData.getSubSectionPointIds().size() - 1 - depth);
                                    forkPoint = needUsedPointIds.get(0);
                                }

                                if (needUsedPointIds.contains(currentNodeId)) {
                                    // 锁住叶节点
                                    LaneLeafData laneLeafData = laneData.getLaneLeafDataList().get(forkPoint);
                                    laneLeafData.setLockVehicleId(vehicleUniqueId);
                                    laneLeafData.setLock(true);
                                    // TODO: 现在默认选中第一点，后面可以选其他点
                                    laneLeafData.getVehicleLock().put(vehicleUniqueId, laneLeafData.getLeafPointIds().get(0));

                                    // 锁住子通道
                                    LaneVehicleData laneVehicleData = laneData.getLaneVehicleDataMap().getOrDefault(vehicleUniqueId, new LaneVehicleData());
                                    laneVehicleData.setVehicleUniqueId(vehicleUniqueId);
                                    laneVehicleData.setRunningPointIds(needUsedPointIds);
                                    laneData.getLaneVehicleDataMap().put(vehicleUniqueId, laneVehicleData);

                                    // 触发重算，让车先到叶节点停留
                                    CBSManager cbsManager = SpringUtil.getBean(CBSManager.class);
                                    assert cbsManager != null;
                                    cbsManager.doReExecutePath(pathActionTask, orderNode, nextNode, null);

                                    continue;
                                }

                                return new LockRes(1, "lane order is opposite to this vehicle");
                            }
                        }
                    }
                }
            }
        }

        return new LockRes();
    }

    @NotNull
    private static List<String> getIntersection(LaneData laneData, LaneOrder vehicleOrder, List<String> usedPointIds, int depth) {
        List<String> needUsedPointIds;
        if (vehicleOrder.equals(LaneOrder.ASCENDING)) {
            needUsedPointIds = laneData.getSubSectionPointIds().get(depth);
        } else {
            needUsedPointIds = laneData.getSubSectionPointIds().get(laneData.getSubSectionPointIds().size() - 1 - depth);
        }
        List<String> intersection = new ArrayList<>(usedPointIds);
        intersection.retainAll(needUsedPointIds);
        return intersection;
    }

    private void doReExecutePath(PathActionTask pathActionTask, OrderNode currentNode, OrderNode nextNode, VehicleInfo vehicleInfo) {

        pathActionTask.setReExecuteTime(System.currentTimeMillis());
        pathActionTask.setTaskStatus(TaskStatus.ReExecuting);

        CommonSiteMemoryManager commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        assert commonSiteMemoryManager != null;
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId());

        VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
        vehicleNoChangeDTO.setTaskId(pathActionTask.getTaskId());
        vehicleNoChangeDTO.setSiteId(pathActionTask.getSiteId());
        vehicleNoChangeDTO.setVehicleCode(pathActionTask.getVehicleCode());
        vehicleNoChangeDTO.setAvoidLocationId(null); // 计算路径时必经点位
        if (currentNode != null) {
            vehicleNoChangeDTO.setCurrentLocationId(currentNode.getNodePosition().getLocationId());
            vehicleNoChangeDTO.setNodeSequenceId(currentNode.getSequenceId());
            vehicleNoChangeDTO.setCurrentDirection(currentNode.getTargetAngle());
            vehicleNoChangeDTO.setCurrentNDirection(currentNode.getTargetNAngle());
            pathActionTask.setReExecuteSequence(currentNode.getSequenceId());
            // pathActionTask.setReExecuteSequence(currentNode.getSequenceId() - 1);
        }
        if (nextNode != null) {
            vehicleNoChangeDTO.setNextLocationId(nextNode.getNodePosition().getLocationId());
        }

        vehicleNoChangeDTO.setVehicleModel(pathActionTask.getVehicleModel());
        vehicleNoChangeDTO.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
        vehicleNoChangeDTO.setIsBlockNextCell(false); // 下一个点位是否需要block
        vehicleNoChangeDTO.setOrderUpdateId(pathActionTask.getOrderUpdateId());
        if (null != vehicleInfo) {
            // 清除所有锁系，保持当前锁格，删除改任务
            this.rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务状态lockLaneLeaf 删除其他位置锁格removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
                    vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());

            TrafficGeometricService trafficGeometricService = SpringUtil.getBean(TrafficGeometricService.class);
            if (trafficGeometricService != null) {
                trafficGeometricService.removeAllExceptCurrent(pathActionTask.getSiteId(), vehicleInfo, pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentNaviId(), false, commonSiteMemory);
                trafficGeometricService.removeOtherLogic(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), pathActionTask.getVehicleUniqueId());
            }
        }

        TrafficTaskService trafficTaskService = SpringUtil.getBean(TrafficTaskService.class);
        if (trafficTaskService != null) {
            trafficTaskService.reExecuting(vehicleNoChangeDTO);
        }
    }

}
