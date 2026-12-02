package com.dao.task;


import com.dao.task.entity.TaskLimiter;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface TaskLimiterRepository extends MongoRepository<TaskLimiter, String> {

    List<TaskLimiter> findBySiteId(Integer siteId);
}
