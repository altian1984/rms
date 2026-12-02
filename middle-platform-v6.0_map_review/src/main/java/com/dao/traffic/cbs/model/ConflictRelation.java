package com.dao.traffic.cbs.model;

import lombok.Data;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;

/**
 * @author Mireille
 * @date 2025 08
 */
@Data
public class ConflictRelation {

    HashSet<VehicleConflictLocationInfo> vehicleConflictLocationInfos = new HashSet<>();

    public ConflictRelation() {
    }

    public void addVehicleConflictLocationInfo(VehicleConflictLocationInfo vehicleConflictLocationInfo) {
        vehicleConflictLocationInfos.add(vehicleConflictLocationInfo);
    }

    public boolean equals(@NotNull ConflictRelation other) {
        return vehicleConflictLocationInfos.equals(other.vehicleConflictLocationInfos);
    }

    public int hashCode() {
        return vehicleConflictLocationInfos.hashCode();
    }


    public static class VehicleConflictLocationInfo {
        String vehicleId;
        String nodeId;

        String vehicleIdAndNodeId;
        long createTime;

        public VehicleConflictLocationInfo(String vehicleId, String nodeId) {
            this.vehicleIdAndNodeId = vehicleId + "_" + nodeId;
            this.createTime = System.currentTimeMillis();
        }

        public void addData(String vehicleId, String nodeId) {
            vehicleIdAndNodeId = vehicleId + "_" + nodeId;
            createTime = System.currentTimeMillis();
        }

        public boolean equals(@NotNull VehicleConflictLocationInfo other) {
            return vehicleIdAndNodeId.equals(other.vehicleIdAndNodeId);
        }
    }

}
