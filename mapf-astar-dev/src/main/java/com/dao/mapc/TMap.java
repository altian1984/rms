package com.dao.mapc;

import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.mapc.model.EdgeState;
import com.dao.mapc.model.NodeHoldUpInfo;
import com.dao.mapc.model.NodeState;
import com.dao.mapc.util.MyUtil;
import com.dao.mapc.util.TimeUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 带时间预测的地图路径数据
 * @author Jie.Tan
 * @date 2025/1/3 11:13
 */
@Data
@NoArgsConstructor
public class TMap {

    private int siteId;

    private int baseCost = 100; // 基础占用成本

    private int sameCost = -100; // 路径一致，跟车成本

    private int oppositeCost = 50_000; // 路径相反，冲突成本

    private int nodeHoldCost = 1000; // 路径冲突，冲突成本

    // 点位占用数据
    Map<String, TNode> nodeMap = new HashMap<>();
    
    Map<String, TNode> nodeMapRead = new HashMap<>();

    // 路线占用数据
    Map<String, TEdge> edgeMap = new HashMap<>();
    
    Map<String, TEdge> edgeMapRead = new HashMap<>();

    // 点位占用实时数据 - 占用时间长，说明堵车严重
    Map<String, NodeHoldUpInfo> nodeHoldUpMap = new ConcurrentHashMap<>();

    // 单通道Node数据
    Map<String, NodeState> singleLaneNodeMap = new ConcurrentHashMap<>();

    // 单通道Edge数据
    Map<String, EdgeState> singleLaneEdgeMap = new ConcurrentHashMap<>();

    boolean isSingleLane = false;

    // 点位热度
    Map<String, Integer> nodeHeat = new ConcurrentHashMap<>();

    Map<String, Long> nodeHeatUpdateTime = new ConcurrentHashMap<>();

    // 在working的，但是原地不动的，增加成本
    Map<String, Integer> nodeStayMap = new ConcurrentHashMap<>();

    public TMap(int siteId) {
        this.siteId = siteId;
    }


    public int getNodeInfoCost(String nodeId) {
        if (nodeMapRead.containsKey(nodeId)) {
            TNode node = nodeMapRead.get(nodeId);
            int count = node.getTimeInfoMap().values().size();
            return count * baseCost;
        }
        return 0;
    }

    public int getNodeCost(String nodeId, long at, long leave) {
        if (nodeMapRead.containsKey(nodeId)) {
            TNode tNode = nodeMapRead.get(nodeId);
            int count = TimeUtil.isOverlap(at, leave, tNode.getTimeInfoMap());
            return count * baseCost;
        }
        return 0;
    }

    public int getEdgeCountCost(String edgeId) {

        int cost = 0;

        if (edgeMapRead.containsKey(edgeId)) {
            TEdge edge = edgeMapRead.get(edgeId);
            int count = edge.getTimeInfoMap().values().size();
            cost += count * sameCost;
        }

        // 相反
        String oppositeEdgeId = MyUtil.getOppositeEdgeId(edgeId);
        if (edgeMapRead.containsKey(oppositeEdgeId)) {
            TEdge oppositeEdge = edgeMapRead.get(oppositeEdgeId);
            if (oppositeEdge != null) {
                int oCount = oppositeEdge.getTimeInfoMap().values().size();
                cost += oCount * oppositeCost;
            }
        }
        return cost;
    }

    public int getEdgeCost(String edgeId, long at, long leave) {
        if (edgeMapRead.containsKey(edgeId)) {
            TEdge edge = edgeMapRead.get(edgeId);
            int count = TimeUtil.isOverlap(at, leave, edge.getTimeInfoMap());
            return count * baseCost;
        }
        return 0;
    }

    public int getHoldUpCost(String nodeId) {
        if (this.nodeHoldUpMap.containsKey(nodeId)) {
            NodeHoldUpInfo nodeHoldUpInfo = nodeHoldUpMap.get(nodeId);
            long duration = nodeHoldUpInfo.getDuration();
            if (duration > 5_000) {
                return (int) ((duration - 5_000) * nodeHoldCost);
            }
        }
        return 0;
    }

