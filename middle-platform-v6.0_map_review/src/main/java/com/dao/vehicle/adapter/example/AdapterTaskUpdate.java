package com.dao.vehicle.adapter.example;

import com.dao.vehicle.adapter.AdapterTaskFeedbackInter;
import com.dao.dto.msg.vda5050.VehicleVisualizationDTO;
import com.dao.dto.task.vda5050.OrderActionFinishMsg;
import com.dao.entity.vehicle.VehicleActionPos;
import com.dao.entity.vehicle.VehicleInfoIdentify;
import com.dao.memory.CommonSiteMemoryManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author Jie.Tan
 * @date 2022/4/12 5:08 PM
 */
@Service
public abstract class AdapterTaskUpdate implements AdapterTaskFeedbackInter {

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 任务每个步骤完成后，都会调用这个方法。
     * @param orderActionFinishMsg 完成消息
     */
    public void VehicleOrderFinishMsg(VehicleInfoIdentify vehicleInfoIdentify, OrderActionFinishMsg orderActionFinishMsg) {
        // 任务号
        String orderId = orderActionFinishMsg.getOrderId();
        // 小车Id
        String vehicleCode = orderActionFinishMsg.getSerialNumber();
        // 动作细节内容
        VehicleActionPos actionPos = orderActionFinishMsg.getActionPos();
        if (actionPos.equals(VehicleActionPos.NODE)) { // 点位上动作完成
            String nodeId = orderActionFinishMsg.getNodeId();
            String actionId = orderActionFinishMsg.getActionId();
        }
        if (actionPos.equals(VehicleActionPos.EDGE)) { // 线上动作完成
            String edgeId = orderActionFinishMsg.getEdgeId();
            String actionId = orderActionFinishMsg.getActionId();
        }

        int siteId = vehicleInfoIdentify.getSiteId(); // site

        // 处理动作完成消息
        /*VehicleTaskStatus vehicleTaskStatus = new VehicleTaskStatus();
        vehicleTaskStatus.setVehicleCode(vehicleCode);
        vehicleTaskStatus.setTaskStepId(orderId);
        vehicleTaskStatus.setNodeSequenceId(orderActionFinishMsg.getSequenceId());
        vehicleTaskStatus.setNodeActionSequenceId(orderActionFinishMsg.getActionSequenceId());
        vehicleTaskStatus.setAction(orderActionFinishMsg.getActionId());
        vehicleTaskStatus.setSiteId(orderActionFinishMsg.getSiteId());
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(orderActionFinishMsg.getSiteId());
        commonSiteMemory.addVehicleTaskStatus(vehicleTaskStatus);*/
    }

    /**
     *  任务状态更新
     * @param vehicleInfoIdentify
     * @param orderId
     */
    public void VehicleTaskStatus(VehicleInfoIdentify vehicleInfoIdentify, String orderId, VehicleVisualizationDTO visualizationDTO) {
        // orderId - 没有任务会传null
        // TODO：无任务时, 要上报小车具体位姿

    }


}
