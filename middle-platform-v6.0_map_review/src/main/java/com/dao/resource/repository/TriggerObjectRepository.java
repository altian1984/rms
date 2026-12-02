package com.dao.resource.repository;

import com.dao.resource.entity.TriggerObject;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TriggerObjectRepository extends MongoRepository<TriggerObject, String> {

}
