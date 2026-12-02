package com.dao.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LockTargetCellDTO {
    private String vehicleUniqueId;
    private String vehicleCode;
    private String taskId;
    private String locationId;
    private String vehicleType;
    private String vehicleModel;
    private String vehicleTypeName;
    private Long lockedTimestamp;
}
