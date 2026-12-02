package com.dao.vehicle.service;

import com.dao.alert.AlertCenterService;
import com.dao.dto.adapter.vehicle.AdapterTaskStatus;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.statistic.service.VehicleStatusRecordService;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskType;
import com.dao.util.Constant;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.repository.VehicleStatusRepository;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertType;
import com.dao.common.lock.LockChargerValue;
import com.dao.common.log.RMSLogService;
import com.dao.entity.vehicle.status.ErrorStatus;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.task.entity.VehicleWaitTask;
import com.dao.translate.I18nService;
import com.dao.webhook.service.MessagePushDispatcher;
import com.dao.webhook.service.WebHookPushService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component(Constant.VEHICLE_STATUS + Constant.NORMAL)
public class VehicleStatusServiceImpl implements VehicleStatusService {

    protected RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    protected I18nService i18nService;

    @Autowired
    protected AlertCenterRepository alertCenterRepository;

    @Autowired
    protected VehicleStatusRepository vehicleStatusRepository;

    @Autowired
    protected AlertCenterService alertCenterService;

    @Autowired
    protected VehicleStatusRecordService vehicleStatusRecordService;

    @Autowired
    protected WebHookPushService webHookPushService;

    @Autowired
    protected MessagePushDispatcher messagePushDispatcher;

    @Autowired
    protected TargetLocationLockService targetLocationLockService;


    /**
     * 小车进入StandBy状态，调用方法时，小车一般是还处于锁定状态，根据是否要充电、是否有待执行任务来决定是否要解锁或换锁
     *
     * @param
     * @param vehicleCode
     */
    @Override
    public void goIntoVehicleStatusIdle(Integer siteId, String vehicleCode, String vehicleModel) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (vehicleInfo == null) {
            rmsLogService.debug(null, "小车[{}]准备进入Idle状态，但小车实体不存在", vehicleCode);
            return;
        }
        //String currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);

        if (vehicle == null) {
            return;
        }

        LockChargerValue lockChargerValue = commonSiteMemory.getChargerLockedByVehicleCode(vehicleCode, vehicle.getVehicleModel());

