package com.dao.station;




import com.dao.entity.path.TaskStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface StationTaskRepository extends MongoRepository<StationTask, String> {

    List<StationTask> findBySiteId(Integer siteId);

    List<StationTask> findBySiteIdAndStatus(Integer siteId, TaskStatus status);

    List<StationTask> findBySiteIdAndOrderId(Integer siteId, String orderId);
}
