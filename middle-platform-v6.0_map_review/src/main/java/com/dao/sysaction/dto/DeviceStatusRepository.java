package com.dao.sysaction.dto;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface DeviceStatusRepository extends MongoRepository<DeviceStatusEntity, String> {
}
