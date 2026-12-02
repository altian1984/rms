package com.dao.traffic.cbs.model;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Mireille
 * @date 2025 09
 */
public class AdjacencyMatrixGraph {
    // 外层Map: 存储点A
    // 内层Map: 存储点A的所有邻居点及其关系（true）
    private Map<String, Map<String, Boolean>> adjMatrix = new HashMap<>();

    public void addEdge(String node1, String node2) {
        adjMatrix.putIfAbsent(node1, new HashMap<>());
        adjMatrix.putIfAbsent(node2, new HashMap<>());

        adjMatrix.get(node1).put(node2, true);
        adjMatrix.get(node2).put(node1, true); // 双向
    }

    // 核心查询方法：O(1) 平均时间复杂度
    public boolean areAdjacent(String node1, String node2) {
        if (!adjMatrix.containsKey(node1) || !adjMatrix.containsKey(node2)) {
            return false;
        }
        // 如果内层哈希表包含 node2，则说明它们相邻
        return adjMatrix.get(node1).containsKey(node2);
    }
}
