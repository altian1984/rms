package com.dao.model;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
public interface Scene3DRepository extends MongoRepository<Scene3D, String> {

    void deleteBySiteId(Integer siteId);

    void deleteBySiteIdAndMapId(Integer siteId, String mapId);

    List<Scene3D> findAllBySiteId(Integer siteId);
}
