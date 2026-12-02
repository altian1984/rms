package com.dao.vehicle.service;

import java.io.InputStream;

/**
 * @author wallen
 * @date 2023/11/16 17:05
 */
public interface VehicleArchivesService {
    /**
     * 上报车辆档案属性
     *
     * @param inputStream
     * @param adapterType
     */
    void initAdapterVehicleArchives(InputStream inputStream, String adapterType);
}
