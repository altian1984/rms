package com.dao.station;




import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface StationDetailRepository extends MongoRepository<StationDetail, String> {

    List<StationDetail> findBySiteIdAndMapId(Integer siteId, String mapId);
}
