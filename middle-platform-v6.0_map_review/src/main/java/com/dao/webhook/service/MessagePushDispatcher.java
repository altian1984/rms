package com.dao.webhook.service;

import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertItem;
import com.dao.common.lock.LockChargerValue;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.common.log.RMSLogService;
import com.dao.entity.load.Load;
import com.dao.entity.lock.LockCell;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.init.SpringContextUtil;
import com.dao.memory.GlobalMemory;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleDetailDTO;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.webhook.dto.EStopPushDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class MessagePushDispatcher {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    /**
     * 推送告警
     * @param alertItem
     * @param alertCenter
     */
    public void pushAlertCenter(AlertItem alertItem, AlertCenter alertCenter) {
        if(alertCenter != null){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushAlertCenter(alertItem,alertCenter);
                            }catch (Exception e){
                                rmsLogService.error(alertCenter.getSiteId(),"推送告警信息异常:{}",Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Exception e){
                    rmsLogService.error(alertCenter.getSiteId(),"推送告警信息异常:{}",Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送急停区
     * @param eStopPushDTOList
     */
    public void pushEStop(Integer siteId,List<EStopPushDTO> eStopPushDTOList) {
        if(!CollectionUtils.isEmpty(eStopPushDTOList)){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushEStop(eStopPushDTOList);
                            }catch (Exception e){
                                rmsLogService.error(siteId,"推送急停区信息异常:{}",Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"推送急停区信息异常:{}",Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送小车变化信息
     * @param vehicleInfo
     * @param vehicleWorkStatusDTO
     * @param taskId
     */
    public void pushVehicleMessage(VehicleInfo vehicleInfo, VehicleWorkStatusDTO vehicleWorkStatusDTO, String taskId) {
        if(vehicleInfo != null){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                    vehicleDetailDTO.setVehicleInfo(vehicleInfo);
                    vehicleDetailDTO.setVehicleWorkStatusDTO(vehicleWorkStatusDTO);
                    vehicleDetailDTO.setTaskId(taskId);
                    List<VehicleDetailDTO> vehicleDetailDTOS = new ArrayList<>();
                    vehicleDetailDTOS.add(vehicleDetailDTO);
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushVehicleMessage(vehicleDetailDTOS);
                            }catch (Exception e){
                                rmsLogService.error(vehicleInfo.getSiteId(),"推送小车[{}]变化信息异常:{}",vehicleInfo.getVehicleCode(),Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Exception e){
                    rmsLogService.error(vehicleInfo.getSiteId(),"推送小车[{}]变化信息异常:{}",vehicleInfo.getVehicleCode(),Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送小车变化信息
     * @param vehicleDetailDTOS
     */
    public void pushVehicleMessage(Integer siteId,List<VehicleDetailDTO> vehicleDetailDTOS) {
        if(!CollectionUtils.isEmpty(vehicleDetailDTOS)){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushVehicleMessage(vehicleDetailDTOS);
                            }catch (Exception e){
                                rmsLogService.error(siteId,"推送小车变化信息失败:{}",Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"推送小车变化信息失败:{}",Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送载具变更消息
     * @param load
     */
    public void pushLoadMessage(Load load) {
        if(load != null){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushLoadMessage(load);
                            }catch (Exception e){
                                rmsLogService.error(load.getSiteId(),"推送载具[{}]变更消息异常:{}",load.getLoadCode(), Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Throwable e){
                    rmsLogService.error(load.getSiteId(),"推送载具[{}]变更消息异常:{}",load.getLoadCode(), Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送小车锁格变化
     * @param siteId
     * @param lockCells
     */
    public void pushVehicleLockCells(Integer siteId,List<LockCell> lockCells){
        if(!CollectionUtils.isEmpty(lockCells)){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushVehicleLockCells(siteId,lockCells);
                            }catch (Exception e){
                                rmsLogService.error(siteId,"推送小车锁格消息异常:{}", Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Throwable e){
                    rmsLogService.error(siteId,"推送小车锁格消息异常:{}", Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送目标点锁信息
     * @param siteId
     * @param lockCell
     */
    public void pushTargetLock(Integer siteId,LockCell lockCell){
        if(null != lockCell){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushTargetLock(siteId,lockCell);
                            }catch (Exception e){
                                rmsLogService.error(siteId,"推送目标点锁消息异常:{}", Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Throwable e){
                    rmsLogService.error(siteId,"推送目标点锁消息异常:{}", Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送充电桩锁信息
     * @param siteId
     * @param lockChargerValue
     */
    public void pushChargerLock(Integer siteId, LockChargerValue lockChargerValue){
        if(null != lockChargerValue){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushTaskLockCharger(siteId,lockChargerValue);
                            }catch (Exception e){
                                rmsLogService.error(siteId,"推送充电桩锁消息异常:{}", Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Throwable e){
                    rmsLogService.error(siteId,"推送充电桩锁消息异常:{}", Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送储位锁信息
     * @param siteId
     * @param lockStoreCellValue
     */
    public void pushStorageLock(Integer siteId, LockStoreCellValue lockStoreCellValue){
        if(null != lockStoreCellValue){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushStorageLock(siteId,lockStoreCellValue);
                            }catch (Exception e){
                                rmsLogService.error(siteId,"推送储位锁消息异常:{}", Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Throwable e){
                    rmsLogService.error(siteId,"推送储位锁消息异常:{}", Util.getExceptionInfo(e));
                }
            },false);
        }
    }

    /**
     * 推送载具锁信息
     * @param siteId
     * @param loadId
     * @param loadCode
     * @param loadType
     * @param taskId
     */
    public void pushLoadLock(Integer siteId,String loadId,String loadCode,String loadType,String taskId){
        if(null != loadId){
            GlobalMemory.vertx.executeBlocking(f->{
                try {
                    Map<String, MessagePushInterface> messagePushInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(MessagePushInterface.class);
                    if(!CollectionUtils.isEmpty(messagePushInterfaceMap)){
                        for(MessagePushInterface messagePushInterface : messagePushInterfaceMap.values()){
                            try {
                                messagePushInterface.pushTaskLockLoad(siteId, loadId, loadCode, loadType, taskId);
                            }catch (Exception e){
                                rmsLogService.error(siteId,"推送载具锁消息异常:{}", Util.getExceptionInfo(e));
                            }
                        }
                    }
                }catch (Throwable e){
                    rmsLogService.error(siteId,"推送载具锁消息异常:{}", Util.getExceptionInfo(e));
                }
            },false);
        }
    }
}
