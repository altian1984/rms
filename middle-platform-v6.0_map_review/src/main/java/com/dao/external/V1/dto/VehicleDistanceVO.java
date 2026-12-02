package com.dao.external.V1.dto;

import lombok.Data;


/**
 * 小车到目标点距离
 *
 * @author wallen
 * @date 2023/10/25 11:58
 */
@Data
public class VehicleDistanceVO {
    /**
     * 车辆id
     */
    private String vehicleCode;
    /**
     * 目标位置
     */
    private String locationId;
    /**
     * 距离
     */
    private Double distance;
}
