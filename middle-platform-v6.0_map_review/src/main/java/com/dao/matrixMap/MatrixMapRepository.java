package com.dao.matrixMap;



import com.dao.matrixMap.entity.MatrixMap;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface MatrixMapRepository extends MongoRepository<MatrixMap, String> {

    @Query(value = "{'siteId':?0, 'layoutId':?1}")
    List<MatrixMap> getActiveMapBySite(int siteId,String layoutId);

    @Query(value = "{'siteId':?0, 'layoutId':?1, 'areaCode':?2}")
    List<MatrixMap> getMatrixMapBySite(int siteId,String layoutId,String areaCode);

    @Query(value = "{'siteId':?0}", fields = "{'id':1,'name':1,'activeFlag':1}")
    List<MatrixMap> getSiteMapIdList(int siteId);

    @Query(value = "{'activeFlag':true}", fields = "{'siteId':1}")
    List<MatrixMap> findDistinctSiteIdByActiveMap();

    @Query(value = "{'id':{$in: ?0}}")
    List<MatrixMap> findByIdIn(List<String> ids);

    List<MatrixMap> findBySiteId(Integer siteId);
}
