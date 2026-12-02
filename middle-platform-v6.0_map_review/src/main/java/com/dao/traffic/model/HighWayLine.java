package com.dao.traffic.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * @date 2025 11
 */
class HighWayLine {

    String lineId;

    // 核心属性：用于交通控制和拥堵计算
    List<TrafficEdge> edges; // 组成这条快速路的所有边序列 (必须是有序的)

    // 辅助属性：用于快速定位和路径显示
    List<String> orderedNodeIds; // 组成这条快速路的有序节点ID序列

    public HighWayLine(String id, List<TrafficEdge> orderedEdges) {
        this.lineId = id;
        this.edges = orderedEdges;
        this.orderedNodeIds = new ArrayList<>();

        // 构建有序节点序列
        Set<String> nodeSet = new LinkedHashSet<>(); // 使用LinkedHashSet保证顺序和唯一性
        for (TrafficEdge edge : orderedEdges) {
            nodeSet.add(edge.fromNodeId);
            nodeSet.add(edge.toNodeId);
        }
        this.orderedNodeIds.addAll(nodeSet);
    }

    // ... 其他方法保持不变 (getGlobalCongestionFactor, hasSlotAvailable, etc.)
    // 这些方法仍依赖于 edges 属性

    // 获取整条快速路的平均拥堵系数（继续依赖 Edge 的 Load 和 Capacity）
    public double getGlobalCongestionFactor() {
        int totalLoad = 0;
        int totalCap = 0;
        for (TrafficEdge e : edges) {
            totalLoad += e.currentLoad.get();
            totalCap += e.maxCapacity;
        }
        return totalCap == 0 ? 0 : (double) totalLoad / totalCap;
    }
    
    // 预测未来N秒是否有空档 (简化版)
    // 用于回答：“我现在转弯进去，会不会立刻被迫停下？”
    public boolean hasSlotAvailable() {
        // 如果整体拥堵超过 80%，拒绝新的汇入请求
        return getGlobalCongestionFactor() < 0.8;
    }
}
