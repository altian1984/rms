package com.dao.mapc.model;

import com.dao.util.NullSafeConcurrentMap;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class DynamicPathCostModel {

    Map<String, VehicleAndAngle> vehicleBodyLocationMap = new NullSafeConcurrentMap<>(); // 车辆车身位置映射. locationId -> NodeAndAngle
    Map<String, VehicleAndAngle> vehicleLockLocationMap = new NullSafeConcurrentMap<>(); // 车辆锁位置映射. locationId -> NodeAndAngle
    Map<String, List<VehicleAndAngle>> vehiclePathLocationMap = new NullSafeConcurrentMap<>(); // 车辆车身锁位置映射. locationId -> List<VehicleAndAngle>

    int vehicle_lock_priority_weight_a = 0; // 车辆锁优先级权重系数a
    int conflict_cost_weight_b = 0; // 冲突成本权重系数b
    int recalc_time_weight_c = 0; // 重新计算时间权重系数c

    int turningCostAtStartPoint = 0; // 起始点的转向成本
    int turningCostWhileMoving = 0; // 行驶中的转向成本

    int bodyBlockCost = 0; // 车身阻塞成本
    int lockBlockCost = 0; // 锁阻塞成本
    int pathBlockCost = 0; // 路径阻塞成本

    int sameCostCoefficient = 0; // 与当前路径方向相同的成本
    int oppositeCostCoefficient = 0; // 与当前路径方向相反的成本
    int intersectCostCoefficient = 0; // 与当前路径方向相交的成本

    int viewFuturePathCount = 10; // 查看未来路径的数量

    @Data
    @NoArgsConstructor
    public static class VehicleAndAngle {
        String vehicleId = ""; // 车辆ID
        int angle = 0; // 角度
    }

}
