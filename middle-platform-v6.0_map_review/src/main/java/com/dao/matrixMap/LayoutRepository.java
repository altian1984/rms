package com.dao.matrixMap;



import com.dao.matrixMap.entity.Layout;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface LayoutRepository extends MongoRepository<Layout, String> {

    @Query(value = "{'siteId':?0, 'activeFlag':?1}")
    Layout getActiveMapBySite(int siteId, boolean activeFlag);

    @Query(value = "{'siteId':?0}", fields = "{'id':1,'name':1,'activeFlag':1}")
    List<Layout> getSiteMapIdList(int siteId);

    @Query(value = "{'activeFlag':true}", fields = "{'siteId':1}")
    List<Layout> findDistinctSiteIdByActiveMap();

    @Query(value = "{'siteId':?0, 'activeFlag':?1}", fields = "{'id':1,'name':1,'cellList':1}")
    Layout getActiveMapCellBySite(int siteId, boolean activeFlag);

    @Query(value = "{'activeFlag':?0}")
    List<Layout> findByActiveFlag(Boolean activeFlag);

    List<Layout> findBySiteId(Integer siteId);

    @Query(value = "{'siteId':?0,'activeFlag':?1}")
    List<Layout> findBySiteIdAndActiveFlag(Integer siteId, Boolean activeFlag);

}
