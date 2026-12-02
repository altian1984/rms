package com.dao.template.repository;


import com.dao.template.entity.FormTemplate;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

/**
 * @author：wangrifeng
 * @date: 2020/4/27
 */
@Component
public interface TemplateRepository extends MongoRepository<FormTemplate, String> {
//    FormTemplate findBysiteIdAndSystem(Integer siteId, String system);

    FormTemplate findBySiteIdAndVehicleType(Integer siteId, String vehicleType);

    void deleteBySiteId(Integer siteId);
}
