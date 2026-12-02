package com.dao.statistic.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.statistic.dto.StatisticsSearchParam;
import com.dao.statistic.entity.VehicleStatusRecord;
import com.dao.statistic.service.LoadReportService;
import com.dao.statistic.service.VehicleStatusRecordService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/dao/vehicleLoad")
public class LoadReportController {
    @Autowired
    private LoadReportService loadReportService;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private VehicleStatusRecordService vehicleStatusRecordService;

    /**
     * 获取小车负载报表
     * @param param
     * @return
     */
    @PostMapping(value = "/getVehicleReports", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> getVehicleReports(@RequestBody StatisticsSearchParam param){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<String,Object> result = loadReportService.getVehicleLoadData(param, siteId);
        return new ResponseEntity(result, HttpStatus.OK);
    }

    /**
     * 获取任务负载报表
     * @param param
     * @return
     */
    @PostMapping(value = "/getTaskReports", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> getTaskReports(@RequestBody StatisticsSearchParam param){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<String,Object> result = loadReportService.getTaskData(param, siteId);
        return new ResponseEntity(result, HttpStatus.OK);
    }

    /**
     * 获取站点负载报表
     * @param param
     * @return
     */
    @PostMapping(value = "/getStationReports", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> getStationReports(@RequestBody StatisticsSearchParam param){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<String,Object> result = loadReportService.getStationData(param, siteId);
        return new ResponseEntity(result, HttpStatus.OK);
    }

    /**
     * 获取小车状态记录
     * @param param
     * @return
     */
    @PostMapping(value = "/getVehicleRecords", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<VehicleStatusRecord>> getVehicleRecords(@RequestBody StatisticsSearchParam param){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<VehicleStatusRecord> vehicleStatusRecords = vehicleStatusRecordService.findByTime(siteId,param.getStartTime(),param.getEndTime());
        return new ResponseEntity(vehicleStatusRecords, HttpStatus.OK);
    }
}
