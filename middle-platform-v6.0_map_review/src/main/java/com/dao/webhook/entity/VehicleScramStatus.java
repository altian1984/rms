package com.dao.webhook.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleScramStatus {

    private String vehicleModel;

    private String vehicleType;

    private String vehicleCode;

    /**
     * 是否紧急停状态
     * 0 没拍
     * 1 单个急停按钮
     * 2 所有急停按钮
     */
    private String vehicleScram;
}
