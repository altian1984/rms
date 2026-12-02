package com.dao.vehicle.repository;


import com.dao.vehicle.entity.VehicleErrorRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Date;
import java.util.List;

/**
 * Created by Theo Zhang on 2019/2/12.
 */
public interface VehicleErrorRecordRepository extends MongoRepository<VehicleErrorRecord, String> {

    /**
     * 获取时间在此之前的所有数据
     * @param date
     * @return
     */
    List<VehicleErrorRecord> findAllBySiteIdAndUpdateTimeBefore(Integer siteId, Date date);
}
