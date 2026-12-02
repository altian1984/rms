package com.dao.common.lock;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author：wangrifeng
 * @date: 2020/4/24
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TemporaryLockCellValue implements Serializable{
    private static final long serialVersionUID = 1L;
    private String vehicleUniqueId;
    private String vehicleCode;
    private String locationId;
    private Long lockedTimestamp;
}
