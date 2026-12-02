package com.dao.webhook.entity;

import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.status.VehicleStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Objects;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleTaskChange {
    private VehicleStatus vehicleStatus;

    private String vehicleType;

    private String vehicleModel;

    private String vehicleCode;

    private List<String> resourceGroupNames;

    private String taskId;

    private List<Container> containers;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VehicleTaskChange that = (VehicleTaskChange) o;
        return vehicleStatus == that.vehicleStatus && Objects.equals(vehicleType, that.vehicleType) && Objects.equals(resourceGroupNames, that.resourceGroupNames) && Objects.equals(taskId, that.taskId) && Objects.equals(containers, that.containers);
    }

    @Override
    public int hashCode() {
        return Objects.hash(vehicleStatus, vehicleType, resourceGroupNames, taskId, containers);
    }
}
