package com.dao.charger.service;

import com.dao.charger.entity.ChargeRecord;
import com.dao.charger.repository.ChargeRecordRepository;
import com.dao.common.log.RMSLogService;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.translate.I18nService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * @author wangrifeng
 * @date 2019-01-31 15:01
 */
@Slf4j
@Service
public class ChargeRecordService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ChargeRecordRepository chargeRecordRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    @LazyInjectOnce
    private TaskLogService taskLogService;

    /**
     * 根据taskId查询充电记录
     * @param taskId
     * @return
     */
    public ChargeRecord getChargeRecordByTaskId(Integer siteId,String taskId){
        //防止充电end和保存充电记录并发保存数据库的问题
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        ChargeRecord chargeRecord = commonSiteMemory.getChargeRecordMap().get(taskId);
        if(chargeRecord == null){
            chargeRecord = chargeRecordRepository.findById(taskId).orElse(null);
        }
        return chargeRecord;

//        Optional<ChargeRecord> chargeRecordRepositoryById =chargeRecordRepository.findById(taskId);
//        if(chargeRecordRepositoryById.isPresent()){
//            return chargeRecordRepositoryById.get();
//        }
//        return null;
    }

    /**
     * 记录充电完成
     * @param taskId
     * @param finishReason
     */
    public void recordChargeFinish(Integer siteId, String taskId, String finishReason, VehicleInfo vehicleInfo) {
        ChargeRecord chargeRecord = this.getChargeRecordByTaskId(siteId,taskId);
        if (chargeRecord != null) {
            if (vehicleInfo != null) {
                if (chargeRecord.getFinishChargingBattery() == null) {
                    chargeRecord.setFinishChargingBattery(vehicleInfo.getBattery());
                }
                if (chargeRecord.getFinishChargingVoltage() == null){
                    chargeRecord.setFinishChargingVoltage(vehicleInfo.getBatteryVoltage());
                }
                if (chargeRecord.getFinishChargingBatteryTemperature() == null){
                    chargeRecord.setFinishChargingBatteryTemperature(vehicleInfo.getBatteryTemperature());
                }
                if (chargeRecord.getStopChargingTime() == null) {
                    chargeRecord.setStopChargingTime(LocalDateTime.now());
                }
            }
            chargeRecord.setFinishReason(finishReason);
            chargeRecord.setUpdatedByUser(UserThreadLocalManager.getUserName());
            chargeRecord.setUpdateTime(LocalDateTime.now());
            chargeRecordRepository.save(chargeRecord);
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.getChargeRecordMap().remove(taskId);

    }

    public void saveChargeRecord(ChargeRecord chargeRecord){
        chargeRecordRepository.save(chargeRecord);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(chargeRecord.getSiteId());
        commonSiteMemory.getChargeRecordMap().put(chargeRecord.getTaskId(),chargeRecord);
    }

    /**
     * 记录异常情况充电断开的充电记录
     * @param siteId
     * @param taskId
     * @param vehicleCode
     * @param vehicleModel
     * @param finishChargeReason
     */
    public void recordErrorChargeRecord(Integer siteId,String taskId, String vehicleCode, String vehicleModel,String finishChargeReason){
        if (siteId == null || StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleModel)){
            rmsLogService.info(siteId, "保存充电记录失败，site[{}]或者小车id[{}]或者小车类型[{}]为空！",siteId, vehicleCode, vehicleModel);
        }
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(StringUtils.isEmpty(taskId)){
            taskId = siteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel);
        }
        VehicleInfo vehicleInfo = siteMemory.getVehicleInfoByVehicleCode(vehicleCode, vehicleModel);
        rmsLogService.debug(siteId,"小车[{}]充电任务[{}]当前充电桩异常推出充电!",vehicleCode,taskId);
        ChargeRecord chargeRecord = this.getChargeRecordByTaskId(siteId,taskId);
        if (chargeRecord != null){
            if (vehicleInfo != null){
                chargeRecord.setStopChargingTime(LocalDateTime.now());
                chargeRecord.setFinishChargingBattery(vehicleInfo.getBattery());
                chargeRecord.setFinishChargingVoltage(vehicleInfo.getBatteryVoltage());
                chargeRecord.setFinishChargingBatteryTemperature(vehicleInfo.getBatteryTemperature());
            }
            chargeRecord.setFinishReason(finishChargeReason);
            chargeRecord.setUpdateTime(LocalDateTime.now());
            chargeRecord.setUpdatedByUser(UserThreadLocalManager.getUserName());
            chargeRecordRepository.save(chargeRecord);
        }else{
            rmsLogService.debug(siteId,"小车[{}]充电任务[{}]未查询到充电记录!",vehicleCode,taskId);
        }
        siteMemory.getChargeRecordMap().remove(taskId);
        taskLogService.formatTaskLog(LogType.SYSTEM,taskId,vehicleCode,null,vehicleModel,null,null,
                siteId, TaskLogConstant.CANCEL_LOG_ID,TaskLogConstant.CANCEL_LOG_NAME,null,UserThreadLocalManager.getUserName(),finishChargeReason,null,null, LogLevel.INFO);
    }
}

