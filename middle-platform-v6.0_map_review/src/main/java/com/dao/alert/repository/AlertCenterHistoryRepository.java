package com.dao.alert.repository;

import com.dao.alert.entity.AlertCenterHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;

/**
 * @author qianl
 * @description: 记录警告播报配置
 * @date 2021-11-25
 */
public interface AlertCenterHistoryRepository extends MongoRepository<AlertCenterHistory,String> {

    Integer deleteAllBySiteIdAndCreateTimeBefore(Integer siteId, LocalDateTime date);

}
