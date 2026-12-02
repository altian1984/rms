package com.dao.vehicle.dto;

import com.dao.vehicle.entity.VehicleFileTaskType;
import lombok.Data;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-06-03 16:27
 */
@Data
public class VehicleLogFileStatusDTO {

    private String vehicleCode;

    private String vehicleType;

    private String vehicleModel;

    private String vehicleTypeName;

    private VehicleFileTaskType vehicleFileTaskType;

    private String fileStatus;

    private String fileName;

    private Integer fileProgress;

    private String fileTaskId;

}
