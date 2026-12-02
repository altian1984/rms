package com.dao.vehicle.repository;

import com.dao.vehicle.entity.VehicleFileTask;
import com.dao.vehicle.entity.VehicleFileTaskType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-05-27 15:44
 */
public interface VehicleFileTaskRepository extends MongoRepository<VehicleFileTask, String> {

    @Query(value = "{'siteId':?0, 'robotId':?1, 'fileStatus':?2}")
    VehicleFileTask getExecutingTask(Integer siteId, String robotId, String fileStatus);

    List<VehicleFileTask> findAllBySiteIdAndVehicleCodeAndVehicleType(Integer siteId, String vehicleCode, String vehicleType);

    List<VehicleFileTask> findAllBySiteIdAndVehicleCodeAndVehicleTypeAndVehicleFileTaskTypeOrderByUpdateTimeDesc(Integer siteId, String vehicleCode, String vehicleType, VehicleFileTaskType vehicleFileTaskType);

}
