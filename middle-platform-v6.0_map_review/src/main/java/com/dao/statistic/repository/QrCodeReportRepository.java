package com.dao.statistic.repository;

import com.dao.statistic.entity.QrCodeReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface QrCodeReportRepository extends MongoRepository<QrCodeReport,String> {
    List<QrCodeReport> findAllByCodeAndSiteIdAndQueryTimeBetween(Integer code, Integer siteId, LocalDateTime createTime, LocalDateTime createTime2);
}
