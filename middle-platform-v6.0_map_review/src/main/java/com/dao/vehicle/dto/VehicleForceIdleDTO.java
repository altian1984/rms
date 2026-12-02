package com.dao.vehicle.dto;

import com.dao.dto.base.BaseDTO;
import lombok.Data;

@Data
public class VehicleForceIdleDTO extends BaseDTO {

    //小车id
    private String vehicleCode;

    //小车类型
    private String vehicleType;

    //小车规格
    private String vehicleModel;

    //是否进入维护状态
    private Boolean maintainStatus;

}
