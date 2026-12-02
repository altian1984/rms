package com.dao.task.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleScore {

    private String vehicleUniqueId;

    private Double score = 0.0;

    private boolean needComputeDistance = true;

    public VehicleScore(String vehicleUniqueId){
        this.vehicleUniqueId = vehicleUniqueId;
    }
}
