package com.dao.common.lock;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 锁Cell时，Value里存的是 podId 和 锁的时候的时间戳
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LockTargetCellValue {
    private String vehicleUniqueId;
    private String vehicleCode;
    private String taskId;
    private String locationId;
    private String vehicleType;
    private String vehicleModel;
    private Long lockedTimestamp;

}
