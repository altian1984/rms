package com.dao.charger.repository;


import com.dao.charger.entity.IdleHoursStrategy;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/05/19
 */
public interface IdleHoursStrategyRepository extends MongoRepository<IdleHoursStrategy, String> {

    /**
     * 根据siteId查询
     * @param siteId
     * @param vehicleType
     * @return
     */
    //IdleHoursStrategy getBySiteIdAndVehicleType(Integer siteId, VehicleType vehicleType);

    /**
     * 根据siteId查询
     * @param siteId
     * @return
     */
    List<IdleHoursStrategy> findAllBySiteId(Integer siteId);

    /**
     * 根据siteId和充电策略Id查休闲策略
     * @param siteId
     * @param chargeStrategyId
     * @return
     */
    IdleHoursStrategy getBySiteIdAndChargeStrategyId(Integer siteId, String chargeStrategyId);

    /**
     * 根据siteId和闲时策略Id获取闲时策略
     * @param siteId
     * @param id
     * @return
     */
    IdleHoursStrategy getBySiteIdAndId(Integer siteId, String id);

    /**
     * 根据siteId和chargeStrategyId删除闲时策略
     * @param siteId
     * @param chargeStrategyId
     */
    void deleteAllBySiteIdAndChargeStrategyId(Integer siteId, String chargeStrategyId);
}
