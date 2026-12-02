package com.dao.charger.repository;

import com.dao.charger.entity.ChargingStrategy;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-07-25 15:01
 */
public interface ChargingStrategyRepository extends MongoRepository<ChargingStrategy, String> {

    /**
     * 根据siteId和充电类型和机器人类型
     * @param siteId
     * @param chargingStrategyType
     * @param vehicleType
     * @return
     */
    //ChargingStrategy getBySiteIdAndChargingStrategyTypeAndVehicleType(Integer siteId, ChargingStrategyType chargingStrategyType, VehicleType vehicleType);

    /**
     * 根据id进行查询
     * @param id
     * @return
     */
    ChargingStrategy getById(String id);

    List<ChargingStrategy> getAllBySiteId(Integer siteId);

    /**
     * 根据siteId和chargingStrategyType查询
     * @param siteId
     * @param chargingStrategyType
     * @return
     */
    //List<ChargingStrategy> getAllBySiteIdAndChargingStrategyType(Integer siteId, ChargingStrategyType chargingStrategyType);

    /**
     *
     * @param code
     * @return
     */
    List<ChargingStrategy> getAllByCodeIn(List<String> code);

}