    public int getStayCost(String nodeId) {
        if (this.nodeStayMap.containsKey(nodeId)) {
            return this.nodeStayMap.get(nodeId);
        }
        return 0;
    }

    public void refreshRealtime() {

    }

    public void clearTimeInfoByVehicleId(String vehicleId) {
        nodeMap.values().parallelStream().forEach(tNode -> tNode.getTimeInfoMap().remove(vehicleId));
        edgeMap.values().parallelStream().forEach(tEdge -> tEdge.getTimeInfoMap().remove(vehicleId));
    }

    public void refreshPathInfo(String vId, String taskId, List<OrderNode> orderNodeList, List<OrderEdge> orderEdgeList) {

        clearTimeInfoByVehicleId(vId);
        for (OrderNode orderNode: orderNodeList) {
            if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                continue;
            }
            String nodeId = orderNode.getNodeId();
            long startTime = orderNode.getEstimatedStartTime();
            long endTime = orderNode.getEstimatedEndTime();

            TimeInfo timeInfo = new TimeInfo();
            timeInfo.setVId(vId);
            timeInfo.setTaskId(taskId);
            timeInfo.setAtTime(startTime);
            timeInfo.setLeaveTime(endTime);

            TNode tNode = nodeMap.computeIfAbsent(nodeId, key -> new TNode(nodeId));
            tNode.getTimeInfoMap().put(vId, timeInfo);
        }

        for (OrderEdge orderEdge: orderEdgeList) {
            if (ActionState.FINISHED.equals(orderEdge.getActionState())) {
                continue;
            }

            String sourceId = orderEdge.getStartNodeId();
            String targetId = orderEdge.getEndNodeId();
            String edgeId = sourceId + "_" + targetId;

            long startTime = orderEdge.getEstimatedStartTime();
            long endTime = orderEdge.getEstimatedEndTime();

            TimeInfo timeInfo = new TimeInfo();
            timeInfo.setVId(vId);
            timeInfo.setTaskId(taskId);
            timeInfo.setAtTime(startTime);
            timeInfo.setLeaveTime(endTime);

            TEdge tEdge = edgeMap.computeIfAbsent(edgeId, key -> new TEdge(edgeId));
            tEdge.getTimeInfoMap().put(vId, timeInfo);
        }
        
        this.nodeMapRead = this.nodeMap;
        this.edgeMapRead = this.edgeMap;
    }

    public void refreshNodeHoldUpInfo(String vehicleId, String nodeId) {
        NodeHoldUpInfo nodeHoldUpInfo = nodeHoldUpMap.computeIfAbsent(nodeId, key -> new NodeHoldUpInfo(nodeId));
        if (!vehicleId.equals(nodeHoldUpInfo.getVehicleId())) {
            nodeHoldUpInfo.setVehicleId(vehicleId);
            nodeHoldUpInfo.setAtTime(System.currentTimeMillis());
        }
        else {
            if (nodeHoldUpInfo.getAtTime() == 0) {
                nodeHoldUpInfo.setAtTime(System.currentTimeMillis());
            }
            nodeHoldUpInfo.setDuration(System.currentTimeMillis() - nodeHoldUpInfo.getAtTime());
        }
    }

    public void clearNodeHoldUpInfo(Set<String> vehicleIdSet) {
        // 对nodeHoldUpMap进行遍历，判断是否需要清除
        nodeHoldUpMap.entrySet().removeIf(entry -> {
            NodeHoldUpInfo nodeHoldUpInfo = entry.getValue();
            return !vehicleIdSet.contains(nodeHoldUpInfo.getVehicleId());
        });
    }

    public void testAddEdge(String vId, String edgeId, long startTime, long endTime) {
        TimeInfo timeInfo = new TimeInfo();
        timeInfo.setVId(vId);
        timeInfo.setAtTime(startTime);
        timeInfo.setLeaveTime(endTime);

        TEdge tEdge = edgeMap.computeIfAbsent(edgeId, key -> new TEdge(edgeId));
        tEdge.getTimeInfoMap().put(vId, timeInfo);

        this.edgeMapRead = this.edgeMap;
    }



}
