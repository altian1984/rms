package com.dao.vehicle.adapter;

import com.dao.dto.msg.vda5050.*;
import com.dao.entity.vehicle.VehicleInfoIdentify;

/**
 * @author Jie.Tan
 * @date 2022/4/13 8:57 AMiz
 */
public interface AdapterVehicleStatusInter {

    /**
     * 小车发送登陆消息到Adapter，会调用此方法
     * @param vehicleLoginDTO
     */
    public void VehicleLogin(VehicleInfoIdentify vehicleInfoIdentify, VehicleLoginDTO vehicleLoginDTO);

    /**
     * 小车的状态更新
     * @param vehicleInfoIdentify
     * @param vehicleStatusDTO
     */
    void VehicleStatusInfo(VehicleInfoIdentify vehicleInfoIdentify, VehicleStatusDTO vehicleStatusDTO);

    /**
     * 小车的模块消息，登陆后会发送一次
     * @param vehicleModuleDTO
     */
    public void VehicleUpdateModuleInfo(VehicleInfoIdentify vehicleInfoIdentify, VehicleModuleDTO vehicleModuleDTO) ;

    /**
     * 小车的可视化消息，类似之前的实时消息。小车的点位、方向会在这里更新。一般有变化的时候会更新
     * @param visualizationDTO
     */
    public void VehicleVisualizationUpdate(VehicleInfoIdentify vehicleInfoIdentify, VehicleVisualizationDTO visualizationDTO);

    /**
     * 小车网络状态更改
     * @param vehicleInfoIdentify
     * @param timestamp 上次收到小车消息的时间戳
     */
    public void VehicleOnlineStatusUpdate(VehicleInfoIdentify vehicleInfoIdentify, Long timestamp);

    /**
     * 小车上报硬件错误
     * @param vehicleInfoIdentify
     * @param errorDTO
     */
    public void VehicleErrorReport(VehicleInfoIdentify vehicleInfoIdentify, VehicleErrorDTO errorDTO);

}
