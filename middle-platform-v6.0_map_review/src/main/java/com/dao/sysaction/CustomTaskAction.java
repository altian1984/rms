package com.dao.sysaction;

import com.dao.memory.CommonSiteMemoryService;
import com.google.gson.reflect.TypeToken;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.task.QuickTaskRepository;
import com.dao.task.QuickTaskService;
import com.dao.task.TaskService;
import com.dao.task.entity.*;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.ReplaceUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.Type;
import java.util.*;

@Slf4j
@Component("CustomTaskAction")
public class CustomTaskAction extends SystemAction{

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TaskService taskService;
    
    @Autowired
    private QuickTaskRepository quickTaskRepository;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private QuickTaskService quickTaskService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    public CustomTaskAction (){
        //定义自定义任务事件

        code = Constant.SYSTEM_ACTION_PREFIX+CustomTaskAction.class.getSimpleName();
        name = "自定义任务事件";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_TASK_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = true;
        blockingType = BlockingType.SOFT;

        SystemActionParam codeParam = new SystemActionParam();
        codeParam.setCode(ParamType.CODE.toString());
        codeParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_TASK_PARAM_NAME);
        codeParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_TASK_PARAM_DESC);
        codeParam.setType(ValueDataType.SELECT);
        systemActionParamList.add(codeParam);

