package com.dao.model;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
public interface Model3DRepository extends MongoRepository<Model3D, String> {

    List<Model3D> findAllBySiteId(Integer siteId);
}
