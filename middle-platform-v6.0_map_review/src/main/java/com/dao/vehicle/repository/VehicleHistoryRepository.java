package com.dao.vehicle.repository;

import com.dao.entity.vehicle.VehicleHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface VehicleHistoryRepository extends MongoRepository<VehicleHistory, String> {

    List<VehicleHistory> findBySiteId(Integer siteId);
}
