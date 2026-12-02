package com.dao.dto.station;

import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.util.Arrays;
import java.util.List;

@Data
public class StationCallDTO {
    Integer siteId;
    String stationType;
    String mapId;
    String stationCode;
    List<String> stationCodes;
    private int maxOrderQuantity = 3;
    List<Integer> randomLoadAngle = Arrays.asList(0, 90, 180, 270);
    private Boolean isAutoCall = false;
    private Boolean isAutoRelease = false;
    private Long callIntervalMill = 3000L;
    private Long delayReleaseSecondMill = 5000L;
    private Integer xMax = 10000000;
    private Integer yMax = 10000000;

    private String stationCallModel;
    @Transient
    private Long lastCallTime;
    @Transient
    private Long lastReleaseTime;
}
