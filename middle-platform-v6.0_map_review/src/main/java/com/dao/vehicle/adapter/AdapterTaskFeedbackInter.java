package com.dao.vehicle.adapter;

import com.dao.dto.base.ErrorDTO;
import com.dao.dto.msg.vda5050.VehicleVisualizationDTO;
import com.dao.dto.task.vda5050.OrderActionFinishMsg;
import com.dao.dto.task.vda5050.OrderStepStatusMsg;
import com.dao.entity.vehicle.VehicleInfoIdentify;
import org.springframework.stereotype.Service;

/**
 * @author Jie.Tan
 * @date 2022/4/18 7:40 PM
 */
@Service
public interface AdapterTaskFeedbackInter {


    /**
     * 任务每个步骤完成后，都会调用这个方法。
     * @param orderActionFinishMsg 完成消息
     */
    public void VehicleOrderFinishMsg(VehicleInfoIdentify vehicleInfoIdentify, OrderActionFinishMsg orderActionFinishMsg);


    void VehicleOrderStatesMsg(VehicleInfoIdentify vehicleInfoIdentify, OrderStepStatusMsg orderStepStatusMsg);

    /**
     *  任务状态更新
     * @param vehicleInfoIdentify
     * @param orderId
     */
    public void VehicleTaskStatus(VehicleInfoIdentify vehicleInfoIdentify, String orderId, VehicleVisualizationDTO visualizationDTO);


    void VehicleTaskError(VehicleInfoIdentify vehicleInfoIdentify, ErrorDTO errorDTO);

}
