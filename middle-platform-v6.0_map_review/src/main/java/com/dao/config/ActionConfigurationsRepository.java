package com.dao.config;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface ActionConfigurationsRepository extends MongoRepository<ActionConfigurationsEntity, String> {

    List<ActionConfigurationsEntity> findAllBySiteId(Integer siteId);

}
