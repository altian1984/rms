package com.dao.mapc.model;

import com.dao.mapc.type.LaneOrder;
import com.dao.matrixMap.dto.AStarPathDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 通道内小车数据
 * @author Jie.Tan
 * @date 2025/2/21 11:14
 */
@Data
@NoArgsConstructor
public class LaneVehicleData {

    String vehicleUniqueId;// 小车ID
    int siteId;
    String currentPoint; // 当前点
    LaneOrder order = LaneOrder.UNORDERED; // 在通道内的行驶方向

    String leafPoint; // 使用避让点的分叉点。未使用的时候为null
    String sideWayPoint; // 使用的避让点。未使用的时候为null
    String nextWayPoint; // 下个避让点

    // 通道外避让点
    String outSidePoint;

    // 避让点生成的时间
    long sideWayTime;

    // 当前锁住的最后一点
    String lastLockPoint;
    // 目标点
    String targetPoint;

    VehicleNewPathModel vehicleNewPathModel; // 新算的路径

    // 正在运行的点位
    List<String> runningPointIds = new ArrayList<>();
}
