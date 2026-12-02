package com.dao.traffic.estop;

import com.dao.traffic.estop.entity.EStopLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;


public interface EStopLogRepository extends MongoRepository<EStopLog, String> {

    /**
     * 根据急停操作日志
     * @param siteId
     * @param startTime
     * @param endTime
     * @return
     */
    Page<EStopLog> findAllBySiteIdAndLogTimeBetween(Integer siteId, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * 根据急停操作日志
     * @param siteId
     * @param operator
     * @param code
     * @param startTime
     * @param endTime
     * @return
     */
    @Query(value = "{'siteId': ?0, 'logTime': {$gte : ?1, $lte : ?2}}")
    Page<EStopLog> findAllBySiteIdAndOperatorAndCodeAndLogTimeBetween(Integer siteId, String operator, String code, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
}
