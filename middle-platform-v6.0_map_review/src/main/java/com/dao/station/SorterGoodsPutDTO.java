package com.dao.station;

import lombok.Data;

@Data
public class SorterGoodsPutDTO extends PdaStationTaskDTO{
    private Integer putLocationId;

    private Integer changeLoadCount = 5;

    private String targetStationCode;

}
