package com.dao.matrixMap;



import com.dao.matrixMap.entity.LayoutHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;
@Component
public interface LayoutHistoryRepository extends MongoRepository<LayoutHistory, String> {

    Long countBySiteIdAndMapId(Integer siteId, String mapId);
}
