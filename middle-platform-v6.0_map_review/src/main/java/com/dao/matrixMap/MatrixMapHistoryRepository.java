package com.dao.matrixMap;

import com.dao.matrixMap.entity.MapHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface MatrixMapHistoryRepository extends MongoRepository<MapHistory, String> {

    List<MapHistory> findBySiteIdAndMapIdOrderByEditedDateDesc(Integer siteId, String mapId);

    Long countBySiteIdAndMapId(Integer siteId, String mapId);

    @Query(value= "{'siteId':?0, 'mapId':?1}", fields="{'siteId':1,'historyVersion':2,'mapId':3,'isActive':4,'eVer':5,'mVer':6,'editor':8,'editedDate':9}")
    List<MapHistory> getBySiteIdAndMapIdOrderByEditedDateDesc(Integer siteId, String mapId);
}
