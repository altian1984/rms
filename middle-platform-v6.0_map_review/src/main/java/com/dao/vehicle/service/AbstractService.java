package com.dao.vehicle.service;

import com.dao.dto.base.ResultDTO;
import com.dao.dto.msg.VehicleLoadStorageDTO;
import com.dao.dto.msg.VehicleStatusDTO;
import com.dao.entity.adapter.AdapterType;
import com.dao.entity.vehicle.status.RegisterStatus;

import java.io.InputStream;


public interface AbstractService {

    //小车发现
    ResultDTO vehicleLogin(VehicleStatusDTO vehicleStatusDTO);

    ResultDTO connectVehicle(VehicleStatusDTO vehicleStatusDTO, RegisterStatus registerStatus);

    /**
     * 适配器注册
     *
     * @param adapterType
     * @return
     */
    ResultDTO adapterRegister(AdapterType adapterType);

    //小车状态改变
    ResultDTO changeVehicleStatus(VehicleStatusDTO vehicleStatusDTO);

    //小车容器改变
    //不管小车有没有载具，只要这个小车类型是有容器的模型的，推送的这个方法都需要传一个容器信息
    ResultDTO changeVehicleContainer(VehicleStatusDTO vehicleStatusDTO);

    /**
     * 当小车释放载具时，如放下货架/货架放货等更新载具位置
     *
     * @param siteId
     * @param vehicleModel
     * @param vehicleCode
     * @param loadId 载具id
     * @param storageUniqueId 载具位置，地面货架类型的就是地面点位，料箱类型的就是货位。。。
     * @return
     */
    ResultDTO changeLoadStorage(Integer siteId,String vehicleModel,String vehicleCode,String loadId, Integer loadAngle, String storageUniqueId);

    /**
     * 更新小车载具所有信息
     *
     * @param vehicleStatusDTO
     * @param vehicleLoadStorageDTO 载具放下才需要传这个参数，其他情况传null
     * @return
     */
    ResultDTO changeVehicleAndLoadAndStorageMemory(VehicleStatusDTO vehicleStatusDTO, VehicleLoadStorageDTO vehicleLoadStorageDTO);

    /**
     * 更新小车基本信息
     * @param vehicleStatusDTO
     * @return
     */
    ResultDTO updateVehicleBaseInfo(VehicleStatusDTO vehicleStatusDTO);

    void initAdapterTranslate(String translatePath, String adapterType);

    void initAdapterTranslate(InputStream inputStream, String adapterType);
}
