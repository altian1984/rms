package com.dao.traffic;


import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface PathActionTaskRepository extends MongoRepository<PathActionTask, String> {

    List<PathActionTask> findByTaskId(String taskId);

    void deleteByTaskIdIn(List<String> ids);
}
