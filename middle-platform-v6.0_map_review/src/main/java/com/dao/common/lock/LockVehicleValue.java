package com.dao.common.lock;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 锁Pod时，Value里存的是 taskId
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockVehicleValue {
    private String vehicleCode;
    private String vehicleType;
    private String vehicleUniqueId;
    private String taskId;
}
