package com.dao.vehicle.repository;


import com.dao.vehicle.entity.VehicleErrorRecordHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;


/**
 * Created by Theo Zhang on 2019/2/12.
 */
public interface VehicleErrorRecordHistoryRepository extends MongoRepository<VehicleErrorRecordHistory, String> {

    Integer deleteAllBySiteIdAndCreateTimeBefore(Integer siteId, LocalDateTime date);
}
