package com.dao.vehicle.dto;

import lombok.Data;

@Data
public class VehicleRegisterResultDTO {
    /**
     * 小车id
     */
    private String vehicleUniqueId;
    /**
     * 小车类型
     */
    private String vehicleType;
    /**
     * 小车规格
     */
    private String vehicleModel;
    /**
     * 注册结果
     */
    private String registerResult;
}
