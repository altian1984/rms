package com.dao.traffic.cbs.controller;

import java.util.concurrent.atomic.AtomicInteger;

class MergePointController {

    String nodeId; // 汇入点ID
    
    // 计数器：记录主路连续通过了多少辆车
    private AtomicInteger mainLaneConsecutivePass = new AtomicInteger(0);
    
    // 配置：多少辆主路车通过后，强制让行辅路车
    private static final int MAX_MAIN_CONSECUTIVE = 3; 

    // 申请进入汇入点
    // source: "MAIN" (快速路直行), "MERGE" (支路转弯)
    public synchronized boolean requestAccess(String vehicleId, String source) {
        if ("MERGE".equals(source)) {
            // 支路车辆请求
            if (mainLaneConsecutivePass.get() >= MAX_MAIN_CONSECUTIVE) {
                // 触发拉链逻辑：主路已通过够多了，强制放行支路
                System.out.println("Zipper Merge Triggered: Allowing vehicle " + vehicleId + " from branch.");
                mainLaneConsecutivePass.set(0); // 重置计数
                return true;
            } else {
                // 如果主路有车流，支路需要等待（除非主路没车，这里简化省略主路空闲检测）
                // 实际项目中需结合具体的锁图状态
                return false; 
            }
        } else {
            // 主路车辆请求
            if (mainLaneConsecutivePass.get() >= MAX_MAIN_CONSECUTIVE) {
                // 必须让行，暂时拒绝主路车辆（让它减速或停车）
                return false; 
            }
            mainLaneConsecutivePass.incrementAndGet();
            return true;
        }
    }
}