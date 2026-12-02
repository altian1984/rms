package com.dao.load;


import com.dao.entity.load.Load;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface LoadRepository extends MongoRepository<Load, String> {
    void deleteByIdIn(List<String> ids);

    List<Load> findAllBySiteId(Integer siteId);

    List<Load> findAllByIdIn(List<String> ids);

    List<Load> findAllBySiteIdAndLoadSpecificationCode(Integer siteId,String specCode);

    Load findByIdAndSiteId(String id, Integer siteId);

    List<Load> findByLocationIdAndSiteId(String locationId, Integer siteId);

    List<Load> findAllByStorageUniqueIdAndSiteId(String id, Integer siteId);
}
