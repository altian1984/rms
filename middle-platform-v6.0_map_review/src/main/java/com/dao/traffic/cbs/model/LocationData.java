package com.dao.traffic.cbs.model;

import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/5/23 17:10
 */
@Data
public class LocationData {
    String locationId;
    long timestamp;

    public LocationData(String locationId, long timestamp) {
        this.locationId = locationId;
        this.timestamp = timestamp;
    }
}
