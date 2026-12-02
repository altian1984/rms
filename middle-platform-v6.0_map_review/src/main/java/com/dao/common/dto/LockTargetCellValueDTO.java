package com.dao.common.dto;

import lombok.Data;

@Data
public class LockTargetCellValueDTO {
    private String vehicleUniqueId;
    private String vehicleCode;
    private String taskId;
    private String locationId;
    private String vehicleType;
    private String vehicleTypeName;
    private Long lockedTimestamp;
}
