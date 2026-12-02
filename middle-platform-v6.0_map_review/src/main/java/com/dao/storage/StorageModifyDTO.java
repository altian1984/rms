package com.dao.storage;

import lombok.Data;

import java.util.List;

@Data
public class StorageModifyDTO {
    private String landWayCode;
    private String locationId;
    private Integer storageAngle;
    private String tunnelCode;
    private List<String> columnCodes;
}
