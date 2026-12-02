package com.dao.common.lock;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 锁Cell时，Value里存的是 vehicleCode 和 锁的时候的时间戳
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockStoreCellValue {
    private String locationId;
    private String areaCode;
    private String storageType;
    private String storageCode;
    private String loadCode;
    private Integer loadAngle;
    private String taskId;
    private String loadType;
    private Long lockedTimestamp;
}
