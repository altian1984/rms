package com.dao.api;

import com.dao.api.entity.FastApi;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface FastApiRepository extends MongoRepository<FastApi, String> {

    List<FastApi> findAllBySiteId(Integer siteId);

    void deleteByIdIn(List<String> ids);

    List<FastApi> findAllByIdIn(List<String> ids);
}
