package com.dao.traffic.cbs.model;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2025/5/29 17:47
 */
@Data
public class LocationStayDurationData {

    Map<String, Long> locationStayDurationMap = new HashMap<>();

    String vehicleId;
    long arriveTime;

    public LocationStayDurationData(long arriveTime) {
        this.arriveTime = arriveTime;
    }

    public LocationStayDurationData() {

    }

    public long getDuration(String locationId) {
        Long arriveTime = locationStayDurationMap.get(locationId);
        if (arriveTime == null) {
            return 0L;
        }
        return System.currentTimeMillis() - arriveTime;
    }

    public void addLocation(String locationId, long arriveTime) {
        locationStayDurationMap.put(locationId, arriveTime);
    }

    public void clear() {
        locationStayDurationMap.clear();
    }
}
