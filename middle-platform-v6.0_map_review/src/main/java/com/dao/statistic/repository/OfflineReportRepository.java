package com.dao.statistic.repository;

import com.dao.statistic.entity.OfflineReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OfflineReportRepository extends MongoRepository<OfflineReport, String> {
    List<OfflineReport> findAllBySiteIdAndQueryTimeBetween(Integer siteId, LocalDateTime startTime, LocalDateTime endTime);
}
