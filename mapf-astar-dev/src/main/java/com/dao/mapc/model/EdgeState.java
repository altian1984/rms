package com.dao.mapc.model;

import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/1/16 16:56
 */
@Data
public class EdgeState {
    String edge;
    String direction; // 当前车辆方向，例如 "forward" 或 "backward"
    boolean onSingleLane; // 是否处于单车道
    double laneAngle; // 通道方向

}
