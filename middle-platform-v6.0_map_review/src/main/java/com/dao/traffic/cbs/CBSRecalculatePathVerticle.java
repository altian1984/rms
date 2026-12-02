package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.mapc.AStarGraphBuilder;
import com.dao.mapc.AStarGraphDTO;
import com.dao.mapc.TMap;
import com.dao.mapc.arithmetic.Agent;
import com.dao.mapc.model.LaneData;
import com.dao.mapc.model.LaneLeafData;
import com.dao.mapc.model.LaneVehicleData;
import com.dao.mapc.model.VehicleNewPathModel;
import com.dao.mapc.type.LaneOrder;
import com.dao.mapc.util.MySearchUtil;
import com.dao.mapc.util.MyUtil;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.traffic.TrafficTaskService;
import com.dao.traffic.cbs.model.CBSLaneReasonBaseData;
import com.dao.traffic.cbs.model.CBSTrafficJamResult;
import com.dao.traffic.cbs.util.CBSUtil;
import com.dao.util.SpringUtil;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;


/**
 * 负责判断重算
 * @author Jie.Tan
 * @date 2025/2/12 17:36
 */
@Slf4j
public class CBSRecalculatePathVerticle extends AbstractVerticle {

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

    private Map<String, Long> vehicleCBSReSearchPathTimeMap = new NullSafeConcurrentMap<>();

    private long lastCheckPathTime = 0;
    private void initPeriod() {
        CBSManager.getCBSVertx().setPeriodic(500, id -> {
            if (System.currentTimeMillis() - this.lastCheckPathTime > 100) {
                this.checkAndReCalcPath();
                this.lastCheckPathTime = System.currentTimeMillis();
            }
        });
    }

