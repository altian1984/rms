package com.dao.statistic.repository;

import com.dao.statistic.entity.ErrorReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ErrorReportRepository extends MongoRepository<ErrorReport,String> {
    List<ErrorReport> findAllBySiteIdAndQueryTimeBetween(Integer siteId, LocalDateTime startTime, LocalDateTime endTime);
}
