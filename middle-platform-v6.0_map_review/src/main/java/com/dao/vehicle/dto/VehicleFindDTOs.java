package com.dao.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleFindDTOs implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer siteId;

    /**
     * 车辆模型
     */
    private String vehicleModel;

    private String mapId;

    private Integer size;

    private Integer angle;

    /**
     * 是否增量添加
     */
    private Boolean incrementStatus = false;
    /**
     * 优先按照点位车辆方向
     */
    private Boolean vehicleAngleStatus = false;
}
