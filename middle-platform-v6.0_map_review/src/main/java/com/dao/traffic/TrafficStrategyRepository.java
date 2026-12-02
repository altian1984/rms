package com.dao.traffic;


import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
public interface TrafficStrategyRepository extends MongoRepository<TrafficStrategy, String> {

    List<TrafficStrategy> findBySiteId(Integer siteId);

    @Query(value = "{'siteId':?0,'disabled':?1}")
    List<TrafficStrategy> findBySiteIdAndDisabled(Integer siteId, Boolean disabled);
}
