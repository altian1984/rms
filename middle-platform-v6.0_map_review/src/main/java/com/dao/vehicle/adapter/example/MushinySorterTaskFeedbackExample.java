package com.dao.vehicle.adapter.example;

import com.dao.vehicle.adapter.AdapterTaskFeedbackInter;
import com.dao.dto.base.ErrorDTO;
import com.dao.dto.msg.vda5050.VehicleVisualizationDTO;
import com.dao.dto.task.vda5050.OrderActionFinishMsg;
import com.dao.dto.task.vda5050.OrderStepStatusMsg;
import com.dao.entity.vehicle.VehicleInfoIdentify;

/**
 * @author Jie.Tan
 * @date 2022/4/19 4:36 PM
 */
public class MushinySorterTaskFeedbackExample implements AdapterTaskFeedbackInter {

    @Override
    public void VehicleOrderFinishMsg(VehicleInfoIdentify vehicleInfoIdentify, OrderActionFinishMsg orderActionFinishMsg) {

    }

    @Override
    public void VehicleOrderStatesMsg(VehicleInfoIdentify vehicleInfoIdentify, OrderStepStatusMsg orderStepStatusMsg) {

    }

    @Override
    public void VehicleTaskStatus(VehicleInfoIdentify vehicleInfoIdentify, String orderId, VehicleVisualizationDTO visualizationDTO) {

    }

    @Override
    public void VehicleTaskError(VehicleInfoIdentify vehicleInfoIdentify, ErrorDTO errorDTO) {

    }


}
