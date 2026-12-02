package com.dao.storage;


import com.dao.entity.storage.StorageType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface StorageTypeRepository extends MongoRepository<StorageType, String> {

    List<StorageType> findAllBySiteId(Integer siteId);
}
