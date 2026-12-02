package com.dao.statistic.service;

import com.dao.common.log.RMSLogService;
import com.dao.entity.vehicle.status.ErrorStatus;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.statistic.repository.VehicleStatusRecordRepository;
import com.dao.statistic.entity.VehicleStatusRecord;
import com.dao.util.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Slf4j
@Service
public class VehicleStatusRecordService {

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private VehicleStatusRecordRepository vehicleStatusRecordRepository;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public List<VehicleStatusRecord> findByTime(Integer siteId,LocalDateTime startTime, LocalDateTime endTime){
        return vehicleStatusRecordRepository.findAllBySiteIdAndTimeStampBetween(siteId,startTime.toInstant(ZoneOffset.of("+8")).toEpochMilli(),endTime.toInstant(ZoneOffset.of("+8")).toEpochMilli());
    }

    /**
     * 保存小车状态记录
     * @param vehicleStatusRecord
     */
    public VehicleStatusRecord saveVehicleStatusRecord(VehicleStatusRecord vehicleStatusRecord){
        return vehicleStatusRecordRepository.save(vehicleStatusRecord);
    }

    /**
     * 小车更换状态时记录更新小车状态
     * @param siteId
     * @param vehicleCode
     * @param vehicleStatus
     */
    public void updateVehicleStatusRecord(Integer siteId,String vehicleCode,String vehicleModel, VehicleStatus vehicleStatus, OnlineStatus onlineStatus, ErrorStatus errorStatus){
        if(StringUtils.isEmpty(vehicleCode) || vehicleStatus == null) return;
        VehicleStatusRecord vehicleStatusRecord = new VehicleStatusRecord();
        vehicleStatusRecord.setSiteId(siteId);
        vehicleStatusRecord.setVehicleCode(vehicleCode);
        vehicleStatusRecord.setVehicleModel(vehicleModel);
        vehicleStatusRecord.setVehicleStatus(vehicleStatus);
        vehicleStatusRecord.setOnlineStatus(onlineStatus);
        vehicleStatusRecord.setErrorStatus(errorStatus);
        vehicleStatusRecord.setTimeStamp(System.currentTimeMillis());
        this.saveVehicleStatusRecord(vehicleStatusRecord);
    }
}
