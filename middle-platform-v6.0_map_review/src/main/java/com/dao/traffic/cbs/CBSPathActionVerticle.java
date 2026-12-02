package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.mapc.AStarGraphBuilder;
import com.dao.mapc.TMap;
import com.dao.mapc.model.LaneData;
import com.dao.mapc.model.LaneVehicleData;
import com.dao.mapc.type.LaneOrder;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.cbs.model.MapPathData;
import com.dao.traffic.cbs.util.CBSUtil;
import com.dao.util.SpringUtil;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

/**
 * 负责更新数据到地图
 * @author Jie.Tan
 * @date 2025/1/10 17:30
 */
@Slf4j
public class CBSPathActionVerticle extends AbstractVerticle {

    RMSLogService rmsLogService;

    private final int period = 500;

    public void start() throws Exception {
        super.start();
        this.rmsLogService = new RMSLogService();
        this.rmsLogService.setLog(log);
        this.initPeriod();
    }

    public void stop() throws Exception {
        super.stop();
    }

    private long lastUpdatePathTime = 0;
    private void initPeriod() {
        CBSManager.getCBSVertx().setPeriodic(period, id -> {
            if (System.currentTimeMillis() - this.lastUpdatePathTime > period) {
                this.updatePathAction();
                this.lastUpdatePathTime = System.currentTimeMillis();
            }
        });
    }

