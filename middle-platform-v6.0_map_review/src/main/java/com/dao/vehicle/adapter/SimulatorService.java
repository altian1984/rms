package com.dao.vehicle.adapter;

import com.dao.dto.task.vda5050.VehicleOrder;
import com.dao.entity.vehicle.Container;
import com.dao.vehicle.dto.VehicleFindDTO;

import java.util.List;

public interface SimulatorService {
    /**
     * 小车发现
     *
     * @param vehicleFindDTO
     */
    void vehicleLogin(VehicleFindDTO vehicleFindDTO);

    /**
     * 计算任务剩余时间
     *
     * @param siteId
     * @param vehicleModelCode
     * @param vehicleCode
     * @param vehicleOrder
     * @return
     */
    Long getOrderTimeCost(Integer siteId, String vehicleModelCode, String vehicleCode, VehicleOrder vehicleOrder);

    /**
     * 更新车辆的siteId
     *
     * @param siteId
     * @param vehicleModelCode
     * @param vehicleCode
     */
    void setVehicleSiteId(Integer siteId, String vehicleModelCode, String vehicleCode);

    void setVehicleMapId(Integer siteId, String mapId, String vehicleModelCode, String vehicleCode);

    void setVehicleModel(Integer siteId, String vehicleModelCode, String vehicleCode);

    void removeVehicle(Integer siteId, String vehicleModelCode, String vehicleCode);

    void clearVehicleLoad(Integer siteId, String vehicleModelCode, String vehicleCode);

    /**
     * 设置车辆储位载具信息
     * 车辆储位有变化的就会提供，不变化的不提供
     *
     * @param siteId
     * @param vehicleModelCode
     * @param vehicleCode
     * @param containerLoads
     */
    void setVehicleContainerLoads(Integer siteId, String vehicleModelCode, String vehicleCode, List<Container> containerLoads);
}
