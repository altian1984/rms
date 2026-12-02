package com.dao.device.adapter;


import com.dao.common.log.RMSLogService;
import com.dao.device.DeviceService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.device.DeviceEntity;
import com.dao.entity.device.connect.LocationType;
import com.dao.entity.device.connect.PLCAddressOperateType;
import com.dao.entity.device.connect.PLCConnectionInfo;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.simulator.service.SimulatorDeviceService;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.PathActionTask;
import com.dao.util.Constant;
import com.dao.util.ReplaceUtil;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

/**
 * 系统动作分发器，分发到对应的实现类上
 */
@Slf4j
@Component
public class DeviceAdapterDispatcher {


    @Autowired
    ApplicationContext context;

    @Autowired
    CommonSiteMemoryManager commonSiteMemoryManager;
    @Autowired
    private SimulatorDeviceService simulatorDeviceService;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }


    public AbstractDeviceAdapter getDeviceAdapterByCode(String deviceAdapterCode) {
        //去掉前缀，获得 动作的类名
        String beanClassName = deviceAdapterCode.replaceFirst(Constant.ADAPTER_HANDLER, "");
        try {
            Object obj = context.getBean(beanClassName);
            if (obj != null) {
                return (AbstractDeviceAdapter) context.getBean(beanClassName);
            }
        } catch (BeansException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 执行设备动作匹配执行设备动作的类
     *
     * @param vehicleAction
     * @throws ExecutionException
     * @throws InterruptedException
     */
    public void actionHandle(Integer siteId, VehicleAction vehicleAction, String taskId) throws ExecutionException, InterruptedException {
        if (null != vehicleAction && null != siteId) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Thread thread = new Thread() {
                @Override
                public void run() {
                    String deviceId = vehicleAction.getDeviceId();
                    //如果没有给设备Id 从actionParameter中获取deviceId
                    //如果actionParameter中无deviceId 则根据位置类型获取对应设备。
                    //地图监控配置的任务触发的设备动作
                    if (StringUtils.isEmpty(deviceId)) {
                        List<ActionParameter> actionParameterList = vehicleAction.getActionParameters();
                        if (!CollectionUtils.isEmpty(actionParameterList)) {
                            List<ActionParameter> deviceParams = actionParameterList.stream().filter(item -> "deviceId".equals(item.getCode())).collect(Collectors.toList());
                            if (!CollectionUtils.isEmpty(deviceParams)) {
                                deviceId = deviceParams.get(0).getValue();
                            }
                        }
                    }
                    rmsLogService.trace(commonSiteMemory.getSiteId(), "收到任务[{}]设备[{}]动作[{}]", taskId, deviceId, vehicleAction.getActionId());
                    if (!StringUtils.isEmpty(deviceId)) {
                        DeviceEntity device = GlobalMemory.deviceMap.get(deviceId);
                        if (device != null) {
                            vehicleAction.setDeviceId(deviceId);
                            String deviceAdapterCode = device.getDeviceAdapterCode();
                            AbstractDeviceAdapter deviceAdapter = getDeviceAdapterByCode(deviceAdapterCode);
                            if (deviceAdapter != null) {
                                try {
                                    deviceAdapter.actionHandle(commonSiteMemory, device, vehicleAction, taskId);
                                } catch (Exception e) {
                                    rmsLogService.error(siteId, "处理任务[{}]设备[{}]动作[{}]异常:{}", taskId, deviceId, vehicleAction.getActionId(), Util.getExceptionInfo(e));
                                }
                                return;
                            }
                        }
                    }
                    //有设备动作，但没有真实设备，认为是模拟设备
                    simulatorDeviceService.handleAction(siteId,taskId, vehicleAction);
                }
            };
            thread.start();

        }
    }

    public void actionCancel(Integer siteId, VehicleAction vehicleAction, String taskId){
        if (null != vehicleAction && null != siteId) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Thread thread = new Thread() {
                @Override
                public void run() {
                    String deviceId = vehicleAction.getDeviceId();
                    //如果没有给设备Id 从actionParameter中获取deviceId
                    //如果actionParameter中无deviceId 则根据位置类型获取对应设备。
                    //地图监控配置的任务触发的设备动作
                    if (StringUtils.isEmpty(deviceId)) {
                        List<ActionParameter> actionParameterList = vehicleAction.getActionParameters();
                        if (!CollectionUtils.isEmpty(actionParameterList)) {
                            List<ActionParameter> deviceParams = actionParameterList.stream().filter(item -> "deviceId".equals(item.getCode())).collect(Collectors.toList());
                            if (!CollectionUtils.isEmpty(deviceParams)) {
                                deviceId = deviceParams.get(0).getValue();
                            }
                        }
                    }
                    rmsLogService.trace(commonSiteMemory.getSiteId(), "收到任务[{}]设备[{}]动作[{}]", taskId, deviceId, vehicleAction.getActionId());
                    if (!StringUtils.isEmpty(deviceId)) {
                        DeviceEntity device = GlobalMemory.deviceMap.get(deviceId);
                        if (device != null) {
                            vehicleAction.setDeviceId(deviceId);
                            String deviceAdapterCode = device.getDeviceAdapterCode();
                            AbstractDeviceAdapter deviceAdapter = getDeviceAdapterByCode(deviceAdapterCode);
                            if (deviceAdapter != null) {
                                try {
                                    deviceAdapter.actionCancel(commonSiteMemory, device, vehicleAction, taskId);
                                } catch (Exception e) {
                                    rmsLogService.error(siteId, "处理任务[{}]设备[{}]动作[{}]异常:{}", taskId, deviceId, vehicleAction.getActionId(), Util.getExceptionInfo(e));
                                }
                                return;
                            }
                        }
                    }
                    //有设备动作，但没有真实设备，认为是模拟设备
                    simulatorDeviceService.actionCancel(siteId,taskId, vehicleAction);
                }
            };
            thread.start();

        }
    }

    public List<VehicleAction> buildDeviceActions(OrderNode orderNode, OrderEdge orderEdge, OrderNode lastNode, OrderEdge lastEdge, Cell nextCell, Layout layout, VehicleInfo vehicleInfo, PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory, Map<String, Object> params){
        return simulatorDeviceService.buildDeviceActions(orderNode,orderEdge,lastNode,lastEdge,nextCell,layout,vehicleInfo,pathActionTask,commonSiteMemory,params);
    }

    /**
     * build点动作
     *
     * @param orderNode
     * @param vehicleAction
     * @param commonSiteMemory
     * @param pathActionTask
     */
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask, Map<String, Object> params, DeviceService deviceService) {
        if (null != vehicleAction) {
            ExecuteParam executeParams = vehicleAction.getExecuteParams();
            boolean executeParam = Util.actionExecuteParam(executeParams, params, orderNode.getTaskId(), commonSiteMemory);
            if (!executeParam) {
                return null;
            }
            String deviceId = vehicleAction.getDeviceId();
            //如果没有给设备Id 从actionParameter中获取deviceId
            //如果actionParameter中无deviceId 则根据位置类型获取对应设备。
            if (StringUtils.isEmpty(deviceId)) {
                List<ActionParameter> actionParameterList = vehicleAction.getActionParameters();
                if (!CollectionUtils.isEmpty(actionParameterList)) {
                    List<ActionParameter> typeParams = actionParameterList.stream().filter(item -> "locationType".equals(item.getCode())).collect(Collectors.toList());
                    List<ActionParameter> deviceParams = actionParameterList.stream().filter(item -> "deviceId".equals(item.getCode())).collect(Collectors.toList());
                    if (!CollectionUtils.isEmpty(deviceParams)) {
                        deviceId = deviceParams.get(0).getValue();
                    }
                    if (StringUtils.isEmpty(deviceId)) {
                        if (!CollectionUtils.isEmpty(typeParams)) {
                            String locationType = typeParams.get(0).getValue();
                            String locationCode;
                            if (LocationType.VEHICLE.toString().equals(locationType)) {
                                locationCode = pathActionTask.getVehicleUniqueId();
                            } else {
                                locationCode = orderNode.getNodePosition().getLocationId();
                            }
                            deviceId = deviceService.getDeviceByLocationCode(locationType, locationCode);
                        }
                    } else {
                        if (deviceId.startsWith("@")) {
                            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
                            List<String> results = ReplaceUtil.getActionCodes(null, vehicleTask.getRequestParams(), params, deviceId);
                            if (!CollectionUtils.isEmpty(results)) {
                                deviceId = results.get(0);
                                String site = Util.createId(commonSiteMemory.getSiteId());
                                if (!deviceId.contains(site)) {
                                    deviceId = Util.createId(commonSiteMemory.getSiteId(), deviceId);
                                }
                                if (!CollectionUtils.isEmpty(deviceParams)) {
                                    for (ActionParameter actionParameter : deviceParams) {
                                        actionParameter.setValue(deviceId);
                                    }
                                }
                            } else {
                                deviceId = null;
                            }
                        }
                    }
                }
            }
            if (!StringUtils.isEmpty(deviceId)) {
                DeviceEntity device = GlobalMemory.deviceMap.get(deviceId);
                if (device != null) {
                    String deviceAdapterCode = device.getDeviceAdapterCode();
                    AbstractDeviceAdapter deviceAdapter = getDeviceAdapterByCode(deviceAdapterCode);
                    if (deviceAdapter != null) {
                        deviceAdapter.buildNodeAction(orderNode, vehicleAction, commonSiteMemory, pathActionTask, device);
                    }
                }
            }
            vehicleAction.setDeviceId(deviceId);
            if ("ApplyElevator".equals(vehicleAction.getActionId())) {
                return null;
            } else {
                return vehicleAction;
            }
        } else {
            return null;
        }
    }

    /**
     * build线动作
     *
     * @param orderEdge
     * @param vehicleAction
     * @param commonSiteMemory
     * @param pathActionTask
     */
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask, DeviceService deviceService) {
        if (null != vehicleAction) {
            String deviceId = vehicleAction.getDeviceId();
            //如果没有给设备Id 从actionParameter中获取deviceId
            //如果actionParameter中无deviceId 则根据位置类型获取对应设备。
            if (StringUtils.isEmpty(deviceId)) {
                List<ActionParameter> actionParameterList = vehicleAction.getActionParameters();
                if (!CollectionUtils.isEmpty(actionParameterList)) {
                    List<ActionParameter> typeParams = actionParameterList.stream().filter(item -> "locationType".equals(item.getCode())).collect(Collectors.toList());
                    List<ActionParameter> deviceParams = actionParameterList.stream().filter(item -> "deviceId".equals(item.getCode())).collect(Collectors.toList());
                    if (!CollectionUtils.isEmpty(deviceParams)) {
                        deviceId = deviceParams.get(0).getValue();
                    }
                    if (StringUtils.isEmpty(deviceId)) {
                        if (!CollectionUtils.isEmpty(typeParams)) {
                            String locationType = typeParams.get(0).getValue();
                            String locationCode;
                            if (LocationType.VEHICLE.toString().equals(locationType)) {
                                locationCode = pathActionTask.getVehicleUniqueId();
                                deviceId = deviceService.getDeviceByLocationCode(locationType, locationCode);
                            }
//							else {
//								locationCode = orderNode.getNodePosition().getLocationId();
//							}
                        }
                    }
                }
            }
            if (!StringUtils.isEmpty(deviceId)) {
                DeviceEntity device = GlobalMemory.deviceMap.get(deviceId);
                if (device != null) {
                    String deviceAdapterCode = device.getDeviceAdapterCode();
                    AbstractDeviceAdapter deviceAdapter = getDeviceAdapterByCode(deviceAdapterCode);
                    if (deviceAdapter != null) {
                        deviceAdapter.buildEdgeAction(orderEdge, vehicleAction, commonSiteMemory, pathActionTask);
                    }
                }
            }
            vehicleAction.setDeviceId(deviceId);
        }
        return vehicleAction;
    }


    public Short readWriteDispatcher(String plcId, Integer address, Integer value, String identifier, PLCAddressOperateType type) throws Exception {
        Collection<AbstractDeviceAdapter> adapters = SpringUtil.getBeansOfType(AbstractDeviceAdapter.class);
        Short result = null;
        if (!CollectionUtils.isEmpty(adapters)) {
            PLCConnectionInfo info = GlobalMemory.getPLCConnectionInfoById(plcId);
            if (info != null && !StringUtils.isEmpty(info.getDeviceAdapterType())) {
                AbstractDeviceAdapter deviceAdapter = getDeviceAdapterByCode(info.getDeviceAdapterType());
                if (deviceAdapter != null) {
                    result = deviceAdapter.readWriteDispatcher(plcId, address, 1, value, identifier, type);
                }
            }
        }
        return result;
    }

}
