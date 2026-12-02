package com.dao.task;


import com.dao.task.entity.QuickTask;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface QuickTaskRepository extends MongoRepository<QuickTask, String> {

    List<QuickTask> findAllBySiteId(Integer siteId);

    List<QuickTask> findAllBySiteIdAndGroupId(Integer siteId, String groupId);

    void deleteAllByIdIn(List<String> ids);

    List<QuickTask> findAllBySiteIdAndTaskCode(Integer siteId, String taskCode);

    void deleteAllByCreatedByUser(String userName);

}