    /*
    * 从任务信息提取基本的点线关系到数据里面
    *
    *
    * */
    private void updatePathAction() {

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

            for (Integer siteId: siteIds) {
                // 判断这个siteId是否需要用到CBS
                if (!CBSData.dynamicallyAdjustCostsFlagMap.getOrDefault(siteId, false)) {
                    continue;
                }

                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

                // 更新实时点位信息到TMap
                updateTMapInfo(siteId, pathActionTaskMap);

                // 更新点位持有时间
                updateNodeHoldUpInfo(siteId, pathActionTaskMap);

                // 更新占用的通道信息
                updateUsedLaneInfo(siteId, pathActionTaskMap);

                // 更新最新的任务节点信息
                updateVehicleTaskNode(siteId, pathActionTaskMap);
            }
        }
    }

    private void updateTMapInfo(Integer siteId, Map<String, PathActionTask> pathActionTaskMap) {
        for (PathActionTask pathActionTask: pathActionTaskMap.values()) {
            String vehicleUniqueId = pathActionTask.getVehicleUniqueId();
            String taskId = pathActionTask.getTaskId();
            String currentCellId = pathActionTask.getCurrentCell().getId();

            String id = siteId + "_" + pathActionTask.getMatrixMapId() + "_" + pathActionTask.getMapScopeCode();

//            if (!CBSManager.tMapMap.containsKey(id)) {
//                TMap tMap = new TMap();
//                tMap.setSiteId(siteId);
//                CBSManager.tMapMap.put(id, tMap);
//            }
//            TMap tMap = CBSManager.tMapMap.get(id);
            if (!CBSManager.siteTimeInfluenceMap.containsKey(siteId)) {
                TMap tMap = new TMap();
                tMap.setSiteId(siteId);
                CBSManager.siteTimeInfluenceMap.put(siteId, tMap);
            }
            TMap tMap = CBSManager.siteTimeInfluenceMap.get(siteId);

            tMap.refreshPathInfo(vehicleUniqueId, taskId, pathActionTask.getOrderNodes(), pathActionTask.getOrderEdges());
        }
    }

    private void updateNodeHoldUpInfo(int siteId, Map<String, PathActionTask> pathActionTaskMap) {

        if (!CBSManager.siteTimeInfluenceMap.containsKey(siteId)) {
            TMap tMap = new TMap();
            tMap.setSiteId(siteId);
            CBSManager.siteTimeInfluenceMap.put(siteId, tMap);
        }
        TMap tMap = CBSManager.siteTimeInfluenceMap.get(siteId);

        Set<String> vehicleIdSet = new HashSet<>();
        for (PathActionTask pathActionTask: pathActionTaskMap.values()) {
            String vehicleUniqueId = pathActionTask.getVehicleUniqueId();
            String currentCellId = pathActionTask.getCurrentCell().getId();
            if (siteId != pathActionTask.getSiteId()) {
                continue;
            }
            vehicleIdSet.add(vehicleUniqueId);
            tMap.refreshNodeHoldUpInfo(vehicleUniqueId, currentCellId);
        }

        // 删除TMap中不存在的车辆ID
        tMap.clearNodeHoldUpInfo(vehicleIdSet);

    }

    private void updateUsedLaneInfo(Integer siteId, Map<String, PathActionTask> pathActionTaskMap) {
        Map<String, MapPathData> mapPathDataMap = new HashMap<>();
        for (PathActionTask pathActionTask: pathActionTaskMap.values()) {
            MapPathData pathData = refreshLaneData(pathActionTask);
            if (mapPathDataMap.containsKey(pathData.getVehicleUniqueId())) {
                MapPathData data = mapPathDataMap.get(pathData.getVehicleUniqueId());
                data.getRunningNodes().addAll(pathData.getRunningNodes());
            } else {
                mapPathDataMap.put(pathData.getVehicleUniqueId(), pathData);
            }
        }

        // 获取当前车占用的通道ID
        Map<String, List<String>> laneVehicleMap = new HashMap<>();
        for (MapPathData mapPathData: mapPathDataMap.values()) {
            String vehicleUniqueId = mapPathData.getVehicleUniqueId();
            List<LaneData> laneDataList = mapPathData.getLaneDataList();
            if (laneDataList == null) {
                continue;
            }
            for (LaneData laneData: laneDataList) {
                String laneId = laneData.getLaneId();
                if(!laneVehicleMap.containsKey(laneId)) {
                    laneVehicleMap.put(laneId, new ArrayList<>());
                }
                laneVehicleMap.get(laneId).add(vehicleUniqueId);
            }
        }

        Map<String, List<LaneData>> laneDataListMap = AStarGraphBuilder.getLaneDataListMap();
        for (List<LaneData> laneDataList: laneDataListMap.values()) {
            for (LaneData laneData: laneDataList) {
                String laneId = laneData.getLaneId();
                Set<String> vehicleIdSet = laneData.getLaneVehicleDataMap().keySet();
                for (String vehicleId: vehicleIdSet) {
                    boolean isExist = false;
                    if (laneVehicleMap.containsKey(laneId)) {
                        isExist = laneVehicleMap.get(laneId).contains(vehicleId);
                    }
                    if(!isExist) {
                        if (laneData.getLaneVehicleDataMap().containsKey(vehicleId)) {
                            LaneVehicleData vehicleData = laneData.getLaneVehicleDataMap().get(vehicleId);
                            // 先验证SiteId
                            if (siteId.equals(vehicleData.getSiteId())) {
                                laneData.getLaneVehicleDataMap().remove(vehicleId);
                                this.rmsLogService.debug(vehicleData.getSiteId(), "车辆[{}]已从通道[{}]中移除",
                                        vehicleData.getVehicleUniqueId(), laneId);
                            }
                        }
                    }
                }
            }
        }
    }

    private void updateVehicleTaskNode(Integer siteId, Map<String, PathActionTask> pathActionTaskMap) {

        List<String> vehicleUniqueIdList = new ArrayList<>();
        for (PathActionTask pathActionTask: pathActionTaskMap.values()) {
            String vehicleUniqueId = pathActionTask.getVehicleUniqueId();
            List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
            Map<String, List<OrderNode>> map = CBSData.taskNodeMap.computeIfAbsent(siteId, k -> new NullSafeConcurrentMap<>());
            map.put(vehicleUniqueId, orderNodes);
            vehicleUniqueIdList.add(vehicleUniqueId);
        }

        // 遍历CBSData.taskNodeMap， 清理不在任务中的车辆
        Map<String, List<OrderNode>> map = CBSData.taskNodeMap.computeIfAbsent(siteId, k -> new NullSafeConcurrentMap<>());
        boolean removed = map.keySet().removeIf(key -> !vehicleUniqueIdList.contains(key));
        if (removed) {
            this.rmsLogService.trace(siteId, "车辆已从任务中移除");
        }

    }

    public static List<OrderNode> getRunningNodes(List<OrderNode> orderNodes, String currentNodeId) {
        List<OrderNode> runningNodes = new ArrayList<>();
        for (OrderNode orderNode: orderNodes) {

            boolean isFinish = ActionState.FINISHED.equals(orderNode.getActionState());
            boolean isReleased = orderNode.isReleased();
            boolean isCurrentNode = StringUtils.equals(orderNode.getNodeId(), currentNodeId);
            if (isFinish && (!isCurrentNode)) {
                continue;
            }

            if (isCurrentNode || isReleased) {
                runningNodes.add(orderNode);
            }
        }
        return runningNodes;
    }

    private MapPathData refreshLaneData(PathActionTask pathActionTask) {

        MapPathData pathData = new MapPathData();
        String vehicleUniqueId = pathActionTask.getVehicleUniqueId();
        String id = pathActionTask.getSiteId() + "_" + pathActionTask.getMatrixMapId() + "_" + pathActionTask.getMapScopeCode();
        pathData.setUniqueId(id);
        pathData.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());


        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        List<OrderNode> runningNodes = getRunningNodes(orderNodes, pathActionTask.getCurrentCell().getId());

        // 在通道内，判断通道的方向
        LaneData inLaneData = null;
        LaneOrder laneOrder = LaneOrder.UNORDERED;
        for (OrderNode orderNode: runningNodes) {
            Map<String, List<LaneData>> laneDataListMap = AStarGraphBuilder.getLaneDataListMap();
            if (laneDataListMap.containsKey(id)) {
                List<LaneData> laneDataList = laneDataListMap.get(id);

                for (LaneData laneData : laneDataList) {
                    if (laneData.getPointIds().contains(orderNode.getNodeId())) {
                        inLaneData = laneData;
                        pathData.getLaneDataList().add(laneData);
                        break;
                    }
                }

                Integer nextSequenceId = orderNode.getSequenceId() + 1;
                OrderNode nextNode = null;
                for (OrderNode node: orderNodes) {
                    if (CBSUtil.areIntegersEqual(node.getSequenceId(), nextSequenceId)) {
                        nextNode = node;
                    }
                }

                if (inLaneData != null && nextNode != null) {
                    String currentNodeId = orderNode.getNodeId();
                    String nextNodeId = nextNode.getNodeId();
                    laneOrder = CBSUtil.checkOrder(inLaneData.getPointIds(), currentNodeId, nextNodeId);
                    break;
                }
            }
        }

        if (inLaneData != null & !laneOrder.equals(LaneOrder.UNORDERED)) {

            setLaneDirection(pathActionTask.getSiteId(), vehicleUniqueId, inLaneData, laneOrder);

            // 更新通道内的小数据
            LaneVehicleData laneVehicleData;
            boolean isNew = false;
            if (!inLaneData.getLaneVehicleDataMap().containsKey(vehicleUniqueId)) {
                laneVehicleData = new LaneVehicleData();
                laneVehicleData.setSiteId(pathActionTask.getSiteId());
                laneVehicleData.setVehicleUniqueId(vehicleUniqueId);
                inLaneData.getLaneVehicleDataMap().put(vehicleUniqueId, laneVehicleData);
                isNew = true;
            }
            laneVehicleData = inLaneData.getLaneVehicleDataMap().get(vehicleUniqueId);
            laneVehicleData.setOrder(laneOrder);
            laneVehicleData.setCurrentPoint(pathActionTask.getCurrentCell().getId());
            laneVehicleData.setRunningPointIds(runningNodes.stream().map(OrderNode::getNodeId).collect(Collectors.toList()));
            inLaneData.getLaneVehicleDataMap().put(vehicleUniqueId, laneVehicleData);
            if (isNew) {
                this.rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]进入通道[{}]", vehicleUniqueId, inLaneData.getLaneId());
            }
        }

        pathData.setRunningNodes(runningNodes);
        return pathData;

    }

    private void setLaneDirection(Integer siteId, String vehicleCode, LaneData inLaneData, LaneOrder laneOrder) {

        LaneOrder oldOrder = inLaneData.getLaneOrder();
        if (laneOrder.equals(oldOrder)) { // 不需要修改
            return;
        }
        if (!oldOrder.equals(LaneOrder.UNORDERED)) {
            rmsLogService.trace(siteId, "通道[{}]已经有方向[{}]", inLaneData.getLaneId(), oldOrder);
            return;
        }

        if (laneOrder.equals(LaneOrder.ASCENDING)) {
            inLaneData.setLaneOrder(LaneOrder.ASCENDING);
            rmsLogService.debug(siteId, "小车[{}]在通道[{}]更新方向[{}]", vehicleCode, inLaneData.getLaneId(), inLaneData.getLaneOrder());
        }
        else if (laneOrder.equals(LaneOrder.DESCENDING)){
            inLaneData.setLaneOrder(LaneOrder.DESCENDING);
            rmsLogService.debug(siteId, "小车[{}]在通道[{}]更新方向[{}]", vehicleCode, inLaneData.getLaneId(), inLaneData.getLaneOrder());
        }

//        List<NodeState> nodeStateList = new ArrayList<>();
//        if (laneOrder.equals(LaneOrder.ASCENDING)) {
//            for (int i = 0; i < inLaneData.getPointIds().size(); i++) {
//                String tmpNodeId = null;
//                if ((i+1) < inLaneData.getPointIds().size()) {
//                    tmpNodeId = inLaneData.getPointIds().get(i+1);
//                }
//                NodeState nodeState = CBSUtil.getNodeState(inLaneData.getPointIds().get(i), tmpNodeId);
//                nodeStateList.add(nodeState);
//            }
//
//        } else if (laneOrder.equals(LaneOrder.DESCENDING)){
//            for (int i = inLaneData.getPointIds().size()-1; i >= 0; i--) {
//                String tmpNodeId = null;
//                if ((i-1) >= 0) {
//                    tmpNodeId = inLaneData.getPointIds().get(i-1);
//                }
//                NodeState nodeState = CBSUtil.getNodeState(inLaneData.getPointIds().get(i), tmpNodeId);
//                nodeStateList.add(nodeState);
//            }
//            inLaneData.setLaneOrder(LaneOrder.DESCENDING);
//        }
//
//        for (NodeState nodeState: nodeStateList) {
//            nodeState.setVehicleId(vehicleCode);
//            nodeMap.put(nodeState.getNodeId(), nodeState);
//        }
//        rmsLogService.debug(siteId, "更新通道占用数据[{}]", Util.GSON.toJson(nodeStateList));
    }

