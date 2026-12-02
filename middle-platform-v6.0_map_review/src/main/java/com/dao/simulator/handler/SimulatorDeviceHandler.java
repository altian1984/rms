package com.dao.simulator.handler;

import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.memory.CommonSiteMemory;
import com.dao.traffic.PathActionTask;

import java.util.List;
import java.util.Map;

/**
 * @author Wallen
 * @date 2024/11/27 14:36
 */
public interface SimulatorDeviceHandler {
    /**
     * 检查更新模拟设备动作
     *
     * @param siteId
     * @param taskId
     * @param vehicleAction
     */
    void checkAndUpdateDeviceAction(Integer siteId, String taskId,  VehicleAction vehicleAction);

    /**
     * 取消模拟设备动作
     *
     * @param siteId
     * @param taskId
     * @param vehicleAction
     */
    void actionCancel(Integer siteId, String taskId,  VehicleAction vehicleAction);

    /**
     * build设备动作
     *
     * @param orderNode
     * @param orderEdge
     * @param lastNode
     * @param lastEdge
     * @param nextCell
     * @param layout
     * @param vehicleInfo
     * @param pathActionTask
     * @param commonSiteMemory
     * @param params
     * @return
     */
    List<VehicleAction> buildDeviceActions(OrderNode orderNode, OrderEdge orderEdge, OrderNode lastNode,
                                           OrderEdge lastEdge, Cell nextCell, Layout layout, VehicleInfo vehicleInfo,
                                           PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory,
                                           Map<String, Object> params);
}
