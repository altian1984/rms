package com.dao.task;


import com.dao.entity.path.TaskStatus;
import com.dao.task.entity.VehicleTask;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface TaskRepository extends MongoRepository<VehicleTask, String> {

    @Query(value = "{'siteId':?0, 'taskStatus':{$in: ?1}}")
    List<VehicleTask> getTasks(Integer siteId, List<TaskStatus> taskStatusList);


    @Query(value = "{'preTaskId':?0, 'preStepId': ?1}")
    List<VehicleTask> getVehicleNextTasks(String preTaskId, Integer preStepId);


    @Query(value = "{'vehicleStepTasks.vehicleCode': ?0, 'siteId':?1}")
    List<VehicleTask> getTasksByVehicle(String vehicleCode, Integer siteId);


    @Query(value = "{'siteId':?0, 'podId':?1, 'type':?2, 'taskStatus':{$in: ?3}}")
    List<VehicleTask> getWorkStationTaskByPod(Integer siteId, String podId, String vehicleTaskType, List<TaskStatus> taskStatusList);

    /**
     * 根据TaskId查询
     * @param taskId
     * @return
     */
    VehicleTask findByTaskId(String taskId);

    List<VehicleTask> findAllBySiteId(Integer siteId);

}
