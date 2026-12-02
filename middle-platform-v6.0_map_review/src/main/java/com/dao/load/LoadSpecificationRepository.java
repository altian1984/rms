package com.dao.load;


import com.dao.entity.load.LoadSpecification;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface LoadSpecificationRepository extends MongoRepository<LoadSpecification, String> {

    void deleteByIdIn(List<String> ids);

    List<LoadSpecification> findByLoadTypeCode(String loadTypeCode);

    LoadSpecification findBySiteIdAndCode(Integer siteId,String Code);

    List<LoadSpecification> findByIdIn(List<String> ids);

    List<LoadSpecification> findBySiteId(Integer siteId);

}
