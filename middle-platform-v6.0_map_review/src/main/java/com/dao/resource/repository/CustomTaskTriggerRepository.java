package com.dao.resource.repository;

import com.dao.resource.entity.CustomTaskTrigger;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Set;

public interface CustomTaskTriggerRepository extends MongoRepository<CustomTaskTrigger, String> {

    List<CustomTaskTrigger> findAllByStatus(String status);

    List<CustomTaskTrigger> findAllBySiteId(Integer siteId);

    List<CustomTaskTrigger> findAllByIdIn(Set<String> ids);

    CustomTaskTrigger findAllById(String id);
}
