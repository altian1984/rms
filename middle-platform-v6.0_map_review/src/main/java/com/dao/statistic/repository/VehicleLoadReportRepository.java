package com.dao.statistic.repository;

import com.dao.statistic.entity.VehicleLoadReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface VehicleLoadReportRepository extends MongoRepository<VehicleLoadReport, String> {

    List<VehicleLoadReport> findAllByPeriod(String period);
}
