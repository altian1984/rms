package com.dao.station;




import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface StationProxyRepository extends MongoRepository<StationProxy, String> {

    @Query(value = "{'siteId':?0, 'stationCode':{$in: ?1}}")
    List<StationProxy> getStationProxies(Integer siteId, List<String> stationCodes);

    List<StationProxy> findBySiteId(Integer siteId);

    List<StationProxy> findBySiteIdAndStationCode(Integer siteId, String stationCode);
}
