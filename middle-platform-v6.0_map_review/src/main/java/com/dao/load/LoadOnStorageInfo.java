package com.dao.load;

import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.VehicleInfo;
import lombok.Data;

@Data
public class LoadOnStorageInfo {
    /**
     * 载具id
     */
    private String loadUniqueId;
    /**
     * 载具code
     */
    private String loadCode;

    /**
     * 点位
     */
    private String locationId;

    private String areaCode;

    /**
     * 载具是否在车上
     */
    private Boolean isOnVehicle = false;

    /**
     * 储位
     */
    private Storage storage;

    /**
     * 小车信息
     */
    private VehicleInfo vehicleInfo;
}
