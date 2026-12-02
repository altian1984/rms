package com.dao.mapc;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2025/1/10 16:16
 */
@Data
@NoArgsConstructor
public class NodeRecord {
    String nodeId;
    String vehicleId;
    Long atTime;

    public static void main(String[] args) {
        NodeRecord nodeRecord = new NodeRecord();
        nodeRecord.setNodeId("1");
        nodeRecord.setVehicleId("2000");
        nodeRecord.setAtTime(System.currentTimeMillis());
        System.out.println(nodeRecord.toString());
    }

    @Override
    public String toString() {
        return "NodeRecord{" +
                "nodeId='" + nodeId + '\'' +
                ", vehicleId='" + vehicleId + '\'' +
                ", atTime=" + atTime +
                '}';
    }
}
