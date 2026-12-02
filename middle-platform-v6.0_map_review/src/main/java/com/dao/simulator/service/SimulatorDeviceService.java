package com.dao.simulator.service;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.memory.CommonSiteMemory;
import com.dao.simulator.handler.SimulatorDeviceHandler;
import com.dao.traffic.PathActionTask;
import com.dao.util.SpringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * @author Wallen
 * @date 2024/11/27 14:28
 */
@Slf4j
@Component
public class SimulatorDeviceService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    /**
     * 处理模拟设备动作
     *
     * @param siteId
     * @param taskId
     * @param vehicleAction
     */
    public void handleAction(Integer siteId, String taskId, VehicleAction vehicleAction) {
        try {
            SimulatorDeviceHandler simulatorDeviceHandler = SpringUtil.getBean(SimulatorDeviceHandler.class);
            if (simulatorDeviceHandler == null) {
                vehicleAction.setActionState(ActionState.FINISHED);
                vehicleAction.setFinishTime(System.currentTimeMillis());
                rmsLogService.warn(siteId, "未找到模拟设备实现，直接更新完成，taskId[{}], actionId[{}], nodeId[{}]",
                        taskId, vehicleAction.getActionId(), vehicleAction.getDeviceId());
            } else {
                //调用模拟器实现的方法
                simulatorDeviceHandler.checkAndUpdateDeviceAction(siteId, taskId, vehicleAction);
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, e, e.getMessage());
        }
    }

    public void actionCancel(Integer siteId, String taskId, VehicleAction vehicleAction) {
        try {
            SimulatorDeviceHandler simulatorDeviceHandler = SpringUtil.getBean(SimulatorDeviceHandler.class);
            if (simulatorDeviceHandler != null) {
                simulatorDeviceHandler.actionCancel(siteId, taskId, vehicleAction);
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, e, e.getMessage());
        }
    }

    public List<VehicleAction> buildDeviceActions(OrderNode orderNode, OrderEdge orderEdge, OrderNode lastNode,
                                                  OrderEdge lastEdge, Cell nextCell, Layout layout,
                                                  VehicleInfo vehicleInfo, PathActionTask pathActionTask,
                                                  CommonSiteMemory commonSiteMemory, Map<String, Object> params){
        try {
            SimulatorDeviceHandler simulatorDeviceHandler = SpringUtil.getBean(SimulatorDeviceHandler.class);
            if (simulatorDeviceHandler != null) {
                return simulatorDeviceHandler.buildDeviceActions(orderNode, orderEdge, lastNode, lastEdge, nextCell,
                        layout, vehicleInfo, pathActionTask, commonSiteMemory, params);
            }
        } catch (Exception e) {
            rmsLogService.error(commonSiteMemory.getSiteId(), e, e.getMessage());
        }
        return null;
    }
}
