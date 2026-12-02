package com.dao.vehicle.repository;


import com.dao.entity.model.VehicleModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface VehicleModelRepository extends MongoRepository<VehicleModel, String> {

    @Query(value = "{'code':{$in: ?0}}")
    List<VehicleModel> findAllByCodes(List<String> codes);

    List<VehicleModel> findAllByAdapterType(String adapterType);

    List<VehicleModel> findAllBySiteId(Integer siteId);

    List<VehicleModel> findAllBySiteIdAndAdapterType(Integer siteId, String adapterType);

    void deleteByCodeIn(List<String> codes);
}
