package com.dao.webhook.service;

import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertItem;
import com.dao.common.lock.LockChargerValue;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.entity.load.Load;
import com.dao.entity.lock.LockCell;
import com.dao.vehicle.dto.VehicleDetailDTO;
import com.dao.webhook.dto.EStopPushDTO;

import java.util.List;

/**
 * 信息推送接口
 */
public interface MessagePushInterface {

    /**
     * 告警推送
     * @param alertItem
     * @param alertCenter
     */
    void pushAlertCenter(AlertItem alertItem, AlertCenter alertCenter);

    /**
     * 急停区推送
     * @param eStopPushDTOList
     */
    void pushEStop(List<EStopPushDTO> eStopPushDTOList);

    /**
     * 小车详情推送
     * @param vehicleDetailDTOS
     */
    void pushVehicleMessage(List<VehicleDetailDTO> vehicleDetailDTOS);

    /**
     * 载具信息推送
     * @param load
     */
    void pushLoadMessage(Load load);

    /**
     * 小车锁格推送
     * @param lockCells
     */
    void pushVehicleLockCells(Integer siteId,List<LockCell> lockCells);

    /**
     * 目标点锁推送
     * @param lockCell
     */
    void pushTargetLock(Integer siteId,LockCell lockCell);

    /**
     * 任务充电桩锁推送
     * @param lockChargerValue
     */
    void pushTaskLockCharger(Integer siteId,LockChargerValue lockChargerValue);

    /**
     * 储位锁推送
     * @param lockStoreCellValue
     */
    void pushStorageLock(Integer siteId, LockStoreCellValue lockStoreCellValue);

    /**
     * 任务载具锁推送
     * @param siteId
     * @param loadId
     * @param loadCode
     * @param loadType
     * @param taskId
     */
    void pushTaskLockLoad(Integer siteId,String loadId,String loadCode,String loadType,String taskId);
}
