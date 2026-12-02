package com.dao.dto.msg;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.Data;

import java.io.Serializable;

/**
 * @author：wangrifeng
 * @date: 2020/4/2
 */
@Data
public class VehicleLoadStorageDTO extends VehicleBaseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    String loadId;

    Integer loadAngle;

    String storageUniqueId;
    
}