//    private void clearNoVehicleLane(Map<String, MapPathData> mapPathDataMap) {
//        for (MapPathData mapPathData: mapPathDataMap.values()) {
//            String vehicleUniqueId = mapPathData.getVehicleUniqueId();
//            Set<String> nodeIds = new HashSet<>();
//            for (OrderNode node: mapPathData.getOrderNodes()) {
//                nodeIds.add(node.getNodeId());
//            }
//
//            for (LaneData laneData : mapPathData.getLaneDataList()) {
//                // 通道行走点
//                List<String> laneDataPointIds = laneData.getPointIds();
//                // 通道叶停留点
//                List<String> laneDataLeafPointIds = new ArrayList<>();
//                laneData.getLaneLeafDataList().values().forEach(laneLeafData -> laneDataLeafPointIds.addAll(laneLeafData.getLeafPointIds()));
//
//                // 清除车辆占用
//                if (laneData.getLaneVehicleDataMap().containsKey(vehicleUniqueId)) {
//                    LaneVehicleData laneVehicleData = laneData.getLaneVehicleDataMap().get(vehicleUniqueId);
//                    if (laneVehicleData != null) {
//                        boolean hasLanePointIntersection = !Collections.disjoint(laneDataPointIds, nodeIds);
//                        boolean hasLeafPointIntersection = !Collections.disjoint(laneDataLeafPointIds, nodeIds);
//                        if (!hasLanePointIntersection && !hasLeafPointIntersection) {
//                            laneData.getLaneVehicleDataMap().remove(vehicleUniqueId);
//                            this.rmsLogService.debug(mapPathData.getSiteId(), "小车[{}]离开通道[{}],清除数据", vehicleUniqueId, laneData.getLaneId());
//                        }
//                    }
//                }
//
//                // 无车辆占用时，清除通道方向
//                if (!LaneOrder.UNORDERED.equals(laneData.getLaneOrder())) {
//                    if (laneData.getLaneVehicleDataMap().keySet().isEmpty()) {
//                        laneData.setLaneOrder(LaneOrder.UNORDERED);
//                    }
//                }
//            }
//        }
//    }

}
