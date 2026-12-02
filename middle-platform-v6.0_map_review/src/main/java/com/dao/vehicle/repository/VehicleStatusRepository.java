package com.dao.vehicle.repository;


import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface VehicleStatusRepository extends MongoRepository<VehicleWorkStatusDTO, String> {

    List<VehicleWorkStatusDTO> findBySiteId(Integer siteId);
}
