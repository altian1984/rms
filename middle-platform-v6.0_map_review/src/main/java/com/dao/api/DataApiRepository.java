package com.dao.api;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface DataApiRepository extends MongoRepository<DataApi, String> {

    List<DataApi> findBySiteId(Integer siteId);

    List<DataApi> findAllByIdIn(List<String> ids);
}
