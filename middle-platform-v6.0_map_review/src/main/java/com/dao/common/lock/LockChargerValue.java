package com.dao.common.lock;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 锁Charger时，Value里存的是 vehicleCode 和 锁的时候的时间戳
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LockChargerValue {
    private String chargerId;
    private String chargerCode;
    private String vehicleCode;
    private Long lockedTimestamp;
    private String vehicleModel;
    private String taskId;
}
