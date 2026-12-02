package com.dao.traffic.lock;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2025/5/16 15:16
 */
@Data
@NoArgsConstructor
public class LockPriorityFactorsModel {

    private int taskPriority;            // 任务优先级
    private int subtaskTrafficPriority;  // 子任务交通优先级
    private int loadCount;            // 载具数量
    private int routePriority;        // 地图路线优先级
    private long expectedFinishTime; // 期望完成时间
    private double vehicleSpeed;         // 车速
    private boolean isMoving;            // 是否在运动中
    private String vehicleSpec;          // 车辆规格
    private int lockDependencyCount;     // 锁格依赖数量
    private int trafficJamTime;          // 堵车时间
    private int remainingNodeCount;      // 剩余可行驶格数

}
