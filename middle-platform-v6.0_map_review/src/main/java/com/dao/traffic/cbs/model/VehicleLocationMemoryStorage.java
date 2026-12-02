package com.dao.traffic.cbs.model;

import java.util.List;
import java.util.ArrayList;
import com.dao.util.NullSafeConcurrentMap;

/**
 * @author Jie.Tan
 * @date 2025/5/23 17:14
 */
public class VehicleLocationMemoryStorage {

    // 以小车 ID 为键，位置数据列表为值
    private final NullSafeConcurrentMap<String, List<LocationData>> vehicleLocations = new NullSafeConcurrentMap<>();

    public void saveLocation(String vehicleId, String locationId) {
        long timestamp = System.currentTimeMillis();
        vehicleLocations.computeIfAbsent(vehicleId, k -> new ArrayList<>())
                .add(new LocationData(locationId, timestamp));
    }

    public List<LocationData> getLocationsForVehicle(String vehicleId) {
        return vehicleLocations.getOrDefault(vehicleId, new ArrayList<>());
    }

}
