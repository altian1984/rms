package com.dao.statistic.repository;

import com.dao.statistic.entity.StationHistoryReport;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface StationHistoryReportRepository extends MongoRepository<StationHistoryReport, String>{

}
