package com.dao.traffic.dto;

import com.dao.dto.base.vda5050.OrderNode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author：altian
 * @date: 2020/7/30
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockNextConflictDTO {
    private String conflictVehicleUniqueId;
    private String vehicleUniqueId;
    private String taskId;
    private Integer stepId;
    private String lockFailedLocationId;
    private Integer lockFailedSequence;
    private OrderNode lockFailedOrderNode;
    private Float angle;
    private String message;
    private long firstLockFailedTime;
}
