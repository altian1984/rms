package com.dao.mapc.model;

import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/2/12 11:26
 */
@Data
public class NodeVector {
    String vehicleId;
    String nodeId;
    Vector2D vector2D;
    long arriveTime;
    long leaveTime;
}
