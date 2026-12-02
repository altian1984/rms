package com.dao.vehicle.repository;

import com.dao.entity.vehicle.VehicleToolingModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author wallen
 * @date 2024/5/9 15:41
 */
@Component
public interface VehicleToolingModelRepository extends MongoRepository<VehicleToolingModel, String> {
    /**
     * 根据siteId获取所有
     *
     * @param siteId
     * @return
     */
    List<VehicleToolingModel> findAllBySiteId(Integer siteId);
}