    /**
     * 判断是否在通道内
     * 如果在通道内，检查和通道的方向，如果方向有冲突，触发重算。
     * 如果不在通道内，不用处理
     * **/
    private void checkAndReCalcPath() {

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
                if (CBSData.cbsFlagMap.getOrDefault(siteId, false)) {
                    long startTime = System.currentTimeMillis();
                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                    Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
                    for (PathActionTask pathActionTask: pathActionTaskMap.values()) {

                        if (!CBSManager.siteTimeInfluenceMap.containsKey(siteId)) {
                            TMap tMap = new TMap();
                            tMap.setSiteId(siteId);
                            CBSManager.siteTimeInfluenceMap.put(siteId, tMap);
                        }
                        TMap tMap = CBSManager.siteTimeInfluenceMap.get(siteId);
                        String id = siteId + "_" + pathActionTask.getMatrixMapId() + "_" + pathActionTask.getMapScopeCode();
                        // 检查通道避让
                        this.checkLaneTrafficJam(pathActionTask, id, commonSiteMemory);

                        // 检查路径拥堵
                        CBSTrafficJamResult result = this.checkPathTrafficJam(pathActionTask, tMap);
                        if (result.getCode() != 0) {
                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(pathActionTask.getVehicleUniqueId());
                            // 有冲突，需要重算路径
                            long pathTimeMapOrDefault = vehicleCBSReSearchPathTimeMap.getOrDefault(pathActionTask.getVehicleUniqueId(), 0L);
                            if (System.currentTimeMillis() - pathTimeMapOrDefault > 10_000) {
                                this.doReExecutePath(pathActionTask, commonSiteMemory, result.getOrderNode(), result.getNextOrderNode(), vehicleInfo);
                                vehicleCBSReSearchPathTimeMap.put(pathActionTask.getVehicleUniqueId(), System.currentTimeMillis());
                            }
                        }
                    }

                    long endTime = System.currentTimeMillis();
                    if (endTime - startTime > 100) {
                        this.rmsLogService.info( siteId, "checkAndReCalcPath cost: {}ms", endTime - startTime);
                    }
                }
            }
        }
    }

    @NotNull
    private static LaneVehicleData getNewLaneVehicleData(LaneData inLaneData, String sideWayPoint, String vehicleUniqueId) {
        Map<String, LaneLeafData> laneLeafDataList = inLaneData.getLaneLeafDataList();
        LaneLeafData laneLeafData = laneLeafDataList.get(sideWayPoint);
        String leafPointId = laneLeafData.getLeafPointIds().get(1);

        LaneVehicleData laneVehicleData = new LaneVehicleData();
        laneVehicleData.setVehicleUniqueId(vehicleUniqueId);
        laneVehicleData.setLeafPoint(leafPointId);
        laneVehicleData.setSideWayPoint(sideWayPoint);
        laneVehicleData.setSideWayTime(System.currentTimeMillis());
        return laneVehicleData;
    }

    private static LaneVehicleData getNewLaneVehicleDataOut(String outSidePoint, String vehicleUniqueId) {
        LaneVehicleData laneVehicleData = new LaneVehicleData();
        laneVehicleData.setVehicleUniqueId(vehicleUniqueId);
        laneVehicleData.setOutSidePoint(outSidePoint);
        laneVehicleData.setSideWayTime(System.currentTimeMillis());
        return laneVehicleData;
    }

    private LaneVehicleData getNewLaneVehicleDataByNewPath(AStarPathDTO aStarPathDTO, String vehicleUniqueId) {
        LaneVehicleData laneVehicleData = new LaneVehicleData();
        VehicleNewPathModel vehicleNewPathModel = new VehicleNewPathModel();
        vehicleNewPathModel.setAStarPathDTO(aStarPathDTO);
        vehicleNewPathModel.setCreateTime(System.currentTimeMillis());
        laneVehicleData.setVehicleNewPathModel(vehicleNewPathModel);
        laneVehicleData.setVehicleUniqueId(vehicleUniqueId);
        return laneVehicleData;
    }

    private OrderNode getNodeBySeq(List<OrderNode> orderNodes, Integer seq) {
        for (OrderNode orderNode: orderNodes) {
            if (CBSUtil.areIntegersEqual(orderNode.getSequenceId(), seq)) {
                return orderNode;
            }
        }
        return null;
    }


    /**
     * 判断交通拥堵
     */
    private CBSTrafficJamResult checkPathTrafficJam(PathActionTask pathActionTask, TMap tMap) {
        CBSTrafficJamResult result = new CBSTrafficJamResult();

        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        // 遍历orderNodes，跳过已经released的点。判断接下来的点位路径成本是否会过高
        boolean isFirst = true;

        List<Integer> pastCosts = new ArrayList<>();
        for (OrderNode orderNode: orderNodes) {
            if (orderNode.isReleased()) {
                continue;
            }
            if (isFirst) {
                isFirst = false;
                continue;
            }
            String nodeId = orderNode.getNodeId();
            // 查询后续nodeId上是否有车长时间占用

            int holdUpCost = tMap.getHoldUpCost(nodeId);
            result.setOrderNode(orderNode);

            // 1. 单个点非常堵（可能车坏了），直接返回
            if (holdUpCost > 100_000) {
                result.setCode(1);
                result.setTotalTrafficJamCost(holdUpCost);
                result.setNodeIds(new ArrayList<>(Collections.singletonList(nodeId)));
                // 如果orderNode不是最后一个，找到下个orderNode，赋值给result的nextNode
                OrderNode nextOrderNode = this.getNodeBySeq(orderNodes, orderNode.getSequenceId() + 1);
                if (nextOrderNode!= null) {
                    result.setNextOrderNode(nextOrderNode);
                }
                this.rmsLogService.debug(pathActionTask.getSiteId(), "checkPathTrafficJam, nodeId: {}, holdUpCost: {}", nodeId, holdUpCost);
                return result;
            }

            // 2. 多个连续点比较拥堵，取平均值，判断是否大于预期，然后返回
            if (holdUpCost > 0) {
                pastCosts.add(holdUpCost);
                // 对pastCosts进行取平均数
                int sum = 0;
                for (Integer pastCost: pastCosts) {
                    sum += pastCost;
                }
                int avg = sum / pastCosts.size();
                if (avg > 50_000) {
                    result.setCode(1);
                    result.setTotalTrafficJamCost(avg);
                    OrderNode nextOrderNode = this.getNodeBySeq(orderNodes, orderNode.getSequenceId() + 1);
                    if (nextOrderNode!= null) {
                        result.setNextOrderNode(nextOrderNode);
                    }
                    this.rmsLogService.debug(pathActionTask.getSiteId(), "checkPathTrafficJam, nodeId: {}, holdUpCost: {}, avg: {}", nodeId, holdUpCost, avg);
                    return result;
                }
            }
            else {
                pastCosts.clear();
            }
        }

        return result;
    }

    private void checkLaneTrafficJam(PathActionTask pathActionTask, String id, CommonSiteMemory commonSiteMemory) {

        String vehicleUniqueId = pathActionTask.getVehicleUniqueId();
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
        List<OrderNode> runningNodes = new ArrayList<>();
        for (OrderNode orderNode: orderNodes) {
            boolean isRunning = (orderNode.isReleased() && !ActionState.FINISHED.equals(orderNode.getActionState()));
            boolean isCurrentNode = StringUtils.equals(pathActionTask.getCurrentCell().getNaviId(), orderNode.getNodeId());
            if (isCurrentNode || isRunning) {
                runningNodes.add(orderNode);
            }
        }

        // 在通道内，但是和通道的方向不一致
        for (OrderNode orderNode: runningNodes) {
            if (AStarGraphBuilder.getLaneDataListMap().containsKey(id)) {
                List<LaneData> laneDataList = AStarGraphBuilder.getLaneDataListMap().get(id);

                LaneData inLaneData = null;
                for (LaneData laneData : laneDataList) {
                    if (laneData.getPointIds().contains(orderNode.getNodeId())) {
                        inLaneData = laneData;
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

                //在通道内，判断方向
                if (inLaneData != null && nextNode != null) {

                    String currentNodeId = orderNode.getNodeId();
                    String nextNodeId = nextNode.getNodeId();
                    int currentIndex = inLaneData.getPointIds().indexOf(currentNodeId);

                    // 当前车的行驶方向
                    LaneOrder myLaneOrder = CBSUtil.checkOrder(inLaneData.getPointIds(), currentNodeId, nextNodeId);

                    // 通道已经有车给了方向，小车在通道内也有方向
                    if (!myLaneOrder.equals(LaneOrder.UNORDERED) && !LaneOrder.UNORDERED.equals(inLaneData.getLaneOrder())) {
                        if (!inLaneData.getLaneOrder().equals(myLaneOrder)) { // 车辆和通道方向不一致

                            boolean isNeedRecalculate = true;
                            String sideWayPoint = null; // 通道内避让点
                            String outSidePoint = null; // 通道外避让点

                            // 寻找逆方向的车
                            List<LaneVehicleData> oppositeLaneVehicles = inLaneData.getLaneVehicleDataMap().values().stream().filter(
                                    laneVehicleData -> myLaneOrder.equals(laneVehicleData.getOrder())).collect(Collectors.toList());

                            // 有避让点的情况下。 判断已经进入的车，是否还有机会改路； 或者此进入的车直接锁到避让点
                            int indexMax = 0;
                            int indexMin = Integer.MAX_VALUE;
                            boolean hasConflict = false;
                            for (LaneVehicleData vehicleData: oppositeLaneVehicles) {
                                if (StringUtils.equals(vehicleUniqueId, vehicleData.getVehicleUniqueId())) {
//                                    if (vehicleData.getRunningPointIds().contains(currentNodeId)) {
//                                        hasConflict = true;
//                                    }
                                    int indexedOfCurrent = inLaneData.getPointIds().indexOf(vehicleData.getCurrentPoint());
                                    if (indexedOfCurrent != -1) {
                                        indexMax = Math.max(indexedOfCurrent, indexMax);
                                        indexMin = Math.min(indexedOfCurrent, indexMin);
                                    }
                                }
                            }

                            // 小车已经有避让点了，而且能够过去，不用重算
                            boolean containsKey = inLaneData.getLaneVehicleDataMap().containsKey(vehicleUniqueId);
                            LaneVehicleData laneVehicleData = inLaneData.getLaneVehicleDataMap().get(vehicleUniqueId);
                            boolean hasSideWayPoint = StringUtils.isNotEmpty(laneVehicleData.getSideWayPoint());
                            boolean hasLeafPoint = StringUtils.isNotEmpty(laneVehicleData.getLeafPoint());
                            if (System.currentTimeMillis() - laneVehicleData.getSideWayTime() > 10_000) {
                                hasSideWayPoint = false;
                                hasLeafPoint = false;
                                laneVehicleData.setSideWayPoint(null);
                                laneVehicleData.setLeafPoint(null);
                            }

                            if (containsKey && hasSideWayPoint && hasLeafPoint) {
                                int sideWayIndex = inLaneData.getPointIds().indexOf(laneVehicleData.getSideWayPoint());
                                if (sideWayIndex < indexMin || sideWayIndex > indexMax) {
                                    isNeedRecalculate = false;
                                    continue;
                                }
                            }
                            else
                            {
                                if (indexMin != Integer.MAX_VALUE && indexMax!= 0) {
                                    List<Integer> sideWayIndexes = MyUtil.getSideWayIndexes(inLaneData.getPointIds(), new ArrayList<>(inLaneData.getInnerForkPoint()));
                                    if (LaneOrder.ASCENDING.equals(myLaneOrder)) {
                                        // 通道方向是正序，倒序遍历sideWayIndexes，寻找停留点
                                        for (int i = sideWayIndexes.size() - 1; i >= 0; i--) {
                                            Integer sideWayIndex = sideWayIndexes.get(i);
                                            if (sideWayIndex <= currentIndex) {
                                                // TODO: 校验停靠点能否使用
                                                sideWayPoint = inLaneData.getPointIds().get(sideWayIndex);
                                                break;
                                            }
                                        }
                                    } else {
                                        // 通道方向是倒序，正序遍历sideWayIndexes，寻找停留点
                                        for (Integer sideWayIndex : sideWayIndexes) {
                                            if (sideWayIndex >= currentIndex) {
                                                // TODO: 校验停靠点能否使用
                                                sideWayPoint = inLaneData.getPointIds().get(sideWayIndex);
                                                break;
                                            }
                                        }
                                    }

                                    if (sideWayPoint!= null) {
                                        // 找到了可用的避让点
                                        LaneVehicleData newLaneVehicleData = getNewLaneVehicleData(inLaneData, sideWayPoint, vehicleUniqueId);
                                        inLaneData.getLaneVehicleDataMap().put(vehicleUniqueId, newLaneVehicleData);
                                        this.rmsLogService.debug(pathActionTask.getSiteId(), "任务[{}]经过通道[{}], 找到避让点[{}]", pathActionTask.getTaskId(), inLaneData.getLaneId(), sideWayPoint);

                                    }
                                    else {
                                        // 如果没有找到避让点，要选择通道外的点
                                        String endPoint = null;
                                        if (LaneOrder.ASCENDING.equals(myLaneOrder)) {
                                            endPoint = inLaneData.getPointIds().get(inLaneData.getPointIds().size() - 1);
                                        } else {
                                            endPoint = inLaneData.getPointIds().get(0);
                                        }
                                        // 通过outSidePoint，找到对应的避让停靠点
                                        GraphMap graphMap = inLaneData.getGraphmap();
                                        Point outPoint = graphMap.getPointMap().get(endPoint);

                                        // 遍历图数据，通过outPoint的关联关系，找到最近的避让点
                                        LinkedList<Point> openList = new LinkedList<>();
                                        openList.add(outPoint);

                                        int count = 0;
                                        while (outSidePoint == null) {
                                            Point tmpPoint = openList.poll();
                                            if (tmpPoint != null) {
                                                for(Line line: tmpPoint.getOutLines()) {
                                                    Point target = line.getTarget();
                                                    // 排除在通道内的点
                                                    if (inLaneData.getPointIds().contains(target.getId())) {
                                                        continue;
                                                    }
                                                    // 通道外的点，看是否有人占用
                                                    TMap tMap = CBSManager.siteTimeInfluenceMap.getOrDefault(pathActionTask.getSiteId(), new TMap());
                                                    if (tMap.getNodeMapRead().containsKey(target.getId())) {
                                                        openList.add(target);
                                                        continue;
                                                    }
                                                    outSidePoint = target.getId();
                                                    break;
                                                }
                                            }

                                            if (count > 100) {
                                                break;
                                            }
                                            count++;
                                        }

                                        if (outSidePoint != null) {
                                            LaneVehicleData newLaneVehicleData = getNewLaneVehicleDataOut(outSidePoint, vehicleUniqueId);
                                            inLaneData.getLaneVehicleDataMap().put(vehicleUniqueId, newLaneVehicleData);
                                            this.rmsLogService.debug(pathActionTask.getSiteId(), "任务[{}]经过通道[{}], 找到通道外避让点[{}]", pathActionTask.getTaskId(), inLaneData.getLaneId(), sideWayPoint);
                                        }
                                    }

                                }
                            }

                            // 发起重算
                            if (isNeedRecalculate) {
                                if (sideWayPoint!= null || outSidePoint != null) {
                                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(pathActionTask.getVehicleUniqueId());
                                    long pathTimeMapOrDefault = vehicleCBSReSearchPathTimeMap.getOrDefault(vehicleUniqueId, 0L);
                                    if (System.currentTimeMillis() - pathTimeMapOrDefault > 10_000) {
                                        this.rmsLogService.debug(pathActionTask.getSiteId(), "任务[{}]经过通道[{}], 触发重算", pathActionTask.getTaskId(), inLaneData.getLaneId());
                                        doReExecutePath(pathActionTask, commonSiteMemory, orderNode, nextNode, vehicleInfo);
                                        vehicleCBSReSearchPathTimeMap.put(vehicleUniqueId, System.currentTimeMillis());
                                    }
                                }
                                else {
                                    this.rmsLogService.debug(pathActionTask.getSiteId(), "任务[{}]经过通道[{}], 没有找到避让点", pathActionTask.getTaskId(), inLaneData.getLaneId());
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void checkLaneTrafficJamByLane(CommonSiteMemory commonSiteMemory) {

        int siteId = commonSiteMemory.getSiteId();
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
        Map<String, CBSLaneReasonBaseData> cbsLaneReasonBaseDataMap = new NullSafeConcurrentMap<>();

        LinkedList<String> ids = new LinkedList<>(); // 存储所有的id

        // 遍历所有的任务和任务经过的通道
        for (PathActionTask pathActionTask: pathActionTaskMap.values()) {
            String id = siteId + "_" + pathActionTask.getMatrixMapId() + "_" + pathActionTask.getMapScopeCode();
            ids.add(id);
            List<LaneData> laneDataList = AStarGraphBuilder.getLaneDataListMap().get(id);
            List<OrderNode> runningNodes = CBSUtil.getRunningNodes(pathActionTask.getOrderNodes(), pathActionTask.getCurrentCell().getLocationId());
            for (OrderNode orderNode: runningNodes) {
                for (LaneData laneData : laneDataList) {
                    if (laneData.getPointIds().contains(orderNode.getNodeId())) {
                        // 说明pathActionTask在通道laneData内
                        if (!cbsLaneReasonBaseDataMap.containsKey(laneData.getLaneId())) {
                            CBSLaneReasonBaseData cbsLaneReasonBaseData = new CBSLaneReasonBaseData();
                            cbsLaneReasonBaseData.setLaneData(laneData);
                            cbsLaneReasonBaseDataMap.put(laneData.getLaneId(), cbsLaneReasonBaseData);
                        }
                        CBSLaneReasonBaseData cbsLaneReasonBaseData = cbsLaneReasonBaseDataMap.get(laneData.getLaneId());
                        cbsLaneReasonBaseData.getPathActionTaskMap().put(pathActionTask.getTaskId(), pathActionTask);

                        Integer nextSequenceId = orderNode.getSequenceId() + 1;
                        OrderNode nextNode = null;
                        for (OrderNode node: pathActionTask.getOrderNodes()) {
                            if (CBSUtil.areIntegersEqual(node.getSequenceId(), nextSequenceId)) {
                                nextNode = node;
                            }
                        }

                        //在通道内，判断方向
                        if (nextNode != null) {
                            String currentNodeId = orderNode.getNodeId();
                            String nextNodeId = nextNode.getNodeId();
                            int currentIndex = laneData.getPointIds().indexOf(currentNodeId);

                            // 当前车的行驶方向
                            LaneOrder taskOrder = CBSUtil.checkOrder(laneData.getPointIds(), currentNodeId, nextNodeId);
                            cbsLaneReasonBaseData.getTaskLaneOrderMap().put(pathActionTask.getTaskId(), taskOrder);
                        }
                        break;
                    }
                }
            }
        }

        // 打印通道内每个任务的LaneOrder
        for (CBSLaneReasonBaseData cbsLaneReasonBaseData: cbsLaneReasonBaseDataMap.values()) {
            LaneData laneData = cbsLaneReasonBaseData.getLaneData();
            Map<String, LaneOrder> taskLaneOrderMap = cbsLaneReasonBaseData.getTaskLaneOrderMap();
            this.rmsLogService.debug(siteId, "通道[{}][{}]内的任务LaneOrder: {}", laneData.getLaneId(), laneData.getLaneOrder(), taskLaneOrderMap.toString());
        }

        // 得到通道和在通道内的任务, 然后用LaneData作为对象，遍历任务是否有冲突
        for (CBSLaneReasonBaseData cbsLaneReasonBaseData: cbsLaneReasonBaseDataMap.values()) {
            LaneData laneData = cbsLaneReasonBaseData.getLaneData();

            // 统计taskLaneOrderMap的LaneOrder每种类型出现的次数
            Map<String, LaneOrder> taskLaneOrderMap = cbsLaneReasonBaseData.getTaskLaneOrderMap();
            Map<LaneOrder, Integer> occurrenceMap = new HashMap<>();
            for (LaneOrder laneOrder : taskLaneOrderMap.values()) {
                occurrenceMap.put(laneOrder, occurrenceMap.getOrDefault(laneOrder, 0) + 1);
            }

            List<Agent> agents = new ArrayList<>();
            // 遍历cbsLaneReasonBaseData.pathActionTaskMap, 得到当前每个任务的小车ID，任务最后一个release的点和目标点。放到agents里面
            for (Map.Entry<String, PathActionTask> entry : cbsLaneReasonBaseData.getPathActionTaskMap().entrySet()) {
                Agent agent = getAgent(entry);
                agents.add(agent);
            }

            if (occurrenceMap.size() > 1) {
                this.rmsLogService.debug(siteId, "通道[{}]内有多个任务，方向不一致", laneData.getLaneId());
                if (laneData.getLaneOrder() == LaneOrder.UNORDERED) {
                    continue;
                }

                // TODO: 可能存在跨楼层任务，会有多个场地id. 后续还要考虑多个graphMap的情况
                String idsFirst = ids.getFirst();
                // 综合通过底层的CBS综合算个路径，解开通道拥堵
                AStarGraphDTO aStarGraphDTO = AStarGraphBuilder.getAStarGraphDTOMap().get(idsFirst);
                GraphMap graphMap = aStarGraphDTO.getGraphMap();
                Map<String, AStarPathDTO> aStarPathDTOMap = MySearchUtil.conflictBasedSearchPathDTO(graphMap, agents);

                // 遍历aStarPathDTOMap，将新算出来的路径赋值给LaneVehicleData
                for (Map.Entry<String, AStarPathDTO> entry : aStarPathDTOMap.entrySet()) {
                    String key = entry.getKey();
                    AStarPathDTO aStarPathDTO = entry.getValue();

                    LaneVehicleData laneVehicleData = new LaneVehicleData();
                    VehicleNewPathModel vehicleNewPathModel = new VehicleNewPathModel();
                    vehicleNewPathModel.setAStarPathDTO(aStarPathDTO);
                    vehicleNewPathModel.setCreateTime(System.currentTimeMillis());
                    laneVehicleData.setVehicleNewPathModel(vehicleNewPathModel);

                    laneData.getLaneVehicleDataMap().put(key, laneVehicleData);
                }

                // 有时候，虽然有多个方向不同的任务，通过分析的方式，综合判断各个车辆的行驶方向，然后重算路径
//                if (LaneOrder.ASCENDING.equals(laneData.getLaneOrder())) {
//                    // 通道是正序，找到逆序的任务，重算
//                    for (Map.Entry<String, LaneOrder> entry : taskLaneOrderMap.entrySet()) {
//                        if (LaneOrder.DESCENDING.equals(entry.getValue())) {
//                            PathActionTask pathActionTask = cbsLaneReasonBaseData.getPathActionTaskMap().get(entry.getKey());
//                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(pathActionTask.getVehicleUniqueId());
//                        }
//                    }
//                }
//                if (LaneOrder.DESCENDING.equals(laneData.getLaneOrder())) {
//                    // 通道是正序，找到逆序的任务，重算
//                    for (Map.Entry<String, LaneOrder> entry : taskLaneOrderMap.entrySet()) {
//                        if (LaneOrder.ASCENDING.equals(entry.getValue())) {
//                            PathActionTask pathActionTask = cbsLaneReasonBaseData.getPathActionTaskMap().get(entry.getKey());
//                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(pathActionTask.getVehicleUniqueId());
//                        }
//                    }
//                }

                // 如果是去避让点的，先锁住避让点。 不用重算
                // 如果是去通道外的，先锁住通道外的点。 不用重算
            }
        }
    }

    @NotNull
    private static Agent getAgent(Map.Entry<String, PathActionTask> entry) {
        PathActionTask pathActionTask = entry.getValue();
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        OrderNode lastReleasedNode = orderNodes.get(0);
        OrderNode targetNode = orderNodes.get(orderNodes.size()-1);
        for (OrderNode orderNode: orderNodes) {
            if (orderNode.isReleased()) {
                lastReleasedNode = orderNode;
            }
        }
        Agent agent = new Agent();
        agent.setStart(new com.dao.mapc.arithmetic.Point(lastReleasedNode.getNodePosition().getX(), lastReleasedNode.getNodePosition().getY()));
        agent.setGoal(new com.dao.mapc.arithmetic.Point(targetNode.getNodePosition().getX(), targetNode.getNodePosition().getY()));
        return agent;
    }

    /**
     * 寻找通道避让点
     */
    private void searchLaneAccessCell(PathActionTask pathActionTask, LaneOrder laneOrder) {


    }

    private void doReExecutePath(PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory, OrderNode currentNode, OrderNode nextNode, VehicleInfo vehicleInfo) {

        pathActionTask.setReExecuteTime(System.currentTimeMillis());
        pathActionTask.setTaskStatus(TaskStatus.ReExecuting);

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
            this.rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务状态lockFailedOrderNodeSequence 删除其他位置锁格removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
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
