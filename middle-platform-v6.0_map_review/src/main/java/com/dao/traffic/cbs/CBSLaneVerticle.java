package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.mapc.AStarGraphBuilder;
import com.dao.mapc.model.LaneData;
import com.dao.mapc.model.LaneVehicleData;
import com.dao.mapc.type.LaneOrder;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.cbs.model.MapPathData;
import com.dao.util.SpringUtil;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.*;

/**
 * 负责及时清理通道数据
 * @author Jie.Tan
 * @date 2025/1/22 15:22
 */
@Slf4j
public class CBSLaneVerticle extends AbstractVerticle {

    RMSLogService rmsLogService;

    public void start() throws Exception {
        super.start();
        this.rmsLogService = new RMSLogService();
        this.rmsLogService.setLog(log);
        this.initPeriod();
//        this.initEventBus();
    }

    public void stop() throws Exception {
        super.stop();
    }

    private long lastUpdatePathTime = 0;
    private void initPeriod() {
        CBSManager.getCBSVertx().setPeriodic(1000, id -> {
            if (System.currentTimeMillis() - this.lastUpdatePathTime > 100) {
                this.cleanLaneData();
                this.checkLaneData();
                this.lastUpdatePathTime = System.currentTimeMillis();
            }
        });
    }

//    private void initEventBus() {
//
//        CBSManager.CBSVertx.eventBus().localConsumer(CBSConstant.NodeLockTopic, handler -> {
//            String msg = handler.body().toString();
//            LockNodeInfoDTO lockNodeInfoDTO = Util.GSON.fromJson(msg, LockNodeInfoDTO.class);
//            String id = lockNodeInfoDTO.getSiteId() + "_" + lockNodeInfoDTO.getMapId() + "_" + lockNodeInfoDTO.getAreaCode();
//            TMap tMap = CBSManager.tMapMap.getOrDefault(id, new TMap());
//            String vehicleId = lockNodeInfoDTO.getVehicleId();
//            String nodeId = lockNodeInfoDTO.getNodeId();
//
//            if (AStarGraphBuilder.getLaneDataListMap().containsKey(id)) {
//                List<LaneData> laneDataList = AStarGraphBuilder.getLaneDataListMap().get(id);
//                for (LaneData laneData : laneDataList) {
//                    Set<String> vehicleIds = laneData.getLaneVehicleDataMap().keySet();
//                    if (laneData.getPointIds().contains(lockNodeInfoDTO.getNodeId())) {
//                        if (!vehicleIds.contains(vehicleId)) {
//                            this.rmsLogService.debug(lockNodeInfoDTO.getSiteId(), "小车[{}]进入通道[{}]", vehicleId, laneData.getLaneId());
//                        }
//
//                        // 进入通道后，锁住进入点到下个叶节点之间的点位，同时叶节点也不可用
//                        List<List<String>> subSectionPointIds = laneData.getSubSectionPointIds();
//                        for (List<String> sIds : subSectionPointIds) {
//                            LaneVehicleData laneVehicleData = laneData.getLaneVehicleDataMap().getOrDefault(vehicleId, new LaneVehicleData());
//
//                            // 如果包含当前点，那么锁定这个子区域
//                            if (sIds.contains(nodeId)) {
//                                // 锁定子区域
//
//                                boolean containsAll = new HashSet<>(laneVehicleData.getUsedPointIds()).containsAll(sIds);
//                                // 如果当前子区域已经被锁住，那么跳过
//                                if (containsAll) {
//                                    continue;
//                                }
//                                laneVehicleData.setVehicleId(vehicleId);
//                                laneVehicleData.setUsedPointIds(sIds);
//                                laneData.getLaneVehicleDataMap().put(vehicleId, laneVehicleData);
//                                this.rmsLogService.debug(lockNodeInfoDTO.getSiteId(), "小车[{}]进入通道[{}]子区域[{}], 点位[{}]", vehicleId, laneData.getLaneId(), sIds.toString(), nodeId);
//                            }
//                        }
//                    }
//
//                    // 如果通道数据还记录小车，但是小车已经不再这个通道内，那么清除这个小车的数据
//                    if (vehicleIds.contains(vehicleId) && !laneData.getPointIds().contains(lockNodeInfoDTO.getNodeId())) {
//                        this.rmsLogService.debug(lockNodeInfoDTO.getSiteId(), "小车[{}]离开通道[{}]", vehicleId, laneData.getLaneId());
//                        laneData.getLaneVehicleDataMap().remove(vehicleId);
//                    }
//                }
//            }
//        });
//    }