//        SystemActionParam nameParam = new SystemActionParam();
//        nameParam.setCode(ParamType.VEHICLE.toString());
//        nameParam.setName("名称");
//        nameParam.setDesc("快捷任务名称");
//        nameParam.setType(ValueDataType.INTEGER);
//        systemActionParamList.add(nameParam);
//
//        SystemActionParam descParam = new SystemActionParam();
//        descParam.setCode(ParamType.TYPE.toString());
//        descParam.setName("描述");
//        descParam.setDesc("快捷任务描述");
//        descParam.setType(ValueDataType.STRING);
//        systemActionParamList.add(descParam);
    }

    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        if (vehicleAction != null){
            vehicleAction.setVehicleUniqueId(orderNode.getVehicleUniqueId());
            List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
            if (CollectionUtils.isNotEmpty(actionParameters)){
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
                for(ActionParameter actionParameter : actionParameters){
                    if(!StringUtils.isEmpty(actionParameter.getCode())){
                        String value = actionParameter.getValue();
                        if(!StringUtils.isEmpty(value) && value.startsWith("@")){
                            if(vehicleTask != null){
                                List<String> results = ReplaceUtil.getActionCodes(null,vehicleTask.getRequestParams(),vehicleTask.getActualTarget(),value);
                                if(!CollectionUtils.isEmpty(results)){
                                    actionParameter.setValue(Util.GSON.toJson(results));
                                }else{
                                    actionParameter.setValue(null);
                                }
                            }
                        }
                    }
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
        if (vehicleAction != null){
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            vehicleAction.setActionState(ActionState.RUNNING);
            String actionId = vehicleAction.getActionId();
            List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
            if (CollectionUtils.isNotEmpty(actionParameters)){
                String quickTaskId = actionParameters.get(0).getValue();
                QuickTask quickTask = quickTaskService.getQuickTaskById(quickTaskId);
                if(quickTask != null){
                    Map<String,Object> config = quickTask.getConfig();
                    if(actionParameters.size() > 0){
                        Map<String,Object> params = quickTask.getVariable();
                        if(params == null){
                            params = new HashMap<>();
                        }
                        for(ActionParameter actionParameter : actionParameters){
                            if(!StringUtils.isEmpty(actionParameter.getCode())){
                                if(config != null){
                                    Object data = config.get(actionParameter.getCode());
                                    if(data != null){
                                        Type type = new TypeToken<Map<String,Object>>(){}.getType();
                                        Map<String,Object> dataConfig = Util.GSON.fromJson(String.valueOf(data),type);
                                        boolean required = (boolean) dataConfig.get("isRequired");
                                        if(required && StringUtils.isEmpty(actionParameter.getValue())){
                                            rmsLogService.debug(siteId,"快捷任务[{}]变量[{}]必填，当前传入值为空，无法创建当前快捷任务，任务动作结束",quickTask.getName(),actionParameter.getCode());
                                            if(vehicleAction.getVehicleUniqueId() != null){
                                                String taskId = siteMemory.getVehicleLockerKeyMap().get(vehicleAction.getVehicleUniqueId());
                                                VehicleTask vehicleTask = siteMemory.getTaskFromExecute(taskId);
                                                if(vehicleTask != null){
                                                    taskLogService.formatTaskLog(LogType.SYSTEM,taskId,vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType(),vehicleTask.getVehicleModel(),null,null,
                                                            siteId, TaskLogConstant.CREATE_TASK_REQUIRED,TaskLogConstant.CREATE_TASK_REQUIRED_NAME,null,vehicleTask.getTaskId(),TaskLogConstant.CREATE_TASK_REQUIRED_NAME,null,null, LogLevel.INFO,taskId,vehicleAction.getVehicleUniqueId(),quickTask.getTaskCode(),actionParameter.getCode());
                                                }
                                            }
                                            vehicleAction.setActionState(ActionState.FINISHED);
                                            commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
                                            vehicleAction.setFinishTime(System.currentTimeMillis());
                                            return;
                                        }
                                    }
                                }

                                String value = actionParameter.getValue();
                                if(value != null){
                                    String regex = "\\[(.*)]";
                                    if(value.matches(regex)){
                                        Type type = new TypeToken<List<String>>(){}.getType();
                                        List<String> result = Util.GSON.fromJson(value,type);
                                        params.put(actionParameter.getCode(),result);
                                    }else{
                                        params.put(actionParameter.getCode(),value);
                                    }
                                }

                            }
                        }
                        try {
                            CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                            customTaskDTO.setCode(quickTask.getTaskCode());
                            customTaskDTO.setSiteId(siteId);
                            customTaskDTO.setParams(params);
                            rmsLogService.debug(siteId,"快捷任务[{}]下发,调用自定义任务参数[{}]",quickTaskId, Util.GSON.toJson(customTaskDTO));
                            VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                            if(vehicleAction.getVehicleUniqueId() != null){
                                String taskId = siteMemory.getVehicleLockerKeyMap().get(vehicleAction.getVehicleUniqueId());
                                VehicleTask task = siteMemory.getTaskFromExecute(taskId);
                                if(task != null){
                                    if(vehicleTask != null){
                                        taskLogService.formatTaskLog(LogType.SYSTEM,taskId,task.getCurrentVehicleCode(),task.getVehicleType(),task.getVehicleModel(),null,null,
                                                siteId, TaskLogConstant.CREATE_TASK,TaskLogConstant.CREATE_TASK_NAME,null,task.getTaskId(),TaskLogConstant.CREATE_TASK_NAME,null,null, LogLevel.INFO,taskId,vehicleAction.getVehicleUniqueId(),quickTask.getName(),vehicleTask.getTaskId(),Util.GSON.toJson(params));
                                    }else{
                                        taskLogService.formatTaskLog(LogType.SYSTEM,taskId,task.getCurrentVehicleCode(),task.getVehicleType(),task.getVehicleModel(),null,null,
                                                siteId, TaskLogConstant.CREATE_TASK_FAILED,TaskLogConstant.CREATE_TASK_FAILED_NAME,null,task.getTaskId(),TaskLogConstant.CREATE_TASK_FAILED_NAME,null,null, LogLevel.INFO,taskId,vehicleAction.getVehicleUniqueId(),quickTask.getName(),Util.GSON.toJson(params));
                                    }
                                }
                            }

                        }catch (Exception e){
                            rmsLogService.error(siteId,"小车[{}]动作下发快捷任务[{}][{}]失败:{}!",vehicleAction.getVehicleUniqueId(),quickTask.getTaskCode(),Util.GSON.toJson(params));
                            if(vehicleAction.getVehicleUniqueId() != null){
                                String taskId = siteMemory.getVehicleLockerKeyMap().get(vehicleAction.getVehicleUniqueId());
                                VehicleTask task = siteMemory.getTaskFromExecute(taskId);
                                if(task != null){
                                    taskLogService.formatTaskLog(LogType.SYSTEM,taskId,task.getCurrentVehicleCode(),task.getVehicleType(),task.getVehicleModel(),null,null,
                                            siteId, TaskLogConstant.CREATE_TASK_FAILED,TaskLogConstant.CREATE_TASK_FAILED_NAME,null,task.getTaskId(),TaskLogConstant.CREATE_TASK_FAILED_NAME,null,null, LogLevel.INFO,taskId,vehicleAction.getVehicleUniqueId(),quickTask.getName(),Util.GSON.toJson(params));
                                }
                            }
                        }
                    }
                }
            }
            vehicleAction.setActionState(ActionState.FINISHED);
            commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
            vehicleAction.setFinishTime(System.currentTimeMillis());
        }

    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }

}
