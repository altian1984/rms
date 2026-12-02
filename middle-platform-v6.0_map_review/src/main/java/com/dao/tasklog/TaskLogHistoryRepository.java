package com.dao.tasklog;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;

/**
 * @author qianl
 * @description:
 * @date 2021-11-25
 */
public interface TaskLogHistoryRepository extends MongoRepository<TaskLogHistory,String> {

    Integer deleteAllBySiteIdAndCreateTimeBefore(Integer siteId, LocalDateTime date);
}
