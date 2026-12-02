package com.dao.station;


import com.dao.dto.station.AutoTaskConfig;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;

import java.util.List;
import java.util.Map;

public interface StationProxyService {

    StationProxy getStationProxy();

    Map<String,StationTypeDTO> getStationParams();

    StationProxy getStationProxyByStation(Integer siteId, Station station);

    void callAndReleaseStation(Integer siteId);

    Object getAutoTaskConfigByStationCode(Integer siteId, String stationCode);

    AutoTaskConfig saveAutoCall(Integer siteId,Object stationCallDTO);

    Integer getStationTask(Integer siteId, String stationCode);

    void executeStationTask(Integer siteId, CommonSiteMemory commonSiteMemory, Station station, StationProxy stationProxy, List<StationTask> stationTasks);

    boolean checkExpression(String expression,Map<String,Object> params);

    void release(Integer siteId,Station station);

    void finish(Integer siteId,StationTask stationTask);

    StationReport getRealTimeStationReport(Integer siteId,String stationCode);

    StationDetail changeStationDetail(StationDetail stationDetail);
}
