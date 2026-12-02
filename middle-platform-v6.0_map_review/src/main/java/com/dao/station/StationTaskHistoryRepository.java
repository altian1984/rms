package com.dao.station;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

@Component
public interface StationTaskHistoryRepository extends MongoRepository<StationTaskHistory, String> {

}
