package com.dao.vehicle.adapter.example;

import com.dao.vehicle.adapter.AdapterVehicleStatusInter;
import com.dao.dto.msg.vda5050.*;
import com.dao.entity.vehicle.VehicleInfoIdentify;

/**
 * @author Jie.Tan
 * @date 2022/4/19 5:32 PM
 */
public class MushinySorterStatusFeedbackExample implements AdapterVehicleStatusInter
{
    @Override
    public void VehicleLogin(VehicleInfoIdentify vehicleInfoIdentify, VehicleLoginDTO vehicleLoginDTO) {

    }

    @Override
    public void VehicleStatusInfo(VehicleInfoIdentify vehicleInfoIdentify, VehicleStatusDTO vehicleStatusDTO) {

    }

    @Override
    public void VehicleUpdateModuleInfo(VehicleInfoIdentify vehicleInfoIdentify, VehicleModuleDTO vehicleModuleDTO) {

    }

    @Override
    public void VehicleVisualizationUpdate(VehicleInfoIdentify vehicleInfoIdentify, VehicleVisualizationDTO visualizationDTO) {

    }

    @Override
    public void VehicleOnlineStatusUpdate(VehicleInfoIdentify vehicleInfoIdentify, Long timestamp) {

    }

    @Override
    public void VehicleErrorReport(VehicleInfoIdentify vehicleInfoIdentify, VehicleErrorDTO errorDTO) {

    }
}
