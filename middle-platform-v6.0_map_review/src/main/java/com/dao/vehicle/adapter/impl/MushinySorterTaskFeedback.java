package com.dao.vehicle.adapter.impl;

import com.dao.vehicle.adapter.AdapterTaskFeedbackInter;
import com.dao.dto.base.ErrorDTO;
import com.dao.dto.msg.vda5050.VehicleVisualizationDTO;
import com.dao.dto.task.vda5050.OrderActionFinishMsg;
import com.dao.dto.task.vda5050.OrderStepStatusMsg;
import com.dao.entity.vehicle.VehicleInfoIdentify;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * @author Jie.Tan
 * @date 2022/4/19 4:36 PM
 */
public class MushinySorterTaskFeedback implements AdapterTaskFeedbackInter {


    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TrafficGeometricService trafficGeometricService;

    /**
     * 任务每个步骤完成后，都会调用这个方法。
     * @param orderActionFinishMsg 完成消息
     */
    @Override
    public void VehicleOrderFinishMsg(VehicleInfoIdentify vehicleInfoIdentify, OrderActionFinishMsg orderActionFinishMsg) {
        if (null != vehicleInfoIdentify) {
            String vehicleCode = vehicleInfoIdentify.getVehicleCode();
            Integer siteId = vehicleInfoIdentify.getSiteId();
            String vehicleTypeID = vehicleInfoIdentify.getVehicleTypeID();
            String vehicleModel = vehicleInfoIdentify.getVehicleModel();
            if (null != orderActionFinishMsg && null != vehicleCode &&  vehicleCode.equals(orderActionFinishMsg.getSerialNumber())) {
                String stepTaskId = orderActionFinishMsg.getOrderId();
                if (null != stepTaskId) {
                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                    PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleCode,vehicleModel);
                    if (null != pathActionTask && stepTaskId.equals(pathActionTask.getTaskStepId())) {
                        /*VehicleTaskStatus vehicleTaskStatus = new VehicleTaskStatus();
                        vehicleTaskStatus.setTaskStepId(orderActionFinishMsg.getOrderId());
                        vehicleTaskStatus.setVehicleCode(vehicleCode);
                        vehicleTaskStatus.setSiteId(siteId);
                        vehicleTaskStatus.setVehicleType(vehicleTypeID);
                        vehicleTaskStatus.setAllActionFinished(orderActionFinishMsg.isAllActionFinished());
                        if (VehicleActionPos.NODE.equals(orderActionFinishMsg.getActionPos())) {
                            vehicleTaskStatus.setNodeId(orderActionFinishMsg.getNodeId());
                            vehicleTaskStatus.setNodeSequenceId(orderActionFinishMsg.getSequenceId());
                            vehicleTaskStatus.setNodeActionId(orderActionFinishMsg.getActionId());
                            vehicleTaskStatus.setNodeActionSequenceId(orderActionFinishMsg.getActionSequenceId());
                            unLockFinishedOrderNodes(siteId, pathActionTask, vehicleTaskStatus);
                        }
                        // EDGE线上没有影响行走的慢动作，都是行走或者事件动作，可以不用关系锁格
                        if (VehicleActionPos.EDGE.equals(orderActionFinishMsg.getActionPos())) {
                            *//*vehicleTaskStatus.setEdgeId(orderActionFinishMsg.getEdgeId());
                            vehicleTaskStatus.setEdgeSequenceId(orderActionFinishMsg.getSequenceId());
                            vehicleTaskStatus.setEdgeActionId(orderActionFinishMsg.getActionId());
                            vehicleTaskStatus.setEdgeActionSequenceId(orderActionFinishMsg.getActionSequenceId());*//*
                        }
                        commonSiteMemory.addVehicleTaskStatus(vehicleTaskStatus);*/
                    }
                }
            }
        }
    }

    @Override
    public void VehicleOrderStatesMsg(VehicleInfoIdentify vehicleInfoIdentify, OrderStepStatusMsg orderStepStatusMsg) {

    }

    /**
     *  任务状态更新
     * @param vehicleInfoIdentify
     * @param orderId
     */
    @Override
    public void VehicleTaskStatus(VehicleInfoIdentify vehicleInfoIdentify, String orderId, VehicleVisualizationDTO visualizationDTO) {
        String vehicleCode = vehicleInfoIdentify.getVehicleCode();
        Integer siteId = vehicleInfoIdentify.getSiteId();
        if (null == orderId) {

        }

    }

    @Override
    public void VehicleTaskError(VehicleInfoIdentify vehicleInfoIdentify, ErrorDTO errorDTO) {

    }

    /**
     * 更新锁格，删除已经行走路径的锁格情况
     *
     * @param siteId
     * @param pathActionTask
     * @param vehicleTaskStatus
     */
    /*private void unLockFinishedOrderNodes(Integer siteId, PathActionTask pathActionTask, VehicleTaskStatus vehicleTaskStatus) {

        if (pathActionTask.getTaskId().equalsIgnoreCase(vehicleTaskStatus.getTaskId())
                && pathActionTask.getStep().equals(vehicleTaskStatus.getStep())) {
            List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
            if (CollectionUtils.isNotEmpty(orderNodes)) {
                Integer nodeSequenceId = vehicleTaskStatus.getNodeSequenceId();
                if (null != nodeSequenceId && nodeSequenceId.intValue() >= pathActionTask.getStartIndex()
                        && nodeSequenceId.intValue() <= pathActionTask.getEndActionIndex()
                        && pathActionTask.getEndActionIndex().intValue() < orderNodes.size()) {
                    OrderNode currentOrderNode = orderNodes.get(nodeSequenceId);
                    for (int index = pathActionTask.getStartIndex(); index < nodeSequenceId; index++) {
                        OrderNode orderNode = orderNodes.get(index);
                        if (null != orderNode.getNodePosition() && null != orderNode.getNodePosition()
                            && null != orderNode.getNodePosition().getNaviId()
                                && orderNode.getNodePosition().getNaviId().equals(currentOrderNode.getNodePosition().getNaviId())) {
                            continue;
                        }
                        trafficGeometricService.unlockOrderNode(siteId, orderNode.getLogicId(), vehicleTaskStatus.getVehicleCode(), orderNode);
                    }
                }
            }
        }
    }*/
}
