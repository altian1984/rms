package com.dao.statistic.entity;

import com.dao.station.StationStopDTO;
import com.dao.util.DateUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoStationReport")
@CompoundIndexes(
        {
                @CompoundIndex(name = "stationReport", def = "{siteId : 1, startTime : 1 }")
        })
public class StationHistoryReport implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    private String id;

    private Integer siteId;

    private String stationCode;

    private String period;

    /**
     * 到站次数
     */
    private long arriveCount = 0;

    /**
     * 单次到站平均用时
     */
    private long arriveTime = -1;

    /**
     * 停止点平均停车时间
     */
    private long stationStopTime = -1;

    /**
     * 站内逗留平均时间
     */
    private long stationStayTime = -1;

    /**
     * 站点最长停留时间
     */
    private long maxStopTime = -1;

    private long minStopTime = 0;

    private int maxVehicleCount = 0;

    private long stationNoVehicleTime = 0;

    private long stopNoVehicleTime = 0;

    private int maxInTransit = 0;

    private long noInTransitTime = 0L;


    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;

    public StationHistoryReport(Integer siteId,StationStopDTO stationStopDTO){
        this.siteId = siteId;
        this.stationCode = stationStopDTO.getStationCode();
        this.period = stationStopDTO.getPeriod();
        this.arriveCount = stationStopDTO.getNowHourCount();
        if(arriveCount != 0){
            this.arriveTime = stationStopDTO.getNowArriveTime()/arriveCount;
            this.stationStopTime = stationStopDTO.getNowStopTime()/arriveCount;
            this.stationStayTime = stationStopDTO.getNowStayTime()/arriveCount;
        }
        this.maxStopTime = stationStopDTO.getMaxStopTime();
        this.minStopTime = stationStopDTO.getMinStopTime();
        this.maxVehicleCount = stationStopDTO.getMaxVehicleCount();
        this.stationNoVehicleTime = stationStopDTO.getStationNoVehicleTime();
        this.stopNoVehicleTime = 3600000-stationStopDTO.getNowStopTime();
        this.maxInTransit = stationStopDTO.getMaxInTransit();
        this.noInTransitTime = stationStopDTO.getNoInTransitTime();
    }
}
