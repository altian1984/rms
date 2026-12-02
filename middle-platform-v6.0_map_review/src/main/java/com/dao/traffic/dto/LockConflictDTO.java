package com.dao.traffic.dto;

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
public class LockConflictDTO {
    private Integer vehicleIndex;
    private Integer conflictVehicleIndex;
}
