package com.dao.vehicle.repository;

import com.dao.entity.adapter.AdapterScript;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author Jie.Tan
 * @date 2024/12/5 17:40
 */
public interface AdapterScriptRepository extends MongoRepository<AdapterScript, String> {

    List<AdapterScript> findAllByVehicleType(String vehicleType);

    List<AdapterScript> findAllByCode(String code);

    List<AdapterScript> findAllByVehicleTypeAndCode(String vehicleType, String code);

}
