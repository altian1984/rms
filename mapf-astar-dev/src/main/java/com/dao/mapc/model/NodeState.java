package com.dao.mapc.model;

import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/1/16 16:56
 */
@Data
public class NodeState {
    String nodeId;
    boolean onSingleLane; // 是否处于单车道
    double laneAngle; // 通道方向
    String edgeId; // 单向的时候，指向的edgeId
    String vehicleId; // 标记通道的小车ID

}
