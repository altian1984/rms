package com.dao.vehicle.repository;

import com.dao.entity.vehicle.VehicleInfo;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface VehicleInfoRepository extends MongoRepository<VehicleInfo, String> {

    @Query(value = "{'id':{$in: ?0}}")
    List<VehicleInfo> findAllByIds(List<String> ids);

    List<VehicleInfo> findBySiteId(Integer siteId);

    void deleteByIdIn(List<String> ids);

}
