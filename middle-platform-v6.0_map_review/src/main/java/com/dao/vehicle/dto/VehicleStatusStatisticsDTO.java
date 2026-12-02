package com.dao.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleStatusStatisticsDTO {

    private long idleSize;

    private long standbySize;

    private long workingSize;

    private long chargingSize;

    private long unUseSize;

    private long unReadySize;
}
