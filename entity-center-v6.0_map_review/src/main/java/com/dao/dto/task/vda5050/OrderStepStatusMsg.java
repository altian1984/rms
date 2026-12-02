package com.dao.dto.task.vda5050;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Jie.Tan
 * @date 2022/4/28 10:34 AM
 */
@Data
@NoArgsConstructor
public class OrderStepStatusMsg {

    String serialNumber; // Serial number of the Vehicle
    List<OrderNodeState> nodeStates; // 从上个经过的点开始，到内存任务最后一个点
    List<OrderEdgeState> edgeStates; // 从上个经过的点开始，到内存任务最后一个点
}
