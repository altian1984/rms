package com.dao.webhook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleBatteryPushDTO {
    private Integer siteId;

    /**
     * 小车id
     */
    private String vehicleCode;

    /**
     * 电池电量
     */
    private float battery;

    /**
     * 电池电压
     */
    private float voltage;
}
