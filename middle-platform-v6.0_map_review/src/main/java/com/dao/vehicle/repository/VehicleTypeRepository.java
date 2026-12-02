package com.dao.vehicle.repository;

import com.dao.entity.vehicle.VehicleType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface VehicleTypeRepository extends MongoRepository<VehicleType, String> {

    List<VehicleType> findBySiteId(Integer siteId);
}
