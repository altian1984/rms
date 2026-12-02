package com.dao.storage;


import com.dao.entity.load.Load;
import com.dao.entity.storage.Storage;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface StorageRepository extends MongoRepository<Storage, String> {

    Storage findByIdAndSiteId(String id, Integer siteId);

    void deleteByIdIn(List<String> ids);

    List<Storage> findAllBySiteId(Integer siteId);

    List<Storage> findAllBySiteIdAndStorageType(Integer siteId,String storageType);

    List<Storage> findAllBySiteIdAndStorageTypeIn(Integer siteId,List<String> storageTypes);

    List<Storage> findAllByIdIn(List<String> ids);

    List<Storage> findByStorageModel(String storageModel);

    List<Storage> findAllByLandWayCodeAndLocationIdAndSiteIdAndStorageAngle(String code, String type, Integer siteId, Integer storageAngle);

}
