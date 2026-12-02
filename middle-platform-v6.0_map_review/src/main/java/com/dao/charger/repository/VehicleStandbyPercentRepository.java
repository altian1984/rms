package com.dao.charger.repository;

import com.dao.charger.entity.VehicleStandbyPercent;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/09/08
 */
public interface VehicleStandbyPercentRepository extends MongoRepository<VehicleStandbyPercent,String> {

    /**
     * 根据siteId和VehicleType查询
     * @param siteId
     * @param vehicleType
     * @return
     */
    //VehicleStandbyPercent getBySiteIdAndVehicleType(Integer siteId, VehicleType vehicleType);
}
