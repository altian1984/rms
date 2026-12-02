package com.dao.matrixMap;



import com.dao.matrixMap.entity.ScopeInfo;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface ScopeRepository extends MongoRepository<ScopeInfo, String> {

    List<ScopeInfo> findByMapId(String mapId);

    @Query(value = "{'mapId':{$in: ?0}}")
    List<ScopeInfo> findByMapIdIn(List<String> mapIds);
}
