package com.dao.vehicle.adapter;

import com.dao.vehicle.dto.VehicleFileDTO;

/**
 * 适配器关于日志和固件的抽象类
 *
 * @author jiewang
 * @description
 * @date 2022/6/27
 */
public interface AdapterFileHandlerInter {

    void downloadLog(Integer siteId, VehicleFileDTO vehicleFileDTO);

    void uploadFirmware(Integer siteId, VehicleFileDTO vehicleFileDTO);

    void upgradeVehicle(Integer siteId, VehicleFileDTO vehicleFileDTO);
}