    private void checkLaneData() {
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
                // 判断这个siteId是否需要用到CBS
                if (!CBSData.cbsFlagMap.getOrDefault(siteId, false)) {
                    continue;
                }

                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

                // 更新实时点位信息到TMap
                Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
                Map<String, MapPathData> mapPathDataMap = new HashMap<>();

                for (PathActionTask pathActionTask: pathActionTaskMap.values()) {
                    MapPathData pathData = getVehicleUsedData(pathActionTask);
                    if (mapPathDataMap.containsKey(pathData.getUniqueId())) {
                        MapPathData data = mapPathDataMap.get(pathData.getUniqueId());
                        data.getRunningNodes().addAll(pathData.getRunningNodes());
                    } else {
                        mapPathDataMap.put(pathData.getUniqueId(), pathData);
                    }
                }



                clearNoVehicleLane(mapPathDataMap);
            }
        }
    }

    private MapPathData getVehicleUsedData(PathActionTask pathActionTask) {

        MapPathData pathData = new MapPathData();
        String id = pathActionTask.getSiteId() + "_" + pathActionTask.getMatrixMapId() + "_" + pathActionTask.getMapScopeCode();
        pathData.setUniqueId(id);
        pathData.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());

        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        List<OrderNode> runningNodes = new ArrayList<>();
        for (OrderNode orderNode: orderNodes) {
            boolean isRunning = (orderNode.isReleased() && !ActionState.FINISHED.equals(orderNode.getActionState()));
            boolean isCurrentNode = StringUtils.equals(pathActionTask.getCurrentCell().getNaviId(), orderNode.getNodeId());
            if (isCurrentNode || isRunning) {
                runningNodes.add(orderNode);
            }
        }
        pathData.setRunningNodes(runningNodes);
        return pathData;

    }

    private void cleanLaneData() {
        Map<String, List<LaneData>> laneDataListMap = AStarGraphBuilder.getLaneDataListMap();
        for (List<LaneData> laneDataList: laneDataListMap.values()) {
            for (LaneData laneData: laneDataList) {
                if (laneData.getLaneVehicleDataMap().isEmpty()) {
                    if (!LaneOrder.UNORDERED.equals(laneData.getLaneOrder())) {
                        laneData.setLaneOrder(LaneOrder.UNORDERED);
                        this.rmsLogService.debug(null, "通道[{}]无车辆占用，清除数据", laneData.getLaneId());
                    }
                }
                if (laneData.getLaneVehicleDataMap().size() == 1) {
                    LaneVehicleData laneVehicleData = laneData.getLaneVehicleDataMap().values().iterator().next();
                    if (!laneData.getLaneOrder().equals(laneVehicleData.getOrder())) {
                        laneData.setLaneOrder(laneVehicleData.getOrder());
                        this.rmsLogService.debug(null, "通道[{}]仅有一个车辆占用，使用此小车数据", laneData.getLaneId());
                    }
                }
            }
        }
    }

    private void clearNoVehicleLane(Map<String, MapPathData> mapPathDataMap) {
        for (MapPathData mapPathData: mapPathDataMap.values()) {
            String vehicleUniqueId = mapPathData.getVehicleUniqueId();
            Set<String> vehicleUsedNodeIds = new HashSet<>();
            for (OrderNode node: mapPathData.getRunningNodes()) {
                vehicleUsedNodeIds.add(node.getNodeId());
            }

            for (LaneData laneData: mapPathData.getLaneDataList()) {
                // 通道行走点
                List<String> laneDataPointIds = laneData.getPointIds();
                // 通道叶停留点
                List<String> laneDataLeafPointIds = new ArrayList<>();
                laneData.getLaneLeafDataList().values().forEach(laneLeafData -> laneDataLeafPointIds.addAll(laneLeafData.getLeafPointIds()));

                // 清除车辆占用
                if (laneData.getLaneVehicleDataMap().containsKey(vehicleUniqueId)) {
                    LaneVehicleData laneVehicleData = laneData.getLaneVehicleDataMap().get(vehicleUniqueId);
                    if (laneVehicleData != null) {
                        // 清除占用的分段
                        boolean hasLanePointIntersection = !Collections.disjoint(laneDataPointIds, vehicleUsedNodeIds);
                        boolean hasLeafPointIntersection = !Collections.disjoint(laneDataLeafPointIds, vehicleUsedNodeIds);
                        if (!hasLanePointIntersection && !hasLeafPointIntersection) {
                            laneData.getLaneVehicleDataMap().remove(vehicleUniqueId);
                            this.rmsLogService.debug(mapPathData.getSiteId(), "小车[{}]离开通道[{}],清除数据", vehicleUniqueId, laneData.getLaneId());
                        }
                    }
                }

                // 无车辆占用时，清除通道方向
                if (!LaneOrder.UNORDERED.equals(laneData.getLaneOrder())) {
                    if (laneData.getLaneVehicleDataMap().keySet().isEmpty()) {
                        laneData.setLaneOrder(LaneOrder.UNORDERED);
                    }
                }
            }
        }
    }


}
