package com.dao.model;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
public interface SourceMaterialRepository extends MongoRepository<SourceMaterial, String> {

    List<SourceMaterial> findAllBySiteId(Integer siteId);

    List<SourceMaterial> findAllBySiteIdAndType(Integer siteId,String type);
}
