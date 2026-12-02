package com.dao.alert.repository;

import com.dao.alert.entity.AlertCenter;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author qianl
 * @description: 记录警告播报配置
 * @date 2021-11-25
 */
public interface AlertCenterRepository extends MongoRepository<AlertCenter,String> {

    List<AlertCenter> getAllByIsDismissedAndSiteId(boolean isDismissed, Integer siteId);
    
    List<AlertCenter> getAllBySiteIdAndTaskId(Integer siteId, String taskId);

    AlertCenter getById(String id);

    List<AlertCenter> findAllByIdIn(List<String> ids);

    List<AlertCenter> findAllBySiteIdAndVehicleCodeAndVehicleType(Integer siteId, String vehicleCode, String vehicleType);

    List<AlertCenter> findAllByChargerIdAndCreateTimeAfter(String siteId, LocalDateTime addTime);
}
