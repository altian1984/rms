package com.dao.external.V1.dto;

import lombok.Data;

import java.util.List;


/**
 * 小车到目标点距离
 *
 * @author wallen
 * @date 2023/10/25 11:58
 */
@Data
public class VehicleDistanceDTO {
    /**
     * 车辆id列表
     */
    private List<String> vehicleCodes;
    /**
     * 目标位置
     */
    private String locationId;
    /**
     * 车辆类型
     */
    private String vehicleType;
}
