package com.dao.station;

import com.dao.dto.station.AutoTaskConfig;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

@Component
public interface StationAutoTaskConfigRepository extends MongoRepository<AutoTaskConfig, String> {

    @Query(value = "{'configId':?0}")
    AutoTaskConfig getAutoTaskConfig(String configId);


}
