package com.dao.load;


import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public interface LoadCirculationRecordHistoryRepository extends MongoRepository<LoadCirculationRecordHistory, String> {

    Integer deleteAllBySiteIdAndCreateTimeBefore(Integer siteId, LocalDateTime date);

}
