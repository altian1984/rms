package com.dao.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author jiewang
 * @description
 * @date 2022/6/22
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleFileDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String vehicleCode;

    private String vehicleType;

    private String adapterType;

    private String vehicleModel;

    private String fileName;

    private String filePath;

    private String vehicleFileTaskId;

}
