package com.dao.vehicle.adapter;

import com.dao.common.log.RMSLogService;
import com.dao.scene.charger.VehicleChargeService;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.vehicle.service.VehicleStatusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AdapterVehicleService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public SimulatorService getSimulatorService(String adapterType){
        SimulatorService simulatorService = (SimulatorService) SpringUtil.getBean(Constant.SIMULATOR_HANDLER+adapterType);
        if(simulatorService == null){
            simulatorService = (SimulatorService) SpringUtil.getBean(Constant.ADAPTER_ABUTMENT+adapterType);
        }
        return simulatorService;
    }

    public VehicleStatusService getVehicleStatusService(String adapterType){
        VehicleStatusService vehicleStatusService = (VehicleStatusService) SpringUtil.getBean(Constant.VEHICLE_STATUS+adapterType);
        if(vehicleStatusService == null){
            vehicleStatusService = (VehicleStatusService) SpringUtil.getBean(Constant.ADAPTER_ABUTMENT+adapterType);
        }
        if(vehicleStatusService == null){
            vehicleStatusService = (VehicleStatusService) SpringUtil.getBean(Constant.VEHICLE_STATUS+Constant.NORMAL);
        }
        return vehicleStatusService;
    }

    public VehicleChargeService getVehicleChargeService(String adapterType){
        VehicleChargeService vehicleChargeService = (VehicleChargeService) SpringUtil.getBean(Constant.VEHICLE_CHARGE + adapterType);
        if(vehicleChargeService == null){
            vehicleChargeService = (VehicleChargeService) SpringUtil.getBean(Constant.ADAPTER_ABUTMENT + adapterType);
        }
        if(vehicleChargeService == null){
            vehicleChargeService = (VehicleChargeService) SpringUtil.getBean(Constant.VEHICLE_CHARGE+Constant.NORMAL);
        }
        return vehicleChargeService;
    }

}
