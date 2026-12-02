package com.dao.traffic.model;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * @date 2025 11
 */
class TrafficEdge {

    String id;
    String fromNodeId;
    String toNodeId;
    double length;
    EdgeType type;

    // --- 关键属性 ---
    int maxCapacity;            // 该路段最大容纳车辆数（基于物理长度/安全车距）
    AtomicInteger currentLoad;  // 当前路段上的车辆数 (线程安全)
    double baseSpeed;           // 基础速度

    public TrafficEdge(String id, String from, String to, double len, EdgeType type, int cap) {
        this.id = id;
        this.fromNodeId = from;
        this.toNodeId = to;
        this.length = len;
        this.type = type;
        this.maxCapacity = cap;
        this.currentLoad = new AtomicInteger(0);
        this.baseSpeed = (type == EdgeType.HIGHWAY_LANE) ? 2.0 : 1.0;
    }

    // 计算动态权重 (用于 A* 算法)
    // 核心逻辑：如果接近满载，权重呈指数级增长，迫使后车绕路
    public double getDynamicCost() {
        double occupancy = (double) currentLoad.get() / maxCapacity;
        double traversalTime = length / baseSpeed;

        if (occupancy >= 1.0) {
            // 已满，返回无穷大（或极大值），禁止规划进入
            return 100000.0;
        } else if (occupancy > 0.8) {
            // 拥堵，权重翻倍
            return traversalTime * 5.0;
        }
        return traversalTime;
    }

    // 车辆进入
    public boolean enter() {
        if (currentLoad.get() >= maxCapacity) return false;
        currentLoad.incrementAndGet();
        return true;
    }

    // 车辆离开
    public void exit() {
        currentLoad.decrementAndGet();
    }
}