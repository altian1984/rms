package com.dao.traffic.lock;


import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/9/25 11:03 上午
 */
public interface TemporaryCellRepository extends MongoRepository<TemporaryCell, String> {


    void deleteTemporaryCellBySiteIdAndAndVehicleUniqueIdAndLocationId(Integer siteId, String vehicleUniqueId, String locationId);

    List<TemporaryCell> getTemporaryCellsBySiteId(Integer siteId);
}
