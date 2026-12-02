package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.common.topic.WebHookTopic;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.resource.ResourceType;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.orderpool.TaskOrder;
import com.dao.station.StationService;
import com.dao.station.StationTask;
import com.dao.sysaction.dto.EventMessageDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.tasklog.TaskLogService;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.Util;
import com.dao.vertx.STOMPoverWebsocket;
import com.dao.webhook.entity.EventType;
import com.dao.webhook.entity.WebHookMessage;
import com.dao.webhook.eventhanlder.RMSEventBus;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component("NotifyAction")
public class NotifyAction extends SystemAction{
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private RMSEventBus rmsEventBus;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private STOMPoverWebsocket stomPoverWebsocket;

    @Autowired
    private StationService stationService;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    public NotifyAction(){

        //定义通知事件

        code = Constant.SYSTEM_ACTION_PREFIX+NotifyAction.class.getSimpleName();
        name = "通知事件";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = true;
        blockingType = BlockingType.SOFT;

        SystemActionParam blockingType = new SystemActionParam();
        blockingType.setCode(ParamType.OBJECT_TYPE.toString());
        blockingType.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_BLOCKTYPE_DESC);
        blockingType.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_BLOCKTYPE_NAME);
        blockingType.setType(ValueDataType.SELECT);
        systemActionParamList.add(blockingType);

        SystemActionParam eventCodeParam = new SystemActionParam();
        eventCodeParam.setCode(ParamType.CODE.toString());
        eventCodeParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_EVENTCODE_DESC);
        eventCodeParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_EVENTCODE_NAME);
        eventCodeParam.setType(ValueDataType.STRING);
        systemActionParamList.add(eventCodeParam);

        SystemActionParam vehicleActionParam = new SystemActionParam();
        vehicleActionParam.setCode(ParamType.VEHICLE.toString());
        vehicleActionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_VEHICLE_DESC);
        vehicleActionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_VEHICLE_NAME);
        vehicleActionParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(vehicleActionParam);

        SystemActionParam taskActionParam = new SystemActionParam();
        taskActionParam.setCode(ParamType.TASK.toString());
        taskActionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_TASK_DESC);
        taskActionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_TASK_NAME);
        taskActionParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(taskActionParam);

        SystemActionParam taskStepActionParam = new SystemActionParam();
        taskStepActionParam.setCode(ParamType.STEP.toString());
        taskStepActionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_STEP_NAME);
        taskStepActionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_STEP_DESC);
        taskStepActionParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(taskStepActionParam);

        SystemActionParam podParam = new SystemActionParam();
        podParam.setCode(ParamType.LOAD.toString());
        podParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_LOAD_NAME);
        podParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_LOAD_DESC);
        podParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(podParam);

        SystemActionParam podDirectionParam = new SystemActionParam();
        podDirectionParam.setCode(ParamType.ANGLE.toString());
        podDirectionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_LOAD_DIRECTION_NAME);
        podDirectionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_LOAD_DIRECTION_DESC);
        podDirectionParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(podDirectionParam);

        SystemActionParam cellParam = new SystemActionParam();
        cellParam.setCode(ParamType.CELL.toString());
        cellParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_CELL_NAME);
        cellParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_CELL_DESC);
        cellParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(cellParam);

        SystemActionParam vehicleTypeActionParam = new SystemActionParam();
        vehicleTypeActionParam.setCode(ParamType.TYPE.toString());
        vehicleTypeActionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_VEHICLE_TYPE_DESC);
        vehicleTypeActionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_VEHICLE_TYPE_NAME);
        vehicleTypeActionParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(vehicleTypeActionParam);

        SystemActionParam orderIdActionParam = new SystemActionParam();
        orderIdActionParam.setCode(ParamType.ORDER_ID.toString());
        orderIdActionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_ORDER_ID_DESC);
        orderIdActionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_ORDER_ID_NAME);
        orderIdActionParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(orderIdActionParam);

        SystemActionParam orderCodeActionParam = new SystemActionParam();
        orderCodeActionParam.setCode(ParamType.ORDER_CODE.toString());
        orderCodeActionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_ORDER_CODE_DESC);
        orderCodeActionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_ORDER_CODE_NAME);
        orderCodeActionParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(orderCodeActionParam);

        SystemActionParam taskCodeActionParam = new SystemActionParam();
        taskCodeActionParam.setCode(ParamType.TASK_CODE.toString());
        taskCodeActionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_TASK_CODE_DESC);
        taskCodeActionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_TASK_CODE_NAME);
        taskCodeActionParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(taskCodeActionParam);
    }

    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        Map<String,String> otherInfos = vehicleAction.getOtherInfo();
        if(otherInfos == null){
            otherInfos = new HashMap<>();
        }
        otherInfos.put("locationId",orderNode.getNodePosition().getLocationId());
        otherInfos.put("index",String.valueOf(orderNode.getSequenceId()));
        vehicleAction.setOtherInfo(otherInfos);
        List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
        if(!CollectionUtils.isEmpty(actionParameters)){
            ActionParameter actionParameter = actionParameters.get(0);
            String blockValue = actionParameter.getValue();
            for (BlockingType blockType : Arrays.asList(BlockingType.values())){
                if (blockType.toString().equals(blockValue)){
                    vehicleAction.setBlockingType(blockType);
                    break;
                }
            }

        }
        return vehicleAction;
    }

    @Override
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public void handler(Integer siteId, VehicleAction vehicleAction) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        try {
            if (vehicleAction != null){
                //NotifyAction notifyAction = new NotifyAction();
                String actionId = vehicleAction.getActionId();
                //notifyAction.setCode(actionId);
                String locationId = vehicleAction.getOtherInfo().get("locationId");
                String elevatorCell = vehicleAction.getOtherInfo().get("elevatorCell");
                String elevatorTargetFloor = vehicleAction.getOtherInfo().get("floor");
                VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleAction.getVehicleUniqueId());
                String currentLocationId = vehicleInfo.getCurrentLocationId();
                rmsLogService.debug(siteId,"小车[{}]在点位[{}]收到发送事件动作:{}",vehicleInfo.getVehicleCode(),currentLocationId,Util.GSON.toJson(vehicleAction));
                boolean flag = false;
                if(locationId.equals(currentLocationId)){
                    flag = true;
                }else{
                    PathActionTask pathActionTask = siteMemory.getPathActionTaskByVehicle(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                    if(pathActionTask != null && pathActionTask.getOrderNodes() != null){
                        int index = Integer.parseInt(vehicleAction.getOtherInfo().get("index"));
                        if(index < pathActionTask.getOrderNodes().size()){
                            OrderNode orderNode = pathActionTask.getOrderNodes().get(index);
                            if(orderNode != null && ActionState.FINISHED.equals(orderNode.getActionState()) && orderNode.getNodePosition().getLocationId().equals(currentLocationId)){
                                flag = true;
                            }
                        }
                    }
                }

                if(!flag){
                    rmsLogService.debug(siteId,"小车[{}]点位[{}]不对，到点为[{}]!",vehicleInfo.getVehicleCode(),currentLocationId,locationId);
                    return;
                }else{
                    vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleAction.getVehicleUniqueId());
                    locationId = vehicleInfo.getCurrentLocationId();
                }
                List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
                if (CollectionUtils.isNotEmpty(actionParameters)){
                    EventMessageDTO eventMessageDTO = new EventMessageDTO();
                    if (!StringUtils.isEmpty(elevatorCell)){
                        eventMessageDTO.setElevatorInnerCellId(Integer.valueOf(elevatorCell));
                    }
                    if (!StringUtils.isEmpty(elevatorTargetFloor)){
                        eventMessageDTO.setElevatorTargetFloor(Integer.valueOf(elevatorTargetFloor));
                    }
                    String stationCode = null;
                    vehicleAction.setActionState(ActionState.RUNNING);
                    VehicleTask vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                    for (ActionParameter actionParameter : actionParameters){
                        if (ParamType.CODE.toString().equals(actionParameter.getCode())){
                            eventMessageDTO.setEventCode(actionParameter.getValue());
                        }
                        if (ParamType.VEHICLE.toString().equals(actionParameter.getCode()) && "true".equals(actionParameter.getValue())){
                            eventMessageDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                        }

                        if(vehicleTask != null){
                            if (ParamType.TASK.toString().equals(actionParameter.getCode()) && "true".equals(actionParameter.getValue())){
                                eventMessageDTO.setTaskId(vehicleTask.getTaskId());
                            }
                            if (ParamType.STEP.toString().equals(actionParameter.getCode()) && "true".equals(actionParameter.getValue())){
                                eventMessageDTO.setStepTaskId(vehicleTask.getCurrentStepId().toString());
                            }
                            if (ParamType.LOAD.toString().equals(actionParameter.getCode()) && "true".equals(actionParameter.getValue())){
                                eventMessageDTO.setLoadCodes(vehicleTask.getLoads());
                            }
                            if (ParamType.ANGLE.toString().equals(actionParameter.getCode()) && "true".equals(actionParameter.getValue())){
                                List<Load> loadByTask = siteMemory.getLoadByTask(vehicleTask.getTaskId());
                                if (!CollectionUtils.isEmpty(loadByTask)){
                                    Map<String, Integer> loadAngel = new HashMap<>();
                                    for (Load load : loadByTask){
                                        loadAngel.put(load.getLoadCode(), load.getAngle());
                                    }
                                    eventMessageDTO.setLoadAngle(loadAngel);
                                }
                            }
                            Map<String, Object> actualTarget = vehicleTask.getActualTarget();

                            for(String key : actualTarget.keySet()){
                                if(key.contains("sys_target_resource_type_code")){
                                    Object targetType = actualTarget.get(key);
                                    if (ResourceType.STATION.toString().equals(String.valueOf(targetType))){
                                        String stepIndex = key.split("-")[1];
                                        Object targetId = actualTarget.get("sys_target_resource_id" + "-" + stepIndex);
                                        String stationLocationId = String.valueOf(targetId).split("_")[0];
                                        if (locationId.equals(stationLocationId)){
                                            stationCode = String.valueOf(targetId);
                                        }
                                    }
                                }
                            }
                        }
                        if (ParamType.CELL.toString().equals(actionParameter.getCode()) && "true".equals(actionParameter.getValue())){
                            eventMessageDTO.setLocationId(locationId);
                        }
                        if (ParamType.TYPE.toString().equals(actionParameter.getCode()) && "true".equals(actionParameter.getValue())){
                            eventMessageDTO.setVehicleType(vehicleInfo.getVehicleType());
                            eventMessageDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                        }

                        //推送前端地图消息
                        eventMessageDTO.setStationCode(stationCode);
                        eventMessageDTO.setEventType(EventType.CELL_EVENT);
                        if(vehicleTask != null){
                            String customTaskCode = vehicleTask.getOrderId();
                            if(customTaskCode != null){
                                TaskOrder taskOrder = siteMemory.getExecuteTaskOrder(customTaskCode);
                                StationTask stationTask = siteMemory.getStationTaskMap().get(customTaskCode);
                                if(taskOrder == null && stationTask != null){
                                    taskOrder = siteMemory.getExecuteTaskOrder(stationTask.getOrderId());
                                }
                                if(taskOrder != null){
                                    if (ParamType.ORDER_ID.toString().equals(actionParameter.getCode())){
                                        eventMessageDTO.setOrderId(taskOrder.getId());
                                    }
                                    if (ParamType.ORDER_CODE.toString().equals(actionParameter.getCode())){
                                        eventMessageDTO.setCustomOrderCode(taskOrder.getOrderCode());
                                    }
                                    if (ParamType.TASK_CODE.toString().equals(actionParameter.getCode())){
                                        eventMessageDTO.setCustomTaskCode(customTaskCode);
                                    }
                                }
                            }
                        }
                    }
                    eventMessageDTO.setSiteId(siteId);
                    rmsLogService.debug(siteId, "发送了事件推送消息:[{}]", Util.GSON.toJson(eventMessageDTO));
                    //TODO 推送消息
                    rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_CUSTOM_EVENT_MESSAGE.toString(), new WebHookMessage(eventMessageDTO),
                            eventMessageDTO.getTaskId(), vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleType(),eventMessageDTO.getVehicleModel());
                    if (!StringUtils.isEmpty(stationCode)){
                        List<VehicleTask> taskFormStationCode = stationService.getTaskFormStationCode(siteId, stationCode);
                        eventMessageDTO.setStationTasks(taskFormStationCode.size());
                    }
                    rmsLogService.debug(siteId, "发送了前端消息:[{}]", Util.GSON.toJson(eventMessageDTO));
                    stomPoverWebsocket.sendToTopic("UI_"+WebHookTopic.PLATFORM_CUSTOM_EVENT_MESSAGE +"." + Util.getMonitorPrefix(siteId), Util.GSON.toJson(eventMessageDTO));
                }else {
                    rmsLogService.debug(siteId, "无参数配置，无法推送消息");
                }
                vehicleAction.setActionState(ActionState.FINISHED);
                rmsLogService.debug(siteId, "小车[{}]完成系统动作[{}]",vehicleAction.getVehicleUniqueId(),vehicleAction.getActionType());
                commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
                vehicleAction.setFinishTime(System.currentTimeMillis());
            }
        }catch (Exception e){
            rmsLogService.error(siteId,"推送小车[{}]事件时发生异常:{}",vehicleAction.getVehicleUniqueId(),Util.getExceptionInfo(e));
            vehicleAction.setActionState(ActionState.FINISHED);
            rmsLogService.debug(siteId, "小车[{}]完成系统动作[{}],但是发生异常",vehicleAction.getVehicleUniqueId(),vehicleAction.getActionType());
            commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
            vehicleAction.setFinishTime(System.currentTimeMillis());
        }
    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
