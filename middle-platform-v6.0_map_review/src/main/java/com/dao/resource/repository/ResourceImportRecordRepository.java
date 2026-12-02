package com.dao.resource.repository;

import com.dao.resource.entity.ResourceImportRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ResourceImportRecordRepository extends MongoRepository<ResourceImportRecord, String> {
    void deleteAllBySiteId(Integer siteId);

    List<ResourceImportRecord> findAllBySiteId(Integer siteId);
}
