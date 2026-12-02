package com.dao.task;


import com.dao.task.entity.QuickTaskGroup;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface QuickTaskGroupRepository extends MongoRepository<QuickTaskGroup, String> {

    List<QuickTaskGroup> findAllBySiteId(Integer siteId);

    void deleteAllByIdIn(List<String> ids);
}
