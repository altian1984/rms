package com.dao.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockStoreCellValueDTO {
    private String locationId;
    private String storeId;
    private String storeCode;
    private String storeType;
    private String storeTypeName;
    private String loadCode;
    private String taskId;
    private String loadType;
    private String loadTypeName;
    private Long lockedTimestamp;
}
