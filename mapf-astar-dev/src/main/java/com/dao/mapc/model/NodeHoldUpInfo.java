package com.dao.mapc.model;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2025/1/16 17:16
 */
@Data
@NoArgsConstructor
public class NodeHoldUpInfo {
    String vehicleId;
    String nodeId;
    long atTime; // 到达时间
    long duration; // 持续时间

    public NodeHoldUpInfo(String nodeId) {
        this.nodeId = nodeId;
    }
}
