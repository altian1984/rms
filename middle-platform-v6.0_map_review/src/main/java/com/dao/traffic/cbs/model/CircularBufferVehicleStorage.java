package com.dao.traffic.cbs.model;

import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

import com.dao.util.NullSafeConcurrentMap;

public class CircularBufferVehicleStorage {

    private final int bufferCapacity = 60 * 3 * 2; // 每个小车保留最近 360 条数据。3分钟，1秒2个周期

    private final NullSafeConcurrentMap<String, CircularBuffer> vehicleBuffers = new NullSafeConcurrentMap<>();

    public void saveLocation(String vehicleId, String locationId) {
        long timestamp = System.currentTimeMillis();
        LocationData data = new LocationData(locationId, timestamp);
        vehicleBuffers.computeIfAbsent(vehicleId, k -> new CircularBuffer(bufferCapacity))
                .add(data);
    }

    public List<LocationData> getLocationsForVehicle(String vehicleId) {
        CircularBuffer buffer = vehicleBuffers.get(vehicleId);
        return buffer != null ? buffer.getAll() : new ArrayList<>();
    }

    // 根据LocationId，获取出现的次数
    public int getLocationCountForVehicle(String locationId) {
        // 遍历所有的车辆，然后遍历每个车辆的位置数据，统计出现的次数
        int count = 0;
        for (CircularBuffer buffer : vehicleBuffers.values()) {
            List<LocationData> locations = buffer.getAll();
            for (LocationData location : locations) {
                if (location.getLocationId().equals(locationId)) {
                    count++;
                }
            }
        }
        return count;
    }

    public Map<String, Integer> getLocationCountForAllVehicles() {
        // 遍历所有的车辆，然后遍历每个车辆的位置数据，统计出现的次数
        Map<String, Integer> locationCountMap = new HashMap<>();
        for (CircularBuffer buffer : vehicleBuffers.values()) {
            List<LocationData> locations = buffer.getAll();
            for (LocationData location : locations) {
                String locationId = location.getLocationId();
                locationCountMap.put(locationId, locationCountMap.getOrDefault(locationId, 0) + 1);
            }
        }
        return locationCountMap;
    }
}