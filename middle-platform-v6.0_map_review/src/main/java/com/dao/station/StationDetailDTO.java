package com.dao.station;


import com.dao.common.Status;
import com.dao.dto.station.StationCallDTO;
import com.dao.matrixMap.entity.logic.Station;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StationDetailDTO {

    private String stationCode;

    private Station station;

    private StationProxy stationProxy;

    private Object stationCallDTO;

    private Integer stationTask = 0;

    private Status status;

    private String updatedByUser;

    private boolean supportStatus = true;

    private Map<String,Object> additionalInfo;
}
