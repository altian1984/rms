package com.dao.vehicle.repository;

import com.dao.entity.vehicle.Vehicle;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface VehicleRepository extends MongoRepository<Vehicle, String> {

    @Query(value = "{'id':{$in: ?0}}")
    List<Vehicle> findAllByIds(List<String> ids);

    List<Vehicle> findBySiteId(Integer siteId);

    List<Vehicle> findByVehicleCodeAndVehicleModel(String vehicleCode, String vehicleModel);

    List<Vehicle> findBySiteIdAndVehicleModel(Integer siteId, String vehicleModel);

    List<Vehicle> findBySiteIdAndVehicleCode(Integer siteId, String vehicleCode);
}
