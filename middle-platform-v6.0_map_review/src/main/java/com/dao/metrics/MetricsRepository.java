package com.dao.metrics;


import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

@Component
public interface MetricsRepository extends MongoRepository<MetricsTime, String> {

}
