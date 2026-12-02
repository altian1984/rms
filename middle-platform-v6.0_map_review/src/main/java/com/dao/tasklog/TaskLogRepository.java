package com.dao.tasklog;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

/**
 * @author qianl
 * @description:
 * @date 2021-11-25
 */
public interface TaskLogRepository extends MongoRepository<TaskLog,String> {

    List<TaskLog> getTaskLogsByTaskIdAndVehicleCode(String taskId, String vehicleCode);

    List<TaskLog> getTaskLogsByTaskId(String taskId);

    List<TaskLog> getTaskLogsByVehicleCode(String vehicleCode);

    List<TaskLog> findAllByTaskIdAndLocationIdAndLogId(String taskId,String locationId,String logId);

    List<TaskLog> findAllByTaskIdAndLocationIdAndLogIdAndDescription(String taskId,String locationId,String logId,String description);

    List<TaskLog> findAllBySiteId(Integer siteId);

    TaskLog findFirstBySiteIdAndDeviceIdAndLogIdOrderByUpdateTimeDesc(Integer siteId, String deviceId, String logId);

    TaskLog findFirstBySiteIdAndChargerIdAndLogIdOrderByUpdateTimeDesc(Integer siteId, String chargerId, String logId);

    List<TaskLog> findAllBySiteIdAndTaskIdAndLocationIdAndLogIdAndVehicleCode(Integer siteId, String taskId, String locationId, String logId, String vehicleCode);

    List<TaskLog> findAllBySiteIdAndTaskIdAndLogNameAndLogIdAndVehicleCode(Integer siteId, String taskId, String logName, String logId, String vehicleCode);

    @Query(value = "{'id':{$in: ?0}}")
    List<TaskLog> findAllByIds(List<String> ids);

}
