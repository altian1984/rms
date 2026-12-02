package com.dao.task;



import com.dao.task.entity.VehicleTaskDataHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public interface TaskDataHistoryRepository extends MongoRepository<VehicleTaskDataHistory, String> {

    void deleteByTaskIdIn(List<String> ids);

    List<VehicleTaskDataHistory> findAllBySiteIdAndUpdateTimeBetween(Integer siteId, LocalDateTime startTime, LocalDateTime endTime);

    List<VehicleTaskDataHistory> findAllBySiteIdAndCreateTimeGreaterThanAndUpdateTimeGreaterThan(Integer siteId, LocalDateTime createTime, LocalDateTime updateTime);

    List<VehicleTaskDataHistory> findAllBySiteIdAndUpdateTimeGreaterThan(Integer siteId, LocalDateTime updateTime);

    List<VehicleTaskDataHistory> findAllBySiteIdAndCreateTimeGreaterThanAndUpdateTimeLessThan(Integer siteId, LocalDateTime createTime, LocalDateTime updateTime);

    List<VehicleTaskDataHistory> findBySiteIdAndCustomTaskCode(Integer siteId,String customTaskCode);

}