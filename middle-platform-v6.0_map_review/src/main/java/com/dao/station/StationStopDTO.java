package com.dao.station;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StationStopDTO {

    private String stationCode;

    private long runMaxTime = 0;

    private long lastArriveTime = 0;

    private long lastStopTime = 0;

    private long lastStayTime = 0;

    //上一个到站的数量
    private long lastHourCount = 0;

    private long nowArriveTime = 0;

    private long nowStopTime = 0;

    private long nowStayTime = 0;

    //当前小时到站的数量
    private long nowHourCount = 0;

    private long maxStopTime = 0;

    private long minStopTime = 0;

    private int maxVehicleCount = 0;

    private long stationNoVehicleTime = 0;

    private int maxInTransit = 0;

    private long noInTransitTime = 0L;

    private String period;

    private long arriveStationTimeStamp = 0;

    private long leaveStationTimeStamp = 0;

    public void addNoVehicleTime(long time){
        stationNoVehicleTime += time;
    }
}
