package com.dao.statistic.repository;

import com.dao.statistic.entity.MalfunctionReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface MalfunctionReportRepository extends MongoRepository<MalfunctionReport,String> {
    List<MalfunctionReport> findAllBySiteIdAndQueryTimeBetween(Integer siteId, LocalDateTime startTime, LocalDateTime endTime);
}
