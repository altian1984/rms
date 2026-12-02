package com.dao.vehicle.service;

import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.task.entity.VehicleWaitTask;

public interface VehicleStatusService {

    /**
     * 小车空闲
     * @param vehicleCode
     * @param vehicleModel
     */
    void goIntoVehicleStatusIdle(Integer siteId,String vehicleCode,String vehicleModel);

    /**
     * 小车工作中
     * @param vehicleCode
     * @param vehicleModel
     */
    void goIntoVehicleStatusWorking(Integer siteId,String vehicleCode,String vehicleModel);

    /**
     * 小车待命
     * @param vehicleCode
     * @param vehicleModel
     * @param vehicleWaitTask
     */
    void goIntoVehicleStatusStandBy(Integer siteId,String vehicleCode,String vehicleModel, VehicleWaitTask vehicleWaitTask);

    /**
     * 小车充电中
     * @param vehicleCode
     * @param vehicleModel
     */
    void goIntoVehicleStatusCharging(Integer siteId,String vehicleCode,String vehicleModel);

    /**
     * 小车链接
     * @param vehicleCode
     * @param vehicleModel
     */
    void goIntoVehicleStatusConnecting(Integer siteId,String vehicleCode,String vehicleModel);

    /**
     * 小车是否在线
     * @param siteId
     * @param vehicleCode
     * @param vehicleModel
     */
    void changeVehicleOnline(Integer siteId, String vehicleCode, String vehicleModel, OnlineStatus onlineStatus);

    /**
     * 小车错误
     * @param vehicleCode
     * @param vehicleModel
     * @param taskId
     * @param errorReason
     * @param arguments
     */
    void goIntoVehicleStatusError(Integer siteId,String vehicleCode,String vehicleModel, String taskId, String errorReason, Object... arguments);

    /**
     * 小车警告
     * @param vehicleCode
     * @param vehicleModel
     * @param taskId
     * @param errorReason
     * @param arguments
     */
    void goIntoVehicleStatusWarn(Integer siteId,String vehicleCode,String vehicleModel, String taskId, String errorReason, Object... arguments);

    /**
     * 小车是否是空车
     * @param siteId
     * @param vehicleCode
     * @param vehicleModel
     * @return
     */
    boolean vehicleIsEmpty(Integer siteId,String vehicleCode,String vehicleModel);
}
