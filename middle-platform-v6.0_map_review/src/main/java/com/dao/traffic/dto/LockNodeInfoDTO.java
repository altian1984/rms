package com.dao.traffic.dto;

import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/1/22 16:02
 */
@Data
public class LockNodeInfoDTO {
    Integer siteId;
    String vehicleId;
    String mapId;
    String areaCode;
    String nodeId;
    String nextNodeId;

    @Override
    public String toString() {
        return "LockNodeInfoDTO{" +
                "siteId=" + siteId +
                ", vehicleId='" + vehicleId + '\'' +
                ", mapId='" + mapId + '\'' +
                ", areaCode='" + areaCode + '\'' +
                ", nodeId='" + nodeId + '\'' +
                ", nextNodeId='" + nextNodeId + '\'' +
                '}';
    }
}
