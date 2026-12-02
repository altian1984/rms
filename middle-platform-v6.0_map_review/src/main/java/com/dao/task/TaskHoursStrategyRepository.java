package com.dao.task;



import com.dao.task.entity.TaskHoursStrategy;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
public interface TaskHoursStrategyRepository extends MongoRepository<TaskHoursStrategy, String> {

    List<TaskHoursStrategy> findBySiteId(Integer siteId);

    @Query(value = "{'siteId':?0,'disabled':?1}")
    List<TaskHoursStrategy> findBySiteIdAndDisabled(Integer siteId, Boolean disabled);
}
