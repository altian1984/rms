package com.dao.common.dto;

import lombok.Data;

@Data
public class LockVehicleValueDTO {
    private String vehicleCode;
    private String vehicleType;
    private String vehicleModel;
    private String vehicleTypeName;
    private String vehicleUniqueId;
    private String taskId;
}
