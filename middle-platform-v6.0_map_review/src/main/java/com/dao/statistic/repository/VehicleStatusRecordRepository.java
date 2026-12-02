package com.dao.statistic.repository;

import com.dao.statistic.entity.VehicleStatusRecord;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public interface VehicleStatusRecordRepository extends MongoRepository<VehicleStatusRecord, String> {

    List<VehicleStatusRecord> findAllBySiteIdAndTimeStampBetween(Integer siteId, long startTime, long endTime);
}
