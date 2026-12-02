package com.dao.traffic.cbs.model;

import lombok.Data;

/**
 *
 * 点位停留时间数据
 * @author Jie.Tan
 * @date 2025/5/29 17:25
 */
@Data
public class VehicleStayDurationData {

    String vehicleId;
    String locationId;
    long arriveTime;

    public VehicleStayDurationData(String locationId, long arriveTime) {
        this.locationId = locationId;
        this.arriveTime = arriveTime;
    }

    public VehicleStayDurationData() {

    }

    public long getDuration() {
        return System.currentTimeMillis() - arriveTime;
    }

}
