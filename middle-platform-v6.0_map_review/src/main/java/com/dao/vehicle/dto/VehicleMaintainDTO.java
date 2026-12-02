package com.dao.vehicle.dto;

import lombok.Data;

import java.util.List;

@Data
public class VehicleMaintainDTO {
    private List<VehicleInfoDTO> vehicleInfos;
    private Boolean disable;
}
