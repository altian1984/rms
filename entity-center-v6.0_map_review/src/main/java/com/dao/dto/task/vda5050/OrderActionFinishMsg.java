package com.dao.dto.task.vda5050;

import com.dao.entity.vehicle.VehicleActionPos;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 小车任务完成消息
 * @author Jie.Tan
 * @date 2022/4/12 3:32 PM
 */
@Data
@NoArgsConstructor
public class OrderActionFinishMsg {

    Integer siteId;
    String orderId; // orderId
    Integer orderUpdateId; //
    String serialNumber; // Serial number of the Vehicle
    VehicleActionPos actionPos; // node or edge
    String nodeId;
    String edgeId;
    Integer sequenceId;
    String actionId;
    Integer actionSequenceId;
    boolean isAllActionFinished;

    public OrderActionFinishMsg(Integer siteId, String orderId, String serialNumber, VehicleActionPos actionPos, String posId, Integer sequenceId, Integer actionSequenceId) {
        this.siteId = siteId;
        this.orderId = orderId;
        this.serialNumber = serialNumber;
        this.actionPos = actionPos;
        this.sequenceId = sequenceId;
        this.actionSequenceId = actionSequenceId;
        if (VehicleActionPos.NODE.equals(actionPos)) {
            this.nodeId = posId;
        }
        if (VehicleActionPos.EDGE.equals(actionPos)) {
            this.edgeId = posId;
        }
    }

}
