package com.dao.vehicle.dto;

import lombok.Data;

import java.util.List;

/**
 * 小车工装模型绑定
 *
 * @author wallen
 * @date 2024/5/9 16:07
 */
@Data
public class VehicleToolingModelBindingDTO {
    /**
     * 适配器类型
     */
    private String vehicleModel;
    /**
     * 小车类型
     */
    private String vehicleType;
    /**
     * 小车模型id
     */
    private String toolingModelId;
    /**
     * 车辆id
     */
    private List<String> ids;
}
