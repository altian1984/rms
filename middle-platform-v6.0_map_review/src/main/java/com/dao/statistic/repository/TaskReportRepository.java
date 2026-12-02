package com.dao.statistic.repository;

import com.dao.statistic.entity.TaskReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TaskReportRepository extends MongoRepository<TaskReport, String>{

    List<TaskReport> findBySiteIdAndPeriod(Integer siteId,String period);

    List<TaskReport> findAllBySiteIdAndTargetLocationIdsInAndStartTimeBetween(Integer siteId, List<String> targetLocationIds, LocalDateTime startTime, LocalDateTime endTime);

    List<TaskReport> findAllBySiteIdAndStartTimeBetween(Integer siteId, LocalDateTime startTime, LocalDateTime endTime);
}
