package com.dao.storage;

import com.dao.entity.storage.StorageColumnTemplate;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface StorageColumnTemplateRepository extends MongoRepository<StorageColumnTemplate, String> {

    List<StorageColumnTemplate> findAllBySiteId(Integer siteId);
}