        //空闲小车保证当前位置锁着，不让其他车经过,先锁，再解开其他不是当前位置的目标点
        targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(), vehicleInfo);
        //小车在进入空闲时，状态不正常，比如举升着货架（vehicleRealTimeDTO.getStatus().intValue() == 0xFF ），就会将小车设置为error
        //TODO 由于充电时候，充电桩离线后，小车会立刻变为空闲， 这时候小车有可能在 直行，充电，转弯等状态，所以暂时不加这三个判断
        boolean isEmpty = true;
        String loadCode = null;
        if(!CollectionUtils.isEmpty(vehicleInfo.getContainers())){
            for(Container container : vehicleInfo.getContainers()){
                if(container.getLoadUniqueId() != null){
                    isEmpty = false;
                    loadCode = container.getLoadCode();
                    break;
                }
            }
        }
        if (!isEmpty) {
            goIntoVehicleStatusError(siteId, vehicleCode, vehicleModel,null, "wcs.vehicleErrorReason.vehicleStatusError",vehicleCode,loadCode);
            return;
        }
        /*if (vehicle.getStatusFlag() != null && !isForceStandBy && vehicleRealTimeDTO.getStatusFlag() == 1 && rcsTaskStatusDTO.getVehicleModel().equals(VehicleModel.Normal)) {
            goIntoVehicleStatusError(vehicleRealTimeDTO.getSiteId(), vehicleRealTimeDTO.getVehicleCode(), null, "wcs.vehicleErrorReason.vehicleStatusError", vehicleRealTimeDTO.getStatus(), vehicleRealTimeDTO.getStatusFlag());
            return;
        }*/

        /*if (currentTaskId != null) {
            VehicleTask pipeline = latentSiteMemory.getTaskFromPipelineByTaskId(currentTaskId);
            VehicleTask execute = latentSiteMemory.getTaskFromExecute(currentTaskId);
            if(pipeline == null && execute == null){
                wcsLogService.warn(siteId, "小车[{}]准备进入Standby状态，但还有Task[{}]相关联", vehicleCode, currentTaskId);
                latentSiteMemory.unbindVehicleAndTask(vehicleCode);
            }else{
                wcsLogService.warn(siteId, "小车[{}]无法进入Standby状态，当前还有执行任务[{}]", vehicleCode, currentTaskId);
                return;
            }
        }*/

        if (lockChargerValue != null) {
            rmsLogService.warn(siteId, "小车[{}]准备进入Idle状态，但还有Charger[{}]相关联", vehicleCode, lockChargerValue.getChargerId());
        }
        VehicleWorkStatusDTO preStatusDto = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);

        VehicleStatus preStatus = null;
        if (preStatusDto != null) {
            preStatus = preStatusDto.getVehicleStatus();
        }

        VehicleWorkStatusDTO vehicleWorkStatusDTO = this.updateVehicleStatus(vehicleCode, vehicle.getVehicleType(), vehicleModel, VehicleStatus.Idle, commonSiteMemory);

        VehicleStatus currentStatus = null;
        ErrorStatus errorStatus = null;
        String vehicleType = null;
        if (vehicleWorkStatusDTO != null) {
            currentStatus = vehicleWorkStatusDTO.getVehicleStatus();
            vehicleType = vehicleWorkStatusDTO.getVehicleType();
            errorStatus = vehicleWorkStatusDTO.getErrorStatus();
        }
        //小车进入standby状态清除 小车告警信息
        AlertCenter alertCenter = commonSiteMemory.getAlertCenter(AlertType.VEHICLE_ALERT, vehicleCode, "", vehicleType);
        if (null != alertCenter) {
            if (!vehicle.getIsHighTemperature()) {
                alertCenter.setIsDismissed(true);
                alertCenter.setUpdateTime(LocalDateTime.now());
                alertCenter.setDismissedTime(LocalDateTime.now());
                alertCenter.setDismissedUserName("system");
                alertCenter.setUpdatedByUser("system");
//                alertCenterRepository.save(alertCenter);
                alertCenterRepository.delete(alertCenter);
                alertCenterService.deleteAlertCenter(AlertType.VEHICLE_ALERT, null, vehicleCode, "", vehicleType,commonSiteMemory);
                rmsLogService.debug(siteId, "小车[{}]状态变为Idle,清除小车告警", vehicleCode);
                if (!StringUtils.isEmpty(vehicleCode) && vehicleWorkStatusDTO != null) {
                    vehicleWorkStatusDTO.setAlertItemLevel(null);
                }
            }
        }
        //同时删除 关联小车的所有的任务告警
        List<AlertCenter> taskAlertList = commonSiteMemory.deleteVehicleTaskAlertCenter(vehicleCode, vehicleType);
        rmsLogService.debug(siteId, "小车[{}]状态变为Idle,清除任务告警", vehicleCode);
        if (!CollectionUtils.isEmpty(taskAlertList)) {
//            alertCenterRepository.saveAll(taskAlertList);
            alertCenterRepository.deleteAll(taskAlertList);
            if (!StringUtils.isEmpty(vehicleCode) && vehicleWorkStatusDTO != null) {
                vehicleWorkStatusDTO.setAlertItemLevel(null);
            }
        }
        //记录小车状态时长，统计小车状态时长报表
        vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, VehicleStatus.Idle, OnlineStatus.ONLINE,errorStatus);
        rmsLogService.debug(siteId, "小车[{}]状态: {}->Idle", vehicleCode, preStatus);
        changeVehicleOnline(siteId, vehicleCode, vehicleModel, OnlineStatus.ONLINE);
        messagePushDispatcher.pushVehicleMessage(vehicleInfo, vehicleWorkStatusDTO, commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel));
    }

    /**
     * vehicle变为Working状态
     *
     * @param vehicleCode
     */
    @Override
    public void goIntoVehicleStatusWorking(Integer siteId, String vehicleCode, String vehicleModel) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (vehicleInfo == null) {
            rmsLogService.debug(null, "小车[{}]准备进入Standby状态，但小车实体不存在", vehicleCode);
            return;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        if (vehicle == null) {
            return;
        }
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
        String vehicleType = null;

        if (vehicleWorkStatusDTO != null) {
            vehicleType = vehicleWorkStatusDTO.getVehicleType();
        }
        //小车进入working状态清除 小车告警信息
        AlertCenter alertCenter = commonSiteMemory.getAlertCenter(AlertType.VEHICLE_ALERT, vehicleCode, "", vehicleType);
        if (null != alertCenter) {
            if (!vehicle.getIsHighTemperature()) {
                alertCenter.setIsDismissed(true);
                alertCenter.setUpdateTime(LocalDateTime.now());
                alertCenter.setDismissedTime(LocalDateTime.now());
                alertCenter.setDismissedUserName("system");
                alertCenter.setUpdatedByUser("system");
//                alertCenterRepository.save(alertCenter);
                alertCenterRepository.delete(alertCenter);
                alertCenterService.deleteAlertCenter(AlertType.VEHICLE_ALERT, null, vehicleCode, "", vehicleType,commonSiteMemory);
                rmsLogService.debug(siteId, "小车[{}]状态变为Working,清除小车告警", vehicleCode);
                if (!StringUtils.isEmpty(vehicleCode) && vehicleWorkStatusDTO != null) {
                    vehicleWorkStatusDTO.setAlertItemLevel(null);
                }
            }
        }
        //设置小车在工作状态
        if (null != vehicleInfo.getCurrentLocationId()) {
            commonSiteMemory.unlockTemporaryLockCell(vehicleInfo, vehicleInfo.getCurrentLocationId());
        }
        vehicleWorkStatusDTO = updateVehicleStatus(vehicleCode, vehicleInfo.getVehicleType(), vehicleModel, VehicleStatus.Working, commonSiteMemory);
        //记录小车状态时长，统计小车状态时长报表
        vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, VehicleStatus.Working, vehicleWorkStatusDTO.getOnlineStatus(),vehicleWorkStatusDTO.getErrorStatus());
        //记录任务动作时长
        messagePushDispatcher.pushVehicleMessage(vehicleInfo, vehicleWorkStatusDTO, commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel));
        rmsLogService.debug(siteId, "小车[{}]状态变为Working", vehicleCode);
    }

    @Override
    public void goIntoVehicleStatusStandBy(Integer siteId, String vehicleCode, String vehicleModel, VehicleWaitTask vehicleWaitTask) {
        if(vehicleWaitTask == null){
            vehicleWaitTask = new VehicleWaitTask();
        }
        vehicleWaitTask.setCurrentTime(System.currentTimeMillis());
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (vehicleInfo == null) {
            return;
        }

        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        if (vehicle == null) {
            return;
        }

        //设置小车在工作状态
        //updateVehicleStatus(vehicleCode, vehicle.getVehicleType(),vehicleModel, VehicleStatus.StandBy, commonSiteMemory);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);


        if (vehicleWorkStatusDTO != null) {
            vehicleWorkStatusDTO.setVehicleWaitTask(vehicleWaitTask);
            vehicleWorkStatusDTO.setVehicleStatus(VehicleStatus.StandBy);
            vehicleWorkStatusDTO.setTimeStamp(System.currentTimeMillis());
            commonSiteMemory.saveVehicleWorkStatus(vehicleWorkStatusDTO);
        } else {
            vehicleWorkStatusDTO = commonSiteMemory.saveVehicleStatus(vehicleCode, VehicleStatus.StandBy, vehicle.getVehicleType(), vehicleModel);
            vehicleWorkStatusDTO.setVehicleWaitTask(vehicleWaitTask);
        }

        if (null != vehicleInfo.getCurrentLocationId()) {
            commonSiteMemory.unlockTemporaryLockCell(vehicleInfo, vehicleInfo.getCurrentLocationId());
        }
        //记录小车状态时长，统计小车状态时长报表
        vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, VehicleStatus.StandBy,vehicleWorkStatusDTO.getOnlineStatus(),vehicleWorkStatusDTO.getErrorStatus());
        rmsLogService.debug(siteId, "小车[{}]状态变为Waiting,Waiting时间[{}]", vehicleCode, vehicleWaitTask.getWaitTime());
        messagePushDispatcher.pushVehicleMessage(vehicleInfo, vehicleWorkStatusDTO, commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel));
    }

    /**
     * @param
     * @param vehicleCode
     */
    @Override
    public void goIntoVehicleStatusCharging(Integer siteId, String vehicleCode, String vehicleModel) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (vehicleInfo == null) {
            return;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        if (vehicle == null) {
            return;
        }
        //设置小车在充电状态
        VehicleWorkStatusDTO vehicleWorkStatusDTO = updateVehicleStatus(vehicleCode, vehicle.getVehicleType(), vehicleModel, VehicleStatus.Charging, commonSiteMemory);

        if (null != vehicleInfo.getCurrentLocationId()) {
            commonSiteMemory.unlockTemporaryLockCell(vehicleInfo, vehicleInfo.getCurrentLocationId());
        }
        //记录小车状态时长，统计小车状态时长报表
        vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, VehicleStatus.Charging, vehicleWorkStatusDTO.getOnlineStatus(), vehicleWorkStatusDTO.getErrorStatus());
        rmsLogService.debug(siteId, "小车[{}]状态变为Chargering", vehicleCode);
        messagePushDispatcher.pushVehicleMessage(vehicleInfo, vehicleWorkStatusDTO, commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel));
    }

    /**
     * @param
     * @param vehicleCode
     */
    @Override
    public void goIntoVehicleStatusConnecting(Integer siteId, String vehicleCode, String vehicleModel) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (vehicleInfo == null) {
            return;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        if (vehicle == null) {
            return;
        }

        //设置小车在连接状态
        VehicleWorkStatusDTO vehicleWorkStatusDTO = updateVehicleStatus(vehicleCode, vehicle.getVehicleType(), vehicleModel, VehicleStatus.Connecting, commonSiteMemory);
        //记录小车状态时长，统计小车状态时长报表
        vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, VehicleStatus.Connecting, vehicleWorkStatusDTO.getOnlineStatus(), vehicleWorkStatusDTO.getErrorStatus());
        rmsLogService.debug(siteId, "小车[{}]Connecting...", vehicleCode);
        messagePushDispatcher.pushVehicleMessage(vehicleInfo, vehicleWorkStatusDTO, commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel));
    }


    /**
     * 判断vehicle是否真正需要发送离线信息
     *
     * @param
     * @param
     * @return
     */
    public void changeVehicleOnline(Integer siteId, String vehicleCode, String vehicleModel, OnlineStatus onlineStatus) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (vehicleInfo == null) {
            rmsLogService.debug(null, "小车[{}]准备进入Idle状态，但小车vehicleInfo实体不存在", vehicleCode);
            return;
        }

        //String currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);

        if (vehicle == null) {
            rmsLogService.trace(siteId, "小车[{}][{}]更新状态[{}]，但小车vehicle实体不存在!", vehicleModel, vehicleInfo, onlineStatus);
            return;
        }

        //空闲小车保证当前位置锁着，不让其他车经过,先锁，再解开其他不是当前位置的目标点
        //commonSiteMemory.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentCellId(),vehicleInfo);

        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
        VehicleStatus vehicleStatus = null;
        VehicleWaitTask vehicleWaitTask = null;
        if (vehicleWorkStatusDTO == null) {
            String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel);
            if (taskId != null) {
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                if (vehicleTask == null) {
                    vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                }
                if (vehicleTask != null) {
                    if (TaskStatus.Wait.equals(vehicleTask.getTaskStatus())) {
                        vehicleStatus = VehicleStatus.StandBy;
                        vehicleWaitTask = vehicleTask.getVehicleWaitTask();
                    } else if (VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())) {
                        vehicleStatus = VehicleStatus.Charging;
                    } else {
                        vehicleStatus = VehicleStatus.Working;
                    }
                } else {
                    vehicleStatus = VehicleStatus.Working;
                }
            } else {
//                if(OnlineStatus.OFFLINE.equals(onlineStatus)){
//                    vehicleStatus = VehicleStatus.Error;
//                }else{
//                    vehicleStatus = VehicleStatus.Connecting;
//                }
                if (OnlineStatus.OFFLINE.equals(onlineStatus)) {
                    vehicleStatus = VehicleStatus.Connecting;
                } else if (OnlineStatus.ONLINE.equals(onlineStatus)
                        && (vehicleInfo.getAdapterTaskStatus() == null || AdapterTaskStatus.NoTask.equals(vehicleInfo.getAdapterTaskStatus()))) {
                    //vehicleStatus = VehicleStatus.Idle;
                    goIntoVehicleStatusIdle(siteId, vehicleCode, vehicleModel);
                    return;
                }
                //vehicleStatus = VehicleStatus.Connecting;
            }
        } else {
            if (VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus())) {
//                if(OnlineStatus.OFFLINE.equals(onlineStatus)){
//                    vehicleStatus = VehicleStatus.Error;
//                }else{
//                    vehicleStatus = VehicleStatus.Connecting;
//                }
                if (OnlineStatus.OFFLINE.equals(onlineStatus)) {
                    vehicleStatus = VehicleStatus.Connecting;
                }
            }
            if (OnlineStatus.ONLINE.equals(onlineStatus)) {
                if (VehicleStatus.Connecting.equals(vehicleWorkStatusDTO.getVehicleStatus())) {
                    //vehicleStatus = VehicleStatus.Idle;
                    String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel);
                    if (taskId == null && (vehicleInfo.getAdapterTaskStatus() == null || AdapterTaskStatus.NoTask.equals(vehicleInfo.getAdapterTaskStatus()))) {
                        goIntoVehicleStatusIdle(siteId, vehicleCode, vehicleModel);
                        return;
                    }
                }
            }
            vehicleWaitTask = vehicleWorkStatusDTO.getVehicleWaitTask();
        }

        if (vehicleStatus != null) {
            vehicleWorkStatusDTO = commonSiteMemory.saveVehicleStatus(vehicleCode, vehicleStatus, vehicleInfo.getVehicleType(), vehicleModel);
            //记录小车状态时长，统计小车状态时长报表
            vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, vehicleStatus, onlineStatus, vehicleWorkStatusDTO.getErrorStatus());
        }
        if (vehicleWorkStatusDTO != null) {
            vehicleWorkStatusDTO.setOnlineStatus(onlineStatus);
            vehicleWorkStatusDTO.setVehicleWaitTask(vehicleWaitTask);
            commonSiteMemory.saveVehicleWorkStatus(vehicleWorkStatusDTO);
            if (!onlineStatus.equals(vehicleWorkStatusDTO.getOnlineStatus())) {
                rmsLogService.trace(siteId, "小车[{}][{}]更新状态[{}]当前状态[{}][{}][{}]", vehicleModel,
                        vehicleCode, onlineStatus, vehicleWorkStatusDTO.getVehicleStatus(),
                        vehicleWorkStatusDTO.getOnlineStatus(), vehicleWorkStatusDTO.getErrorStatus());
            }
        } else {
            rmsLogService.trace(siteId, "小车[{}][{}]当前无状态!", vehicleModel, vehicleCode);
        }
        messagePushDispatcher.pushVehicleMessage(vehicleInfo, vehicleWorkStatusDTO, commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel));
    }

    @Override
    public void goIntoVehicleStatusError(Integer siteId, String vehicleCode, String vehicleModel,
                                         String taskId, String errorReason, Object... arguments) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (vehicleInfo == null) {
            return;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        if (vehicle == null) {
            return;
        }
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
        if (vehicle.getIsHighTemperature()) {
            updateVehicleStatus(vehicleCode, vehicle.getVehicleType(), vehicleModel, VehicleStatus.Error, commonSiteMemory);
            vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
            vehicleWorkStatusDTO.setErrorStatus(ErrorStatus.ERROR);
            //记录小车状态时长，统计小车状态时长报表
            vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, VehicleStatus.Error, vehicleWorkStatusDTO.getOnlineStatus(), ErrorStatus.ERROR);
            rmsLogService.debug(siteId, "小车[{}]进入error状态...", vehicleCode);
            vehicleStatusRepository.save(vehicleWorkStatusDTO);
        } else {
            if ((vehicleWorkStatusDTO != null && VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus())) || errorReason != null) {
//            updateTaskLoadRecord(siteId,vehicleCode,vehicleWorkStatusDTO.getVehicleStatus());
                if (errorReason != null) {
                    errorReason = i18nService.getValueFromI18n(errorReason);
                    rmsLogService.vehicleErrorOnly(siteId, vehicleCode, vehicle.getVehicleType(),
                            vehicle.getVehicleModel(), vehicleInfo.getCurrentLocationId(), taskId,
                            "platform.vehicleErrorOnly.title.vehicleBeErrorStatus", errorReason, arguments);
                }
//            else {
//                rmsLogService.vehicleErrorNotification(siteId,taskId,vehicleCode,vehicleInfo.getVehicleType(),vehicleInfo.getAdapterType(), "platform.errorNotification.title.vehicle.vehicleError", errorReason, arguments);
//            }
                //设置小车状态为错误
//            updateVehicleStatus(vehicleCode, vehicle.getVehicleType(), VehicleStatus.Error, commonSiteMemory);
                vehicleWorkStatusDTO = updateVehicleStatus(vehicleCode, vehicle.getVehicleType(), vehicleModel, VehicleStatus.Error, commonSiteMemory);
                //记录小车状态时长，统计小车状态时长报表
                vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, VehicleStatus.Error, vehicleWorkStatusDTO.getOnlineStatus(), ErrorStatus.ERROR);
                vehicleWorkStatusDTO.setErrorStatus(ErrorStatus.ERROR);
                rmsLogService.debug(siteId, "小车[{}]进入error状态...", vehicleCode);
                vehicleStatusRepository.save(vehicleWorkStatusDTO);
            }
        }
        messagePushDispatcher.pushVehicleMessage(vehicleInfo, vehicleWorkStatusDTO,
                commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel));
    }

    @Override
    public void goIntoVehicleStatusWarn(Integer siteId, String vehicleCode, String vehicleModel,
                                        String taskId, String errorReason, Object... arguments) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (vehicleInfo == null) {
            return;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        if (vehicle == null) {
            return;
        }
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);

        if (vehicleWorkStatusDTO != null && VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())) {
            //设置小车状态为错误
            //updateVehicleStatus(vehicleCode, vehicle.getVehicleType(), VehicleStatus.Error, commonSiteMemory);
            vehicleWorkStatusDTO.setErrorStatus(ErrorStatus.WARNING);
            vehicleStatusRecordService.updateVehicleStatusRecord(siteId, vehicleCode, vehicleModel, vehicleWorkStatusDTO.getVehicleStatus(), vehicleWorkStatusDTO.getOnlineStatus(), ErrorStatus.WARNING);
            vehicleStatusRepository.save(vehicleWorkStatusDTO);
        }
        messagePushDispatcher.pushVehicleMessage(vehicleInfo, vehicleWorkStatusDTO,
                commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel));
    }

    @Override
    public boolean vehicleIsEmpty(Integer siteId, String vehicleCode, String vehicleModel) {
        boolean isEmpty = true;
        String vehicleUniqueId = Util.createId(siteId, vehicleModel, vehicleCode);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
        if (vehicleInfo.getContainers() != null) {
            long count = vehicleInfo.getContainers().stream()
                    .filter(container -> container.getLoadUniqueId() != null && !container.getLoadUniqueId().equals("0")).count();
            if (count > 0) {
                isEmpty = false;
            }
        }
        return isEmpty;
    }


    public VehicleWorkStatusDTO updateVehicleStatus(String vehicleCode, String vehicleType, String vehicleModel,
                                    VehicleStatus vehicleStatus, CommonSiteMemory commonSiteMemory) {
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.saveVehicleStatus(vehicleCode, vehicleStatus, vehicleType, vehicleModel);
        if (!VehicleStatus.StandBy.equals(vehicleStatus)) {
            vehicleWorkStatusDTO.setVehicleWaitTask(null);
        }
        return vehicleWorkStatusDTO;
    }

    public List<VehicleWorkStatusDTO> getVehicleWorkStatusBySiteId(Integer siteId) {
        return vehicleStatusRepository.findBySiteId(siteId);
    }

}
