package com.dao.common.lock;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockDeviceValue {

    private String mapDeviceCode;

    private String locationId;

    private String taskId;

    private String vehicleCode;

    private String vehicleModel;

    private String startAreaCode;

    private String endAreaCode;

    private Long timeStamp;
}
