package com.dao.scene.charger;


import com.dao.charger.entity.ChargingStrategy;
import com.dao.entity.vehicle.Vehicle;
import com.dao.task.entity.VehicleTask;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/9/11 3:59 下午
 */
public interface VehicleChargeService {

    void checkBattery(String vehicleCode,String vehicleModel,Integer siteId);


    //List<BaseVehicleHardware> getStandByNeedChargingVehicleHardware(Integer siteId, Integer minBattery, Integer minVoltage);

    VehicleTask createChargeTask(Integer siteId, String vehicleCode, String vehicleModel, Boolean isFullCharger, ChargingStrategy chargingStrategy, Boolean isManualCharge);

    String autoFinishCharge(Integer siteId, String vehicleCode, String vehicleModel, String activeBy, Vehicle vehicle);

    boolean interruptChargerTask(Integer siteId, String vehicleCode,String vehicleModel, String chargerId, String interruptTaskId);

    boolean interruptCharging(Integer siteId, String vehicleCode,String vehicleModel, String chargerId, String interruptTaskId);

    boolean vehicleChargerMinTime(Integer siteId,String vehicleCode);

    boolean checkVehicleBatteryTemperature(Integer siteId, String vehicleCode);
}
