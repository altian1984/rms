package com.dao.sso.repository;

import com.dao.sso.entity.TimeZone;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TimeZoneRepository extends MongoRepository<TimeZone, String> {
}
