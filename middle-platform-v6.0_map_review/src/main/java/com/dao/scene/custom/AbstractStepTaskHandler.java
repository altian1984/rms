package com.dao.scene.custom;

import com.dao.alert.AlertCenterService;
import com.dao.charger.entity.ChargeRecord;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.service.ChargeRecordService;
import com.dao.charger.service.ChargerService;
import com.dao.charger.vo.ChargerVO;
import com.dao.common.SortType;
import com.dao.common.Status;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.device.DeviceEntity;
import com.dao.dto.base.ResultDTO;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.lock.LockCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.mapc.AStarShortestPath;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.matrixMap.entity.logic.DoorPath;
import com.dao.matrixMap.entity.logic.Elevator;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.memory.GlobalMemory;
import com.dao.resource.entity.AppointResource;
import com.dao.resource.service.StorageLockService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.scene.custom.entity.*;
import com.dao.station.StationService;
import com.dao.task.*;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.dto.PathTaskDTO;
import com.dao.task.entity.*;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.PathActionTaskRepository;
import com.dao.traffic.TrafficLockService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleStatusService;
import com.google.gson.reflect.TypeToken;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;

import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Component
public class AbstractStepTaskHandler implements StepTaskHandler{

    protected RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    protected TaskBuildService taskBuildService;

    @Autowired
    protected TaskFailedReasonService taskFailedReasonService;

    @Autowired
    protected CustomTaskDispatcher customTaskDispatcher;

    @Autowired
    protected FormTemplateService formTemplateService;

    @Autowired
    protected TaskLimiterService taskLimiterService;

    @Autowired
    protected ChargerService chargerService;

    @LazyInjectOnce
    protected MatrixMapService matrixMapService;

    @Autowired
    protected TaskPathService pathService;

    @Autowired
    protected AdapterVehicleService adapterVehicleService;

    @Autowired
    protected ChargeRecordService chargeRecordService;

    @LazyInjectOnce
    protected TaskService taskService;

    @LazyInjectOnce
    protected TrafficLockService trafficLockService;

    @LazyInjectOnce
    protected CustomTaskService customTaskService;

    @LazyInjectOnce
    protected StationService stationService;

    @Autowired
    protected TargetLocationLockService targetLocationLockService;

    @Autowired
    protected StorageLockService storageLockService;

    @Autowired
    protected PathActionTaskRepository pathActionTaskRepository;

    @Autowired
    protected CommonSiteMemoryService commonSiteMemoryService;

    @LazyInjectOnce
    protected AlertCenterService alertCenterService;

    @Override
    public Boolean prepare(VehicleTaskPrepare vehicleTaskPrepare, VehicleTask vehicleTask, VehicleInfo vehicleInfo, Map<String, Object> actualTarget,
                           CustomAction customAction, Map<String, CustomAction> customPreActions, List<TaskLimiter> taskLimiters,
                           CommonSiteMemory commonSiteMemory,String paramKey, String actionCode, MemoryNeedLockDTO memoryNeedLockDTO,
                           List<CustomLoadParam> vehicleContainers, SysCell currentCell, String mapScopeCode, String nextActionCode, int index) {
        if(customAction.getTargetAction() == null){
            return false;
        }
        Integer siteId =  commonSiteMemory.getSiteId();
        List<CustomCheckParam> preActions = customAction.getCheckParams();
        Map<String,Object> replaceParams = customAction.getReplaceParams();
        List<VehicleAction> lastActions = customAction.getTargetAction().getLastActions();
        Map<String,AppointResource> appointResource = customAction.getTargetAction().getTarget();
        Map<String,Boolean> resourceLock = customTaskService.getResourceLock(commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId()),customAction,vehicleTask.getCurrentStepId(),index);

        String actionName = customAction.getActionName();
        if(preActions != null){
            Map<String,CustomAction> needPreActions = new HashMap<>();
            for(CustomCheckParam customCheckParam : preActions){
                if(customCheckParam.getActionCode() != null
                        && customPreActions != null
                        && customPreActions.containsKey(customCheckParam.getActionCode())
                        && !needPreActions.containsKey(customCheckParam.getActionCode())){
                    CustomAction customPreAction = customPreActions.get(customCheckParam.getActionCode());
                    boolean check = needRunPreAction(commonSiteMemory,vehicleTask.getTaskId(),customCheckParam,replaceParams,vehicleTask.getRequestParams(),actualTarget);
                    if(check){
                        //需要执行前置条件，寻找可用资源
                        try {
                            Map<String,Boolean> preResourceLock = customTaskService.getResourceLock(commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId()),customPreAction,vehicleTask.getCurrentStepId(),index);
                            boolean flag = findResource(taskLimiters,siteId,null,commonSiteMemory,vehicleTask,vehicleTaskPrepare,vehicleInfo,customPreAction.getTargetAction().getLastActions(), customPreAction.getTargetAction().getTarget(), customPreAction.getActionName(),customPreAction.getCode()+"-"+paramKey,actionCode,replaceParams,actualTarget,preResourceLock,commonSiteMemory.getLoadSpecification(customPreAction.getLoadModelCode()),memoryNeedLockDTO,vehicleContainers,currentCell,mapScopeCode);
                            if(!flag){
                                customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                                return false;
                            }
                            needPreActions.put(customCheckParam.getActionCode(),customPreAction);
                        }catch (Exception e){
                            rmsLogService.error(siteId,"任务[{}]获取动作[{}]资源时异常:{}",vehicleTask.getTaskId(),customPreAction.getActionName(), Util.getExceptionInfo(e));
                            customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                            vehicleTaskPrepare.setFailedReasons("error","任务[{}]获取动作[{}]资源时异常:{}",vehicleTask.getTaskId(),customPreAction.getName(), Util.getExceptionInfo(e));
                            return false;
                        }

                    }
                }
            }
            if(ActionExecuteType.OPTIMAL.equals(customAction.getActionExecuteType()) && !CollectionUtils.isEmpty(needPreActions)){
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
                List<CustomAction> actions = sortPreActions(currentCell.getLocationId(),commonSiteMemory,new ArrayList<>(needPreActions.values()),actualTarget,vehicleInfo,vehicleTask,layout,paramKey);
                String preTargetCell = String.valueOf(actualTarget.get(actions.get(actions.size()-1).getCode()+"-"+paramKey+"_location"));
                actualTarget.put(ParamType.TARGET+"-"+ParamType.CELL,preTargetCell);
            }
        }

        try {
            return findResource(taskLimiters,siteId,paramKey,commonSiteMemory,vehicleTask,vehicleTaskPrepare,vehicleInfo,lastActions, appointResource, actionName,actionCode,nextActionCode,replaceParams,actualTarget,resourceLock,commonSiteMemory.getLoadSpecification(customAction.getLoadModelCode()),memoryNeedLockDTO,vehicleContainers,currentCell,mapScopeCode);
        }catch (Exception e){
            rmsLogService.error(siteId,"任务[{}]获取动作[{}]资源时异常:{}",vehicleTask.getTaskId(),actionCode, Util.getExceptionInfo(e));
            customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
            vehicleTaskPrepare.setFailedReasons("error","任务[{}]获取动作[{}]资源时异常:{}",vehicleTask.getTaskId(),actionName, Util.getExceptionInfo(e));
            return false;
        }
    }

    @Override
    public PathActionTask execute(VehicleInfo vehicleInfo, VehicleType vehicleType, Integer currentTaskStep, String paramKey, String actionCode, Map<String, CustomAction> customActions, Map<String, CustomWaitAction> customWaits, Map<String, Object> appointTargetMap, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, CustomTask customTask) {
        String actionName = null;
        long trafficPriority = 0;
        CustomAction customAction = null;
        CustomWaitAction customWaitAction = null;
        Map<String,Object> replaceParams = null;
        List<CustomCheckParam> customCheckParams = null;
        if(customActions != null && customActions.containsKey(actionCode)){
            customAction = customActions.get(actionCode);
            trafficPriority = customAction.getTrafficPriority();
            replaceParams = customAction.getReplaceParams();
            customCheckParams = customAction.getCheckParams();
            actionName = customAction.getActionName();
        }else if(customWaits != null && customWaits.containsKey(actionCode)){
            customWaitAction = customWaits.get(actionCode);
            trafficPriority = customWaitAction.getTrafficPriority();
            replaceParams = customWaitAction.getReplaceParams();
            customCheckParams = customWaitAction.getCheckParams();
            actionName = customWaitAction.getActionName();
        }
        if(customWaitAction != null){
            String stepTargetLocation = Constant.stepTargetLocation+"-"+paramKey;
            if(appointTargetMap.get(stepTargetLocation) == null){
                try {
                    rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]的依赖储位{}",vehicleTask.getTaskId(),vehicleTask.getRelyStorages());
                    MemoryNeedLockDTO memoryNeedLockDTO = MemoryNeedLockDTO.getMemoryNeedLockByTask(vehicleTask);
                    Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
                    String currentLocationId = String.valueOf(appointTargetMap.get(ParamType.VEHICLE+"-"+ParamType.CELL));
                    SysCell currentCell = layout.getSysCellMap().get(currentLocationId);

                    List<CustomLoadParam> containerLoads = ReplaceUtil.getListValue(appointTargetMap.get(Constant.vehicleContainers));


                    List<TaskLimiter> taskLimiters = commonSiteMemory.getNotBeforePrepareTaskLimit();

                    Map<String,VehicleTaskPrepare> vehicleTaskPrepareMap = vehicleTask.getVehicleTaskPrepares();
                    if(vehicleTaskPrepareMap == null){
                        vehicleTaskPrepareMap = new HashMap<>();
                    }
                    VehicleTaskPrepare vehicleTaskPrepare = vehicleTaskPrepareMap.get(vehicleInfo.getId());
                    if(vehicleTaskPrepare == null){
                        vehicleTaskPrepare = new VehicleTaskPrepare();
                        vehicleTaskPrepare.setVehicleUniqueId(vehicleInfo.getId());
                        vehicleTaskPrepare.setVehicleCode(vehicleInfo.getVehicleCode());
                        vehicleTaskPrepare.setVehicleType(vehicleInfo.getVehicleType());
                        vehicleTaskPrepare.setVehicleModel(vehicleInfo.getVehicleModel());
                    }
                    vehicleTaskPrepareMap.put(vehicleInfo.getId(),vehicleTaskPrepare);
                    vehicleTask.setVehicleTaskPrepares(vehicleTaskPrepareMap);
                    boolean flag = findResource(taskLimiters,vehicleTask.getSiteId(),paramKey,commonSiteMemory,vehicleTask,vehicleTaskPrepare,vehicleInfo,null, customWaitAction.getWaitTaskCell(), actionName,actionCode,null,replaceParams,appointTargetMap,null,null,memoryNeedLockDTO,containerLoads,currentCell,null);
                    if(!flag){
                        customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                        PathActionTask pathActionTask = createStepTask(vehicleTask,vehicleInfo.getVehicleModel(),vehicleType.getCode(), vehicleInfo.getCurrentMapId(), currentTaskStep, customWaitAction.getStep(),customWaitAction.getTrafficPriority());
                        pathActionTask.setCustomCode(actionCode);
                        pathActionTask.setCustomName(actionName);
                        pathActionTask.setMapScopeCode(Constant.DEFAULT);
                        return pathActionTask;
                    }
                    if(!CollectionUtils.isEmpty(memoryNeedLockDTO.getRelyStorages())){
                        vehicleTask.addAllRelyStorage(memoryNeedLockDTO.getRelyStorages());
                    }
                }catch (Exception e){
                    rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]获取动作[{}]资源时异常:{}",vehicleTask.getTaskId(),actionCode,Util.getExceptionInfo(e));
                    customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                    return null;
                }
            }
        }

        //计算当前子节点路径
        //实际计算路径
        PathActionTask actualPathAction = createStepTask(vehicleTask,vehicleInfo.getVehicleModel(),vehicleInfo.getVehicleType(),vehicleInfo.getCurrentMapId(),currentTaskStep,paramKey,trafficPriority);
        actualPathAction.setCustomCode(actionCode);
        actualPathAction.setCustomName(actionName);
        actualPathAction.setParamKey(paramKey);
        actualPathAction.setTrafficPriority(trafficPriority);
        try {
            actualPathAction = buildCustomPathAction(currentTaskStep, paramKey,trafficPriority,actualPathAction,vehicleInfo,vehicleType,appointTargetMap,customAction,replaceParams,customCheckParams,vehicleTask,customTask,commonSiteMemory,actionCode,actionName);
        }catch (Exception e){
            if(e.getMessage() != null && e.getMessage().contains("没有找到路径，openList为空")){
                Integer size = 0;
                if(appointTargetMap.get("taskNoPath"+actionCode) != null){
                    size = Integer.parseInt(String.valueOf(appointTargetMap.get("taskNoPath"+actionCode)));
                }
                size += 1;
                if(size >= 10){
                    appointTargetMap.remove("taskNoPath"+actionCode);
                    taskFailedReasonService.saveTaskLog(null,null,commonSiteMemory.getSiteId(),vehicleTask.getTaskId(),vehicleInfo.getVehicleCode(),vehicleInfo.getCurrentLocationId(),"openList",currentTaskStep,"计算路径为空",null,vehicleInfo);
                }
            }else{
                rmsLogService.error(commonSiteMemory.getSiteId(),"任务[{}]计算路径异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
            }
        }
        //如果actualPathAction为空，则从老路径中获取
        if(actualPathAction == null || CollectionUtils.isEmpty(actualPathAction.getOrderNodes())){
            if(!CollectionUtils.isEmpty(vehicleTask.getVehicleStepTasks()) && currentTaskStep < vehicleTask.getVehicleStepTasks().size()){
                PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                if(pathActionTask != null){
                    pathActionTask.setNeedSendLock(false);
                    pathActionTask.setTaskStatus(TaskStatus.Executing);
                    vehicleTask.setIsExecuted(true);
                    vehicleTask.setUpdateTime(LocalDateTime.now());
                    commonSiteMemory.removeFormVehicleNextCellNoChange(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                }else if(actualPathAction != null){
                    Map<Integer,Map<String,PathTaskDTO>> pathActionTasks = vehicleTask.getVehicleStepTasks();
                    if(pathActionTasks == null){
                        pathActionTasks = new HashMap<>();
                    }
                    Map<String,PathTaskDTO> currentTaskLists = pathActionTasks.get(currentTaskStep);
                    if(currentTaskLists == null){
                        currentTaskLists = new HashMap<>();
                    }
                    currentTaskLists.put(actualPathAction.getCustomCode(),new PathTaskDTO(actualPathAction));
                    pathActionTasks.put(currentTaskStep,currentTaskLists);
                    vehicleTask.setVehicleStepTasks(pathActionTasks);
                }
            }else if(actualPathAction != null){
                Map<Integer,Map<String, PathTaskDTO>> pathActionTasks = vehicleTask.getVehicleStepTasks();
                if(pathActionTasks == null){
                    pathActionTasks = new HashMap<>();
                }
                Map<String,PathTaskDTO> currentTaskLists = pathActionTasks.get(currentTaskStep);
                if(currentTaskLists == null){
                    currentTaskLists = new HashMap<>();
                }
                currentTaskLists.put(actualPathAction.getCustomCode(),new PathTaskDTO(actualPathAction));
                pathActionTasks.put(currentTaskStep,currentTaskLists);
                vehicleTask.setVehicleStepTasks(pathActionTasks);
            }
        }else{
            PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());

            if(pathActionTask != null && pathActionTask.getOrderNodes() != null){
                //拼接老路径
                Integer index = pathActionTask.getStartIndex();
                if(index == null){
                    index = 0;
                }
                List<OrderNode> orderNodes = new ArrayList<>();
                List<OrderEdge> orderEdges = new ArrayList<>();

                for(int i = 0;i < pathActionTask.getOrderNodes().size();i++){
                    OrderNode orderNode = pathActionTask.getOrderNodes().get(i);
                    OrderEdge orderEdge = null;
                    if(i > 0 && i - 1 < pathActionTask.getOrderEdges().size()){
                        orderEdge = pathActionTask.getOrderEdges().get(i-1);
                    }
                    if(i < index){
                        orderNodes.add(orderNode);
                        if(orderEdge != null){
                            orderEdges.add(orderEdge);
                        }
                    }else{
                        if(ActionState.FINISHED.equals(orderNode.getActionState())){
                            orderNodes.add(orderNode);
                            if(orderEdge != null){
                                orderEdges.add(orderEdge);
                            }
                        }else{
                            if(orderEdge == null || !ActionState.FINISHED.equals(orderEdge.getActionState())){
                                break;
                            }else{
                                orderNodes.add(orderNode);
                                orderEdges.add(orderEdge);
                            }
                        }
                    }
                }

                if(!CollectionUtils.isEmpty(orderNodes)){
                    List<OrderNode> preNodes = actualPathAction.getOrderNodes();
                    OrderNode lastNode = orderNodes.get(orderNodes.size()-1);
                    OrderNode nextNode = preNodes.get(0);
                    if(orderEdges.size() != orderNodes.size()){
                        if(!lastNode.getNodeId().equals(nextNode.getNodeId())){
                            OrderEdge finisEdge = new OrderEdge();
                            finisEdge.setSequenceId(orderEdges.size());
                            finisEdge.setEdgeId(lastNode.getNodeId());
                            finisEdge.setStartNodeId(lastNode.getNodeId());
                            finisEdge.setEndNodeId(nextNode.getNodeId());
                            finisEdge.setVehicleUniqueId(lastNode.getVehicleUniqueId());
                            finisEdge.setReleased(true);
                            finisEdge.setActionState(ActionState.FINISHED);
                            finisEdge.setStartTime(System.currentTimeMillis());
                            finisEdge.setFinishTime(System.currentTimeMillis());
                            orderEdges.add(finisEdge);
                        }
                    }

                    int reExecuteCount = 1;
                    if(lastNode.getNodeId().equals(nextNode.getNodeId())){
                        //在原地重算时
                        if(lastNode.getCellEventAction() != null && lastNode.getCellEventAction().get("ReExecute") != null){
                            ActionParameter actionParameter = lastNode.getCellEventAction().get("ReExecute").getActionParameters().get(0);
                            reExecuteCount = Integer.parseInt(actionParameter.getValue())+1;
                        }
                        orderNodes.remove(orderNodes.size()-1);
                    }
                    ActionParameter actionParameter = new ActionParameter();
                    actionParameter.setValue(String.valueOf(reExecuteCount));
                    actionParameter.setKey("reExecuteCount");
                    nextNode.addEventAction("ReExecute",Arrays.asList(actionParameter));
                    if(orderNodes.size() >= 1){
                        PathActionTask savePath = Util.GSON.fromJson(Util.GSON.toJson(pathActionTask),PathActionTask.class);
                        savePath.setOrderNodes(orderNodes);
                        savePath.setOrderEdges(orderEdges);
                        savePath.setUpdateTime(LocalDateTime.now());
                        savePath.setEndTime(System.currentTimeMillis());
                        pathActionTaskRepository.save(savePath);
                        taskService.taskStatistic(vehicleTask,savePath);
                    }
                }
            }
        }
        return actualPathAction;
    }

    @Override
    public PathActionTask getStepTaskTargetLocation(VehicleInfo vehicleInfo, VehicleType vehicleType, Integer currentTaskStep, String paramKey, String actionCode, Map<String, CustomAction> customActions, Map<String, CustomWaitAction> customWaits, Map<String, Object> appointTargetMap, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, CustomTask customTask) {
        String actionName = null;
        long trafficPriority = 0;
        CustomAction customAction = null;
        CustomWaitAction customWaitAction = null;
        Map<String,Object> replaceParams = null;
        List<CustomCheckParam> customCheckParams = null;
        if(customActions != null && customActions.containsKey(actionCode)){
            customAction = customActions.get(actionCode);
            trafficPriority = customAction.getTrafficPriority();
            replaceParams = customAction.getReplaceParams();
            customCheckParams = customAction.getCheckParams();
            actionName = customAction.getActionName();
        }else if(customWaits != null && customWaits.containsKey(actionCode)){
            customWaitAction = customWaits.get(actionCode);
            trafficPriority = customWaitAction.getTrafficPriority();
            replaceParams = customWaitAction.getReplaceParams();
            customCheckParams = customWaitAction.getCheckParams();
            actionName = customWaitAction.getActionName();
        }
        if(customWaitAction != null){
            String stepTargetLocation = Constant.stepTargetLocation+"-"+paramKey;
            if(appointTargetMap.get(stepTargetLocation) == null){
                try {
                    rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]的依赖储位{}",vehicleTask.getTaskId(),vehicleTask.getRelyStorages());
                    MemoryNeedLockDTO memoryNeedLockDTO = MemoryNeedLockDTO.getMemoryNeedLockByTask(vehicleTask);
                    Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
                    String currentLocationId = String.valueOf(appointTargetMap.get(ParamType.VEHICLE+"-"+ParamType.CELL));
                    SysCell currentCell = layout.getSysCellMap().get(currentLocationId);

                    List<CustomLoadParam> containerLoads = ReplaceUtil.getListValue(appointTargetMap.get(Constant.vehicleContainers));


                    List<TaskLimiter> taskLimiters = commonSiteMemory.getNotBeforePrepareTaskLimit();

                    Map<String,VehicleTaskPrepare> vehicleTaskPrepareMap = vehicleTask.getVehicleTaskPrepares();
                    if(vehicleTaskPrepareMap == null){
                        vehicleTaskPrepareMap = new HashMap<>();
                    }
                    VehicleTaskPrepare vehicleTaskPrepare = vehicleTaskPrepareMap.get(vehicleInfo.getId());
                    if(vehicleTaskPrepare == null){
                        vehicleTaskPrepare = new VehicleTaskPrepare();
                        vehicleTaskPrepare.setVehicleUniqueId(vehicleInfo.getId());
                        vehicleTaskPrepare.setVehicleCode(vehicleInfo.getVehicleCode());
                        vehicleTaskPrepare.setVehicleType(vehicleInfo.getVehicleType());
                        vehicleTaskPrepare.setVehicleModel(vehicleInfo.getVehicleModel());
                    }
                    vehicleTaskPrepareMap.put(vehicleInfo.getId(),vehicleTaskPrepare);
                    vehicleTask.setVehicleTaskPrepares(vehicleTaskPrepareMap);
                    boolean flag = findResource(taskLimiters,vehicleTask.getSiteId(),paramKey,commonSiteMemory,vehicleTask,vehicleTaskPrepare,vehicleInfo,null, customWaitAction.getWaitTaskCell(), actionName,actionCode,null,replaceParams,appointTargetMap,null,null,memoryNeedLockDTO,containerLoads,currentCell,null);
                    if(!flag){
                        return null;
                    }
                    if(!CollectionUtils.isEmpty(memoryNeedLockDTO.getRelyStorages())){
                        vehicleTask.addAllRelyStorage(memoryNeedLockDTO.getRelyStorages());
                    }
                }catch (Exception e){
                    rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]获取动作[{}]资源时异常:{}",vehicleTask.getTaskId(),actionCode,Util.getExceptionInfo(e));
                    customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                    return null;
                }
            }
        }

        //计算当前子节点路径
        //实际计算路径
        PathActionTask actualPathAction = createStepTask(vehicleTask,vehicleInfo.getVehicleModel(),vehicleInfo.getVehicleType(),vehicleInfo.getCurrentMapId(),currentTaskStep,paramKey,trafficPriority);
        actualPathAction.setCustomCode(actionCode);
        actualPathAction.setCustomName(actionName);
        actualPathAction.setParamKey(paramKey);
        actualPathAction.setTrafficPriority(trafficPriority);
        try {
            actualPathAction = getStepPathTarget(currentTaskStep, paramKey,actualPathAction,vehicleInfo,vehicleType,appointTargetMap,customAction,replaceParams,customCheckParams,vehicleTask,customTask,commonSiteMemory,actionCode);
        }catch (Exception e){
            rmsLogService.error(commonSiteMemory.getSiteId(),"任务[{}]尝试获取子任务目标点异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
        }
        return actualPathAction;
    }

    @Override
    public PathActionTask buildStepTaskPath(PathActionTask pathActionTask, AStarPathDTO aStarPathDTO, String vehicleId, CommonSiteMemory commonSiteMemory) {
        Integer siteId = commonSiteMemory.getSiteId();

        if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds()) || pathActionTask == null) {
            rmsLogService.debug(siteId, "校车[{}]动态路径计算失败。", vehicleId);
            return null;
        }
        VehicleTask vehicleTask = commonSiteMemory.getExecuteTaskMap().get(pathActionTask.getTaskId());
        if(vehicleTask == null){
            return null;
        }
        Map<String,Object> params = vehicleTask.getActualTarget();
        String taskId = pathActionTask.getTaskId();
        String mapScopeCode = pathActionTask.getMapScopeCode();

        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleId);

        String currentLocationId = aStarPathDTO.getPathLocationIds().get(0);

        String targetLocationId = aStarPathDTO.getPathLocationIds().get(aStarPathDTO.getPathLocationIds().size()-1);

        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        SysCell currentCell = layout.getSysCellMap().get(currentLocationId);
        SysCell targetCell = layout.getSysCellMap().get(targetLocationId);

        Elevator elevator = null;
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        MatrixMap sourceMatrixMap;
        MatrixMap targetMatrixMap;
        //如果当前点是电梯点那么取目标地图
        if(ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode())){
            sourceMatrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,targetCell);
        }else{
            sourceMatrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,currentCell);
        }

        if(ParamType.ELEVATOR.toString().equals(targetCell.getAreaCode())){
            targetMatrixMap = sourceMatrixMap;
        }else{
            targetMatrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,targetCell);
        }

        String startScopeCode = matrixMapService.getScopeCode(siteId,mapScopeCode,vehicleInfo,sourceMatrixMap.getId());
        String targetScopeCode = matrixMapService.getScopeCode(siteId,mapScopeCode,vehicleInfo,targetMatrixMap.getId());
        pathActionTask.setMapScopeCode(startScopeCode);
        pathActionTask.setTargetScopeCode(targetScopeCode);

        Integer speed = null;

        String actionCode = pathActionTask.getCustomCode();

        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);
        CustomAction customAction = null;
        if(customTask.getCustomActions() != null){
            customAction = customTask.getCustomActions().get(actionCode);
        }
        if(customAction == null && customTask.getCustomPreActions() != null){
            customAction = customTask.getCustomPreActions().get(actionCode);
        }

        TargetAction targetAction = null;
        if(customAction != null){
            targetAction = customAction.getTargetAction();
        }

        try {
            pathActionTask = pathService.buildPathWithActions(pathActionTask,null,null,params,sourceMatrixMap,targetMatrixMap, aStarPathDTO, null , null, pathActionTask.getTargetAngle(), speed,pathActionTask.getCurrentAngle(),null,vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(),startScopeCode,targetScopeCode,targetAction,elevator);
            if(customAction != null){
                if(pathActionTask != null && !CollectionUtils.isEmpty(pathActionTask.getOrderNodes())){
                    //build路径函数
                    List<VehicleAction> vehicleActions = customAction.getPathProgramming();
                    if(!CollectionUtils.isEmpty(vehicleActions)){
                        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                        List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
                        for(int i = 0;i < orderNodes.size();i++){
                            OrderNode orderNode = orderNodes.get(i);
                            OrderEdge orderEdge = null;
                            if(!CollectionUtils.isEmpty(orderEdges) && i < orderEdges.size()){
                                orderEdge = orderEdges.get(i);
                            }
                            OrderNode lastOrderNode = null;
                            OrderEdge lastOrderEdge = null;
                            if(i > 0){
                                lastOrderNode = orderNodes.get(i - 1);
                                lastOrderEdge = orderEdges.get(i - 1);
                            }
                            pathService.buildOrderNode(lastOrderNode,orderNode,orderNode.getSequenceId().equals(orderNodes.size()-1),vehicleModel,vehicleActions,commonSiteMemory,params,pathActionTask);
                            if(orderEdge != null){
                                pathService.buildOrderEdge(lastOrderNode,lastOrderEdge,orderNode,orderEdge,vehicleModel,vehicleActions,vehicleActions,commonSiteMemory,pathActionTask,params);
                            }
                        }
                    }
                }
            }
            return pathActionTask;
        }catch (Exception e){
            rmsLogService.error(siteId,"build动态任务[{}]路径异常{}!",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
            taskService.buildPathFailed(pathActionTask.getCustomCode(),vehicleTask,vehicleInfo,targetLocationId,startScopeCode,targetScopeCode,true);
        }
        return null;
    }

    @Override
    public TaskStatus end(VehicleTask vehicleTask, Integer currentStepId, CommonSiteMemory commonSiteMemory) {
        if(!currentStepId.equals(vehicleTask.getCurrentStepId())){
            CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
            if(vehicleTask.getCurrentStepId() + 1 >= customTask.getActionCodes().size()){
                return TaskStatus.Finished;
            }
            return null;
        }


        Integer siteId = vehicleTask.getSiteId();
        String vehicleCode = vehicleTask.getCurrentVehicleCode();

        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(vehicleTask.getSiteId(),vehicleTask.getVehicleModel(),vehicleCode));
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleTask.getVehicleModel());


        //任务结束，主动记录小车请求路径
//        VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
//        vehicleNoChangeDTO.setTaskId(null);
//        vehicleNoChangeDTO.setSiteId(vehicleInfo.getSiteId());
//        vehicleNoChangeDTO.setVehicleCode(vehicleCode);
//        vehicleNoChangeDTO.setVehicleUniqueId(vehicleInfo.getId());
//        vehicleNoChangeDTO.setCurrentLocationId(vehicleInfo.getCurrentLocationId());
//        vehicleNoChangeDTO.setNeedReloadPath(true);
//        commonSiteMemory.saveToVehicleNextCellNoChange(vehicleNoChangeDTO);

        Map<Integer,Map<String,PathTaskDTO>> agvStepTasks = vehicleTask.getVehicleStepTasks();
        Map<String,PathTaskDTO> pathActionTaskMap = agvStepTasks.get(currentStepId);
        PathTaskDTO pathActionTask = pathActionTaskMap.get(vehicleTask.getCurrentActionCode());


        pathActionTask.setTaskStatus(TaskStatus.Finished);
        pathActionTask.setEndTime(System.currentTimeMillis());
        pathActionTask.setUpdateTime(LocalDateTime.now());
        pathActionTaskMap.put(vehicleTask.getCurrentActionCode(),pathActionTask);
        agvStepTasks.put(currentStepId, pathActionTaskMap);
        vehicleTask.setVehicleStepTasks(agvStepTasks);
        vehicleTask.setUpdateTime(LocalDateTime.now());

        //saveTaskPathHistory(pathActionTask,pathActionTask.getCustomCode(),pathActionTask.getCustomName(),vehicleTask.getTaskId(),siteId, currentStepId, true);

        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());

        int currentCodeIndex = vehicleTask.getCurrentStepId();
        String currentActionCode = vehicleTask.getCurrentActionCode();
        //String actionCode = customTask.getActionCodes().get(currentCodeIndex);

        CustomAction customAction = customTask.getCustomActions().get(currentActionCode);
        if(customAction == null && customTask.getCustomPreActions() != null){
            customAction = customTask.getCustomPreActions().get(currentActionCode);
        }
        /*List<String> notUnLockStore = new ArrayList<>();
        List<String> notUnLockTarget = new ArrayList<>();
        List<String> notUnLockLoad = new ArrayList<>();*/
        List<String> actionCodes = customTask.getActionCodes();
        List<String> targetCells = new ArrayList<>();
        List<String> storages = new ArrayList<>();
        List<String> loads = new ArrayList<>();
        for(int i = currentStepId+1;i < actionCodes.size();i++){
            String actionCode = actionCodes.get(i);
            if(vehicleTask.getTargetLocationIds().get(actionCode) != null){
                targetCells.addAll(vehicleTask.getTargetLocationIds().get(actionCode));
            }
            if(vehicleTask.getStoreCellIds().get(actionCode) != null){
                storages.addAll(vehicleTask.getStoreCellIds().get(actionCode));
            }
            if(vehicleTask.getRelyStorages().get(actionCode) != null){
                storages.addAll(vehicleTask.getRelyStorages().get(actionCode));
            }
            if(vehicleTask.getLoadIds().get(actionCode) != null){
                loads.addAll(vehicleTask.getLoadIds().get(actionCode));
            }
        }
        String key = currentActionCode;
        String actionCode = customTask.getActionCodes().get(currentCodeIndex);
        String paramKey = ReplaceUtil.getStepActionParamKey(customTask,actionCode);
        if(customTask.getCustomPreActions() != null && customTask.getCustomPreActions().containsKey(currentActionCode)){
            key = key +"-"+ paramKey;
        }

        if(customAction != null){

            Map<String,LockTime> resourceTime = customAction.getReleaseResourceTime();
            //todo 清除时需要看下后面节点是否有人在使用
            boolean unlockStore = false;
            if(resourceTime != null && resourceTime.get(Constant.STORE) != null){
                LockTime storeUnLock = resourceTime.get(Constant.STORE);
                if(LockTime.AfterStepTaskEnd.equals(storeUnLock)){
                    unlockStore = true;
                }
            }
            if(unlockStore){
                //当前节点结束解除当前资源锁中的存储点锁
                //查看后面节点是否有用到当前储位
                if(!CollectionUtils.isEmpty(vehicleTask.getStoreCellIds())){
                    List<String> storeLocks = vehicleTask.getStoreCellIds().get(key);
                    if(!CollectionUtils.isEmpty(storeLocks)){
                        for(String storeLock : storeLocks){
                            if(!storages.contains(storeLock)){
                                storageLockService.unlockStoreCellsByTaskId(siteId,vehicleTask.getTaskId(),storeLock);
                            }
                        }
                    }
                }
            }
            boolean unlockTarget = false;
            if(resourceTime != null && resourceTime.get(Constant.TARGET) != null){
                LockTime targetUnLock = resourceTime.get(Constant.TARGET);
                if(LockTime.AfterStepTaskEnd.equals(targetUnLock)){
                    unlockTarget = true;
                }
            }
            if(unlockTarget){
                //当前节点结束解除当前资源锁中的目标点锁
                targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(),vehicleInfo);
                if(!CollectionUtils.isEmpty(vehicleTask.getTargetLocationIds())){
                    List<String> targetCellLocks = vehicleTask.getTargetLocationIds().get(key);
                    if(!CollectionUtils.isEmpty(targetCellLocks)){
                        for(String targetLocationId : targetCellLocks){
                            if(!targetCells.contains(targetLocationId)){
                                targetLocationLockService.unlockTargetLocationLockedByTask(siteId,vehicleTask.getTaskId(),targetLocationId);
                            }
                        }
                    }
                }
            }
            boolean unlockLoad = false;
            if(resourceTime != null && resourceTime.get(ParamType.LOAD.toString()) != null){
                LockTime targetUnLock = resourceTime.get(ParamType.LOAD.toString());
                if(LockTime.AfterStepTaskEnd.equals(targetUnLock)){
                    unlockLoad = true;
                }
            }
            if(unlockLoad){
                if(!CollectionUtils.isEmpty(vehicleTask.getLoadIds())){
                    List<String> loadLocks = vehicleTask.getLoadIds().get(key);
                    if(!CollectionUtils.isEmpty(loadLocks)){
                        for(String loadId : loadLocks){
                            if(!loads.contains(loadId)){
                                commonSiteMemory.unLockLoadByTaskId(loadId,vehicleTask.getTaskId());
                            }
                        }
                    }
                }
            }
        }

        if(!CollectionUtils.isEmpty(vehicleTask.getRelyStorages()) && vehicleTask.getRelyStorages().get(key) != null){
            List<String> relyStorages = vehicleTask.getRelyStorages().get(key);
            if(!CollectionUtils.isEmpty(relyStorages)){
                for(String storeLock : relyStorages){
                    if(!storages.contains(storeLock)){
                        storageLockService.unlockStoreCellsByTaskId(siteId,vehicleTask.getTaskId(),storeLock);
                    }
                }
            }
        }


        //判断是否有等待事件
        //int currentCodeIndex = vehicleTask.getCurrentStepId();
        CustomWaitAction customWaitAction = null;
        if(customTask.getCustomWaits() != null){
            customWaitAction = customTask.getCustomWaits().get(currentActionCode);
        }
        if(vehicleWorkStatusDTO != null
                && !TaskStatus.Wait.equals(vehicleTask.getTaskStatus()) && customWaitAction != null){
            //当前节点是等待节点完成
            return TaskStatus.Wait;

        }

        String stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
        String type = String.valueOf(vehicleTask.getActualTarget().get(stepResourceType));
        if(ParamType.CHARGER.toString().equals(type)){
            //充电处理
            boolean isFinishCharger = false;
            ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,vehicleTask.getTaskId());
            String id = vehicleTask.getChargingStrategyId();
            ChargingStrategy chargingStrategyById = commonSiteMemory.getChargingStrategyById(id);
            rmsLogService.debug(siteId,"收到充电任务[{}]完成!当前充电记录[{}]",vehicleTask.getTaskId(),Util.GSON.toJson(chargeRecord));
            if (chargeRecord == null) {
                chargeRecord = new ChargeRecord();
                chargeRecord.setTaskSendBattery(vehicleInfo.getBattery());
                chargeRecord.setTaskSendVoltage(vehicleInfo.getBatteryVoltage());
                chargeRecord.setIsFullCharge(vehicleTask.getIsFullCharge());
                chargeRecord.setVehicleType(vehicleTask.getVehicleType());
                chargeRecord.setVehicleModel(vehicleTask.getVehicleModel());
                chargeRecord.setTaskId(vehicleTask.getTaskId());
                chargeRecord.setVehicleCode(vehicleTask.getCurrentVehicleCode());
                chargeRecord.setSiteId(vehicleTask.getSiteId());
                chargeRecord.setCreatedByUser(UserThreadLocalManager.getUserName());
                chargeRecord.setCreateTime(LocalDateTime.now());
                if (chargingStrategyById != null){
                    chargeRecord.setChargingStrategyType(chargingStrategyById.getChargingStrategyType());
                    //chargeRecord.setChargingStrategyTypeName(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CHARGE_STRATEGY_TYPE + chargingStrategy.getChargingStrategyType()));
                    chargeRecord.setChargingStrategyId(chargingStrategyById.getId());
                    chargeRecord.setChargingStrategyName(chargingStrategyById.getName());
                    chargeRecord.setIsManualCharge(vehicleWorkStatusDTO.getIsManualCharge());
                }
                chargeRecordService.saveChargeRecord(chargeRecord);
            }else{
                if(chargeRecord.getStopChargingTime() != null){
                    isFinishCharger = true;
                }
            }
            //拉到外面来，防止会有开始充电时间设不了值的情况
            if(chargeRecord.getStartChargingTime() == null){
                chargeRecord.setStartChargingBattery(vehicleInfo.getBattery());
                chargeRecord.setStartChargingVoltage(vehicleInfo.getBatteryVoltage());
                chargeRecord.setStartChargingBatteryTemperature(vehicleInfo.getBatteryTemperature());
                chargeRecord.setStartChargingTime(LocalDateTime.now());
                chargeRecordService.saveChargeRecord(chargeRecord);
            }

            if(!isFinishCharger){
                //vehicleWorkStatusDTO.setStartChargingTime(LocalDateTime.now());
                commonSiteMemory.fastSaveTaskToExecute(vehicleTask);
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleTask.getVehicleModel());
                Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
                vehicleStatusService.goIntoVehicleStatusCharging(vehicleTask.getSiteId(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                taskService.saveTask(vehicleTask);
                return TaskStatus.Charging;
            }

            //充电任务特殊处理，无需清除锁格任务内存
            //trafficLockService.deleteTask(vehicleTask.getSiteId(),vehicleInfo.getLoadCode(),vehicleTask.getTaskId());

        }

        //节点end和最终end
        boolean taskIsFinish = false;
        if(customTask.getCustomActions().containsKey(currentActionCode) || customWaitAction != null){
            //当前节点处理完毕，进入下一节点
            if(currentCodeIndex+1<customTask.getActionCodes().size()){
                boolean pipe = false;
                Integer nextStep = currentCodeIndex+1;
                String nextActionCode = customTask.getActionCodes().get(nextStep);
                String nextParamKey = ReplaceUtil.getStepActionParamKey(customTask,nextActionCode);
                String nextStepLocation = Constant.stepTargetLocation+"-"+nextParamKey;
                Object nextStepTargetLocation = vehicleTask.getActualTarget().get(nextStepLocation);
                //判断下下一个节点是否是待命节点
                CustomWaitAction nextWait = null;
                if(customTask.getCustomWaits() != null){
                    nextWait = customTask.getCustomWaits().get(nextActionCode);
                }
                if(nextStepTargetLocation == null && nextWait == null){
                    //转入pipeline
                    pipe = true;
                }else{
                    //只要是需要锁定资源的都要转入pipe
                    //除了顺序优化的
                    CustomAction nextCustomAction = customTask.getCustomActions().get(nextActionCode);
                    if(nextStepTargetLocation != null && nextCustomAction != null){
                        if(nextCustomAction.getExecuteSequenceCode() == null || customAction == null || nextCustomAction.getExecuteSequenceCode().equals(customAction.getExecuteSequenceCode())){
                            LockTime resourceTime = nextCustomAction.getResourceTime(customTask.getCustomExecuteSequenceMap());
                            Map<String,LockTime> lockTimes = nextCustomAction.getLockTimes();

                            LockTime lockStoreTime = null;
                            LockTime lockTargetTime = null;
                            LockTime lockLoadTime = null;

                            if (lockTimes != null && lockTimes.get(Constant.STORE) != null) {
                                lockStoreTime = lockTimes.get(Constant.STORE);
                            }
                            if (lockTimes != null && lockTimes.get(Constant.TARGET) != null) {
                                lockTargetTime = lockTimes.get(Constant.TARGET);
                            }
                            if (lockTimes != null && lockTimes.get(ParamType.LOAD.toString()) != null) {
                                lockLoadTime = lockTimes.get(ParamType.LOAD.toString());
                            }

                            //下一个节点要求任务开始前确认资源，但在子任务开始前锁定
                            if(LockTime.BeginTaskStart.equals(resourceTime) && (LockTime.Lock.equals(lockStoreTime)
                                    || LockTime.Lock.equals(lockTargetTime)
                                    || LockTime.Lock.equals(lockLoadTime))){
                                pipe = true;
                            }
                        }
                    }
                }
                if(pipe){
                    vehicleTask.setCurrentStepId(nextStep);
                    vehicleTask.setCurrentActionCode(nextActionCode);
                    commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
                    commonSiteMemory.fastSaveTaskToPipeline(vehicleTask);
                    taskService.formatTaskLog(vehicleTask.getTaskId(),vehicleCode,vehicleInfo.getVehicleType(),vehicleInfo.getVehicleModel(),siteId,TaskProcess.PREPARE.toString(),TaskProcess.PREPARE.getName(),TaskProcess.PREPARE.getDesc(),null);
                }else{
                    vehicleTask.setCurrentStepId(nextStep);
                    vehicleTask.setCurrentActionCode(nextActionCode);
                    vehicleTask.resetPart();
                }
                taskService.saveTask(vehicleTask);
            }else{
                taskIsFinish = true;
            }
        }else{
            //当前不在处理该任务节点
            String stepResourceLocation = Constant.stepTargetLocation+"-"+paramKey;
            Object stepResource = vehicleTask.getActualTarget().get(stepResourceLocation);
            if(stepResource == null){
                //转入pipeline
                vehicleTask.setCurrentActionCode(customTask.getActionCodes().get(currentCodeIndex));
                commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
                commonSiteMemory.fastSaveTaskToPipeline(vehicleTask);
                taskService.formatTaskLog(vehicleTask.getTaskId(),vehicleCode,vehicleInfo.getVehicleType(),vehicleInfo.getVehicleModel(),siteId,TaskProcess.PREPARE.toString(),TaskProcess.PREPARE.getName(),TaskProcess.PREPARE.getDesc(),null);
            }else{
                vehicleTask.setCurrentActionCode(customTask.getActionCodes().get(currentCodeIndex));
                vehicleTask.resetPart();
            }
            taskService.saveTask(vehicleTask);
        }

        //自定义任务完成
        if(taskIsFinish){
            return TaskStatus.Finished;
        }
        return TaskStatus.Executing;
    }

    /**
     * 计算自定义任务节点路径 排队->旋转->目标->缓冲
     * @return
     */
    protected PathActionTask getStepPathTarget(Integer step,String paramKey,PathActionTask pathActionTask,VehicleInfo vehicleInfo,VehicleType vehicleType,Map<String,Object> appointTargets, CustomAction customAction,Map<String,Object> replaceParams,List<CustomCheckParam> customCheckParams,VehicleTask vehicleTask,CustomTask customTask,CommonSiteMemory commonSiteMemory,String actionCode){

        String mapScopeCode = null;
        if(customAction != null && customAction.getPathCode() != null){
            mapScopeCode = customAction.getPathCode().get(vehicleInfo.getCurrentMapId());
        }

        pathActionTask.setMapScopeCode(mapScopeCode);

        //到达当前节点
        if(appointTargets != null){
            Integer siteId = commonSiteMemory.getSiteId();
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            String stepTargetLocation = Constant.stepTargetLocation+"-"+paramKey;
            String stepTargetAngle = Constant.stepTargetAngle+"-"+paramKey;
            String targetAngle = null;
            if(appointTargets.get(stepTargetAngle) != null){
                targetAngle = String.valueOf(appointTargets.get(stepTargetAngle));
            }
            String targetLocationId = String.valueOf(appointTargets.get(stepTargetLocation));
            String currentLocationId = String.valueOf(appointTargets.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL));
            String vehicleAngle = String.valueOf(appointTargets.get(ParamType.VEHICLE + Constant.HYPHEN + ParamType.ANGLE));
            SysCell currentCell = layout.getSysCellMap().get(currentLocationId);
            pathActionTask.setCurrentCell(currentCell.getCellMap().get(vehicleInfo.getCurrentMapId()));
            pathActionTask.setCurrentAngle(Integer.parseInt(vehicleAngle));
            pathActionTask.setTargetLocationId(targetLocationId);
            if(targetAngle != null){
                pathActionTask.setTargetAngle(Integer.parseInt(targetAngle));
            }

            //查看是否需要处理前置任务
            boolean pathJoint = customAction != null && (customAction.getSplitExecute() == null || !customAction.getSplitExecute());
            boolean optimal = customAction != null && customAction.getActionExecuteType() != null && ActionExecuteType.OPTIMAL.equals(customAction.getActionExecuteType());
            List<CustomAction> preActions = new ArrayList<>();
            if(!CollectionUtils.isEmpty(customCheckParams)){
                for(CustomCheckParam customCheckParam : customCheckParams){
                    if(customCheckParam.getActionCode() != null
                            && customTask.getCustomPreActions() != null
                            && customTask.getCustomPreActions().containsKey(customCheckParam.getActionCode())){
                        String preActionCode = customCheckParam.getActionCode();
                        CustomAction customPreAction = customTask.getCustomPreActions().get(preActionCode);
                        if(customPreAction == null){
                            continue;
                        }
                        boolean check = needRunPreAction(commonSiteMemory,vehicleTask.getTaskId(),customCheckParam,replaceParams,vehicleTask.getRequestParams(),appointTargets);
                        if(check){
                            preActions.add(customPreAction);
                        }
                    }
                }
                if(!CollectionUtils.isEmpty(preActions)){
                    if(pathJoint){
                        //暂不支持动态切换路径
                        return null;
                    }
                    SysCell cell = layout.getSysCellMap().get(currentLocationId);
                    for(CustomAction customPreAction : preActions){
                        //需要执行前置条件
                        String preActionCode = customPreAction.getCode();
                        vehicleTask.setCurrentActionCode(preActionCode);

                        MemoryNeedLockDTO memoryNeedLockDTO = MemoryNeedLockDTO.getMemoryNeedLockByTask(vehicleTask);


                        List<CustomLoadParam> vehicleContainers = ReplaceUtil.getListValue(appointTargets.get(Constant.vehicleContainers));
                        List<CustomLoadParam> containerLoads = Util.GSON.fromJson(Util.GSON.toJson(vehicleContainers),new TypeToken<List<CustomLoadParam>>(){}.getType());
                        Map<String,AppointResource> preAppointResource = customPreAction.getTargetAction().getTarget();
                        List<TaskLimiter> taskLimiters = commonSiteMemory.getNotBeforePrepareTaskLimit();

                        Map<String,VehicleTaskPrepare> vehicleTaskPrepareMap = vehicleTask.getVehicleTaskPrepares();
                        if(vehicleTaskPrepareMap == null){
                            vehicleTaskPrepareMap = new NullSafeConcurrentMap<>();
                        }
                        VehicleTaskPrepare vehicleTaskPrepare = vehicleTaskPrepareMap.get(vehicleInfo.getId());
                        if(vehicleTaskPrepare == null){
                            vehicleTaskPrepare = new VehicleTaskPrepare();
                            vehicleTaskPrepare.setVehicleUniqueId(vehicleInfo.getId());
                            vehicleTaskPrepare.setVehicleCode(vehicleInfo.getVehicleCode());
                            vehicleTaskPrepare.setVehicleType(vehicleInfo.getVehicleType());
                            vehicleTaskPrepare.setVehicleModel(vehicleInfo.getVehicleModel());
                        }
                        vehicleTaskPrepareMap.put(vehicleInfo.getId(),vehicleTaskPrepare);
                        vehicleTask.setVehicleTaskPrepares(vehicleTaskPrepareMap);

                        String scopeCode = null;
                        if(customPreAction.getPathCode() != null){
                            scopeCode = customPreAction.getPathCode().get(vehicleInfo.getCurrentMapId());
                        }

                        String resultScope = matrixMapService.getScopeCode(commonSiteMemory.getSiteId(),scopeCode,vehicleInfo,vehicleInfo.getCurrentMapId());

                        boolean flag = findResource(taskLimiters,vehicleTask.getSiteId(),null,commonSiteMemory,vehicleTask,vehicleTaskPrepare,vehicleInfo,customPreAction.getTargetAction().getLastActions(),preAppointResource,customPreAction.getName() ,customPreAction.getCode()+"-"+paramKey,actionCode,replaceParams,appointTargets,customTaskService.getResourceLock(customTask,customPreAction,step,step),commonSiteMemory.getLoadSpecification(customPreAction.getLoadModelCode()),memoryNeedLockDTO,containerLoads,cell,resultScope);
                        if(!flag){
                            //unLockCustomResource(vehicleTask,commonSiteMemory);
                            rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]动态查找前置条件[{}]未找到资源!",vehicleTask.getTaskId(),preActionCode);
                            return null;
                        }
                        String preTargetCell = String.valueOf(appointTargets.get(preActionCode+"-"+paramKey+"_location"));
                        cell = layout.getSysCellMap().get(preTargetCell);
                    }
                    if(optimal){
                        preActions = sortPreActions(currentCell.getLocationId(),commonSiteMemory,preActions,appointTargets,vehicleInfo,vehicleTask,layout,paramKey);
                    }
                    for(CustomAction customPreAction : preActions){
                        String preActionCode = customPreAction.getCode();
                        vehicleTask.setCurrentActionCode(preActionCode);
                        String scopeCode = null;

                        if(customPreAction.getPathCode() != null){
                            scopeCode = customPreAction.getPathCode().get(vehicleInfo.getCurrentMapId());
                        }

                        String resultScope = matrixMapService.getScopeCode(commonSiteMemory.getSiteId(),scopeCode,vehicleInfo,vehicleInfo.getCurrentMapId());

                        String preTargetCell = String.valueOf(appointTargets.get(preActionCode+"-"+paramKey+"_location"));
                        String preTargetAngle = null;
                        if(appointTargets.get(preActionCode+"-"+paramKey+"_angle") != null){
                            preTargetAngle = String.valueOf(appointTargets.get(preActionCode+"-"+paramKey+"_angle"));
                        }


                        //scopeCode = matrixMapService.getScopeCode(vehicleTask.getSiteId(),scopeCode,vehicleInfo,vehicleInfo.getLogicId());

                        rmsLogService.debug(vehicleTask.getSiteId(),"当前任务[{}]获取前置任务[{}]目标点[{}]",vehicleTask.getTaskId(),preActionCode,preTargetCell);
                        //前置任务和子节点一起执行
                        SysCell preTarget = layout.getSysCellMap().get(preTargetCell);
                        pathActionTask.setCustomCode(customPreAction.getCode());
                        pathActionTask.setCustomName(customPreAction.getActionName());
                        pathActionTask.setTargetLocationId(preTarget.getLocationId());
                        if(preTargetAngle != null){
                            pathActionTask.setTargetAngle(Integer.parseInt(preTargetAngle));
                        }
                        pathActionTask.setMapScopeCode(resultScope);
                        pathActionTask.setTrafficPriority(customPreAction.getTrafficPriority());
                    }
                }
            }
        }


        return pathActionTask;
    }

    /**
     * 计算自定义任务节点路径 排队->旋转->目标->缓冲
     * @return
     */
    protected PathActionTask buildCustomPathAction(Integer step,String paramKey,long trafficPriority,PathActionTask pathActionTask,VehicleInfo vehicleInfo,VehicleType vehicleType,Map<String,Object> appointTargets, CustomAction customAction,Map<String,Object> replaceParams,List<CustomCheckParam> customCheckParams,VehicleTask vehicleTask,CustomTask customTask,CommonSiteMemory commonSiteMemory,String actionCode,String actionName){

        String mapScopeCode = null;
        if(customAction != null && customAction.getPathCode() != null){
            mapScopeCode = customAction.getPathCode().get(vehicleInfo.getCurrentMapId());
        }

        pathActionTask.setMapScopeCode(mapScopeCode);

        //到达当前节点
        if(appointTargets != null){
            Integer siteId = commonSiteMemory.getSiteId();
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            String stepTargetLocation = Constant.stepTargetLocation+"-"+paramKey;
            String stepTargetAngle = Constant.stepTargetAngle+"-"+paramKey;
            String targetLocationId = String.valueOf(appointTargets.get(stepTargetLocation));
            String targetAngle = null;
            if(appointTargets.get(stepTargetAngle) != null){
                targetAngle = String.valueOf(appointTargets.get(stepTargetAngle));
            }
            String currentLocationId = String.valueOf(appointTargets.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL));
            SysCell currentCell = layout.getSysCellMap().get(currentLocationId);
            pathActionTask.setCurrentCell(currentCell.getCellMap().get(vehicleInfo.getCurrentMapId()));
            pathActionTask.setTargetLocationId(targetLocationId);
            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());


            //查看是否需要处理前置任务
            boolean pathJoint = customAction != null && (customAction.getSplitExecute() == null || !customAction.getSplitExecute());
            boolean optimal = customAction != null && customAction.getActionExecuteType() != null && ActionExecuteType.OPTIMAL.equals(customAction.getActionExecuteType());
            List<CustomAction> preActions = new ArrayList<>();
            if(!CollectionUtils.isEmpty(customCheckParams)){
                for(CustomCheckParam customCheckParam : customCheckParams){
                    if(customCheckParam.getActionCode() != null
                            && customTask.getCustomPreActions() != null
                            && customTask.getCustomPreActions().containsKey(customCheckParam.getActionCode())){
                        String preActionCode = customCheckParam.getActionCode();
                        CustomAction customPreAction = customTask.getCustomPreActions().get(preActionCode);
                        if(customPreAction == null){
                            continue;
                        }
                        boolean check = needRunPreAction(commonSiteMemory,vehicleTask.getTaskId(),customCheckParam,replaceParams,vehicleTask.getRequestParams(),appointTargets);
                        if(check){
                            preActions.add(customPreAction);
                        }
                    }
                }
                if(!CollectionUtils.isEmpty(preActions)){
                    SysCell cell = layout.getSysCellMap().get(currentLocationId);
                    for(CustomAction customPreAction : preActions){
                        //需要执行前置条件
                        String preActionCode = customPreAction.getCode();
                        vehicleTask.setCurrentActionCode(preActionCode);

                        MemoryNeedLockDTO memoryNeedLockDTO = MemoryNeedLockDTO.getMemoryNeedLockByTask(vehicleTask);


                        List<CustomLoadParam> vehicleContainers = ReplaceUtil.getListValue(appointTargets.get(Constant.vehicleContainers));
                        List<CustomLoadParam> containerLoads = Util.GSON.fromJson(Util.GSON.toJson(vehicleContainers),new TypeToken<List<CustomLoadParam>>(){}.getType());
                        Map<String,AppointResource> preAppointResource = customPreAction.getTargetAction().getTarget();
                        List<TaskLimiter> taskLimiters = commonSiteMemory.getNotBeforePrepareTaskLimit();

                        Map<String,VehicleTaskPrepare> vehicleTaskPrepareMap = vehicleTask.getVehicleTaskPrepares();
                        if(vehicleTaskPrepareMap == null){
                            vehicleTaskPrepareMap = new NullSafeConcurrentMap<>();
                        }
                        VehicleTaskPrepare vehicleTaskPrepare = vehicleTaskPrepareMap.get(vehicleInfo.getId());
                        if(vehicleTaskPrepare == null){
                            vehicleTaskPrepare = new VehicleTaskPrepare();
                            vehicleTaskPrepare.setVehicleUniqueId(vehicleInfo.getId());
                            vehicleTaskPrepare.setVehicleCode(vehicleInfo.getVehicleCode());
                            vehicleTaskPrepare.setVehicleType(vehicleInfo.getVehicleType());
                            vehicleTaskPrepare.setVehicleModel(vehicleInfo.getVehicleModel());
                        }
                        vehicleTaskPrepareMap.put(vehicleInfo.getId(),vehicleTaskPrepare);
                        vehicleTask.setVehicleTaskPrepares(vehicleTaskPrepareMap);

                        String scopeCode = null;
                        if(customPreAction.getPathCode() != null){
                            scopeCode = customPreAction.getPathCode().get(vehicleInfo.getCurrentMapId());
                        }

                        String resultScope = matrixMapService.getScopeCode(commonSiteMemory.getSiteId(),scopeCode,vehicleInfo,vehicleInfo.getCurrentMapId());

                        boolean flag = findResource(taskLimiters,vehicleTask.getSiteId(),null,commonSiteMemory,vehicleTask,vehicleTaskPrepare,vehicleInfo,customPreAction.getTargetAction().getLastActions(),preAppointResource,customPreAction.getName() ,customPreAction.getCode()+"-"+paramKey,actionCode,replaceParams,appointTargets,customTaskService.getResourceLock(customTask,customPreAction,step,step),commonSiteMemory.getLoadSpecification(customPreAction.getLoadModelCode()),memoryNeedLockDTO,containerLoads,cell,resultScope);
                        if(!flag){
                            //unLockCustomResource(vehicleTask,commonSiteMemory);
                            rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]查找前置条件[{}]未找到资源!",vehicleTask.getTaskId(),preActionCode);
                            return null;
                        }
                        String preTargetCell = String.valueOf(appointTargets.get(preActionCode+"-"+paramKey+"_location"));
                        cell = layout.getSysCellMap().get(preTargetCell);
                    }
                    if(optimal){
                        preActions = sortPreActions(currentCell.getLocationId(),commonSiteMemory,preActions,appointTargets,vehicleInfo,vehicleTask,layout,paramKey);
                    }
                    for(CustomAction customPreAction : preActions){
                        String preActionCode = customPreAction.getCode();
                        vehicleTask.setCurrentActionCode(preActionCode);
                        String scopeCode = null;

                        if(customPreAction.getPathCode() != null){
                            scopeCode = customPreAction.getPathCode().get(vehicleInfo.getCurrentMapId());
                        }

                        String resultScope = matrixMapService.getScopeCode(commonSiteMemory.getSiteId(),scopeCode,vehicleInfo,vehicleInfo.getCurrentMapId());

                        String preTargetCell = String.valueOf(appointTargets.get(preActionCode+"-"+paramKey+"_location"));
                        String preTargetAngle = null;
                        if(appointTargets.get(preActionCode+"-"+paramKey+"_angle") != null){
                            preTargetAngle = String.valueOf(appointTargets.get(preActionCode+"-"+paramKey+"_angle"));
                        }


                        //scopeCode = matrixMapService.getScopeCode(vehicleTask.getSiteId(),scopeCode,vehicleInfo,vehicleInfo.getLogicId());

                        rmsLogService.debug(vehicleTask.getSiteId(),"当前任务[{}]计算前置任务[{}]路径[{}]!目标点[{}],是否和当前子节点一起执行[{}]",vehicleTask.getTaskId(),preActionCode,scopeCode,preTargetCell,pathJoint);
                        //前置任务和子节点一起执行
                        SysCell preTarget = layout.getSysCellMap().get(preTargetCell);
                        MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,preTarget);
                        PathActionTask preTask = createStepTask(vehicleTask,vehicleInfo.getVehicleModel(),vehicleType.getCode(),matrixMap.getId(),step,paramKey,customPreAction.getTrafficPriority());
                        preTask.setCustomCode(customPreAction.getCode());
                        preTask.setCustomName(customPreAction.getActionName());
                        preTask.setTargetLocationId(preTarget.getLocationId());
                        preTask.setMapScopeCode(resultScope);
                        OrderNode lastNode = null;
                        OrderEdge lastEdge = null;
                        if(!CollectionUtils.isEmpty(pathActionTask.getOrderNodes())){
                            lastNode = pathActionTask.getOrderNodes().get(pathActionTask.getOrderNodes().size()-1);
                        }
                        if(!CollectionUtils.isEmpty(pathActionTask.getOrderEdges())){
                            lastEdge = pathActionTask.getOrderEdges().get(pathActionTask.getOrderEdges().size()-1);
                        }
                        List<CustomLoadParam> vehicleContainers = ReplaceUtil.getListValue(appointTargets.get(Constant.vehicleContainers));
                        List<CustomLoadParam> containerLoads = Util.GSON.fromJson(Util.GSON.toJson(vehicleContainers),new TypeToken<List<CustomLoadParam>>(){}.getType());
                        preTask = buildCustomTaskPath(step,preTask,lastNode,lastEdge,resultScope,preTargetCell,preTargetAngle,customPreAction,vehicleInfo,vehicleType,vehicleTask,appointTargets,commonSiteMemory);
                        appointTargets.remove(preActionCode+"-"+paramKey+"_location");
                        if(preTask == null || CollectionUtils.isEmpty(preTask.getOrderNodes())){
                            rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}][{}]动作[{}]计算路径失败!",vehicleTask.getTaskId(),step,customPreAction.getCode());
                            //return pathActionTask;
                            pathActionTask.setOrderEdges(null);
                            pathActionTask.setOrderNodes(null);
                            return pathActionTask;
                        }
                        if(pathJoint){
                            pathActionTask = taskBuildService.buildPathJoint(pathActionTask,preTask);
                            pathActionTask.setCurrentCell(currentCell.getCellMap().get(vehicleInfo.getCurrentMapId()));
                            pathActionTask.setTargetLocationId(preTarget.getLocationId());
                            pathActionTask.setCustomCode(actionCode);
                            pathActionTask.setCustomName(actionName);
                            OrderNode orderNode = pathActionTask.getOrderNodes().get(pathActionTask.getOrderNodes().size()-1);
                            appointTargets.put(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL,orderNode.getNodePosition().getLocationId());
                            appointTargets.put(ParamType.VEHICLE +Constant.HYPHEN+ParamType.ANGLE,orderNode.getTargetAngle());
                            appointTargets.put(ParamType.VEHICLE +Constant.HYPHEN+ParamType.NAVI+Constant.HYPHEN+ParamType.ANGLE,orderNode.getTargetNAngle());
                            appointTargets.put(Constant.vehicleContainers,containerLoads);
                        }else{
                            return preTask;
                        }
                    }
                }
            }

            PathActionTask target = createStepTask(vehicleTask,vehicleInfo.getVehicleModel(),vehicleType.getCode(),vehicleInfo.getCurrentMapId(),step,paramKey,trafficPriority);
            target.setCurrentCell(currentCell.getCellMap().get(vehicleInfo.getCurrentMapId()));
            target.setTargetLocationId(targetLocationId);
            target.setCustomCode(actionCode);
            target.setCustomName(actionName);
            target.setMapScopeCode(mapScopeCode);
            OrderNode lastNode = null;
            OrderEdge lastEdge = null;
            if(!CollectionUtils.isEmpty(pathActionTask.getOrderNodes())){
                lastNode = pathActionTask.getOrderNodes().get(pathActionTask.getOrderNodes().size()-1);
            }
            if(!CollectionUtils.isEmpty(pathActionTask.getOrderEdges())){
                lastEdge = pathActionTask.getOrderEdges().get(pathActionTask.getOrderEdges().size()-1);
            }
            target = buildCustomTaskPath(step,target,lastNode,lastEdge,mapScopeCode,targetLocationId,targetAngle,customAction,vehicleInfo,vehicleType,vehicleTask,appointTargets,commonSiteMemory);
            if(target == null || CollectionUtils.isEmpty(target.getOrderNodes())){
                return target;
            }

            pathActionTask = taskBuildService.buildPathJoint(pathActionTask,target);
        }


        return pathActionTask;
    }

    /**
     * 自定义任务路径组装
     *
     * @param targetLocationId
     * @param customAction
     * @param vehicleTask
     * @return
     */
    public PathActionTask buildCustomTaskPath(Integer step,PathActionTask pathActionTask,OrderNode lastNode, OrderEdge lastEdge,String mapScopeCode, String targetLocationId,String targetAngle, CustomAction customAction,VehicleInfo vehicleInfo,VehicleType vehicleType, VehicleTask vehicleTask, Map<String,Object> params,CommonSiteMemory commonSiteMemory) {
        if (null == vehicleTask) {
            return pathActionTask;
        }

        if(pathActionTask.getMapScopeCode() == null && mapScopeCode != null){
            pathActionTask.setMapScopeCode(mapScopeCode);
        }

        String currentLocationId = String.valueOf(params.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL));
        Integer agvCurrentDirection = Integer.parseInt(String.valueOf(params.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.ANGLE)));
        //Integer agvCurrentNDirection = Integer.parseInt(String.valueOf(params.get(ParamType.VEHICLE+Constant.HYPHEN+ParamType.NAVI+Constant.HYPHEN+ParamType.ANGLE)));

        Integer siteId = vehicleTask.getSiteId();
        String vehicleCode = vehicleTask.getCurrentVehicleCode();
        String taskId = vehicleTask.getTaskId();

        Integer vehicleTargetAngle = null;
        if(targetAngle != null){
            vehicleTargetAngle = Double.valueOf(targetAngle).intValue();
        }

        if (null == targetLocationId) {
            // 任务没有找到目标点，不能执行
            rmsLogService.debug(siteId, "任务[{}]没有找到目标点，不能执行。", taskId);
            return pathActionTask;
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        SysCell currentCell = layout.getSysCellMap().get(currentLocationId);
        SysCell targetCell = layout.getSysCellMap().get(targetLocationId);
        List<TaskBuildParam> taskBuildParams = new ArrayList<>();

        //AGVNoChangeDTO agvNoChangeDTO = .getFormAgvNextCellNoChange(vehicleCode);
        AStarPathDTO aStarPathDTO = null;
        Elevator elevator = null;
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        MatrixMap sourceMatrixMap;
        MatrixMap targetMatrixMap;
        //如果当前点是电梯点那么取目标地图
        if(ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode())){
            sourceMatrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,targetCell);
        }else{
            sourceMatrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,currentCell);
        }

        if(ParamType.ELEVATOR.toString().equals(targetCell.getAreaCode())){
            targetMatrixMap = sourceMatrixMap;
        }else{
            targetMatrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,targetCell);
        }

        Cell startCell = currentCell.getCellMap().get(sourceMatrixMap.getId());
        Cell endCell = targetCell.getCellMap().get(targetMatrixMap.getId());
        String startScopeCode = matrixMapService.getScopeCode(siteId,mapScopeCode,vehicleInfo,sourceMatrixMap.getId());
        String targetScopeCode = matrixMapService.getScopeCode(siteId,mapScopeCode,vehicleInfo,targetMatrixMap.getId());
        pathActionTask.setMapScopeCode(startScopeCode);
        pathActionTask.setTargetScopeCode(targetScopeCode);
        if (currentLocationId.equals(targetLocationId)) {
            List<String> pathLocationIds = new ArrayList<>();
            pathLocationIds.add(currentLocationId);
            aStarPathDTO = new AStarPathDTO(pathLocationIds, null);
        } else {
            List<CustomLoadParam> customLoadParams = ReplaceUtil.getListValue(params.get(Constant.vehicleContainers));
            boolean isEmpty = taskService.checkVehicleIsEmpty(customLoadParams);
            // 只能避让分段计算路径
            List<String> passPoints = new ArrayList<>();
            VehicleNoChangeDTO vehicleNoChangeDTO = commonSiteMemory.getFormVehicleNextCellNoChange(vehicleCode,vehicleInfo.getVehicleModel());
            if (null != vehicleNoChangeDTO && null != vehicleNoChangeDTO.getAvoidLocationId()) {
                if (null != vehicleNoChangeDTO.getNextLocationId()) {
                    passPoints.add(vehicleNoChangeDTO.getNextLocationId());
                }
                passPoints.add(vehicleNoChangeDTO.getAvoidLocationId());
            }
            //查看是否跨楼层



            if (!sourceMatrixMap.getId().equals(targetMatrixMap.getId())) {
                elevator = getCanUseElevator(startCell,endCell,sourceMatrixMap,targetMatrixMap,siteId,vehicleTask,commonSiteMemory,customAction, vehicleTask.getRequestParams(), params,vehicleType,vehicleInfo,startScopeCode,targetScopeCode,pathActionTask.getCustomCode());
                if(elevator == null){
//                    getCanUseLogicConnect(taskId, customAction, commonSiteMemory, vehicleInfo, vehicleType, matrixMap);
                    rmsLogService.debug(siteId,"任务[{}]计算路径失败,当前点[{}]到目标点[{}]不在同一个逻辑区，未找到可用的电梯!",taskId,currentLocationId,targetLocationId);
                    return pathActionTask;
                }
                aStarPathDTO = getElevatorPaths(siteId,sourceMatrixMap,targetMatrixMap,currentCell,targetCell,isEmpty,vehicleInfo,vehicleType,agvCurrentDirection,startScopeCode,targetScopeCode,vehicleCode,passPoints,elevator,taskId, vehicleNoChangeDTO, taskBuildParams);
            }else {
                aStarPathDTO = getPaths(isEmpty, sourceMatrixMap, vehicleInfo, agvCurrentDirection, taskId, currentLocationId, targetLocationId, startScopeCode, vehicleCode, passPoints, vehicleNoChangeDTO, taskBuildParams);
            }
        }
        if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
            rmsLogService.debug(siteId, "任务[{}]起点[{}]到目标点[{}]的路径计算失败。", taskId, currentLocationId, targetLocationId);
            taskService.buildPathFailed(pathActionTask.getCustomCode(),vehicleTask,vehicleInfo,targetLocationId,startScopeCode,targetScopeCode,false);
            return pathActionTask;
        }
        Integer speed = null;

        TargetAction targetAction = null;
        if(customAction != null){
            targetAction = customAction.getTargetAction();
        }

        try {
            pathActionTask = pathService.buildPathWithActions(pathActionTask,lastNode,lastEdge,params,sourceMatrixMap,targetMatrixMap, aStarPathDTO, null , null, vehicleTargetAngle, speed,agvCurrentDirection,null,vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(),startScopeCode,targetScopeCode,targetAction,elevator);
            if(customAction != null){
                if(pathActionTask != null && !CollectionUtils.isEmpty(pathActionTask.getOrderNodes())){
                    pathActionTask.setTargetLocationId(pathActionTask.getOrderNodes().get(pathActionTask.getOrderNodes().size()-1).getNodePosition().getLocationId());
                    //build路径函数
                    List<VehicleAction> vehicleActions = customAction.getPathProgramming();
                    if(!CollectionUtils.isEmpty(vehicleActions)){
                        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                        List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
                        for(int i = 0;i < orderNodes.size();i++){
                            OrderNode orderNode = orderNodes.get(i);
                            OrderEdge orderEdge = null;
                            if(!CollectionUtils.isEmpty(orderEdges) && i < orderEdges.size()){
                                orderEdge = orderEdges.get(i);
                            }
                            OrderNode lastOrderNode = null;
                            OrderEdge lastOrderEdge = null;
                            if(i > 0){
                                lastOrderNode = orderNodes.get(i - 1);
                                lastOrderEdge = orderEdges.get(i - 1);
                            }
                            pathService.buildOrderNode(lastOrderNode,orderNode,orderNode.getSequenceId().equals(orderNodes.size()-1),vehicleModel,vehicleActions,commonSiteMemory,params,pathActionTask);
                            if(orderEdge != null){
                                pathService.buildOrderEdge(lastOrderNode,lastOrderEdge,orderNode,orderEdge,vehicleModel,vehicleActions,vehicleActions,commonSiteMemory,pathActionTask,params);
                            }
                        }
                    }
                    pathActionTask.setStep(step);
                }
            }
        }catch (Exception e){
            rmsLogService.error(siteId,"build任务[{}]路径异常{}!",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
            taskService.buildPathFailed(pathActionTask.getCustomCode(),vehicleTask,vehicleInfo,targetLocationId,startScopeCode,targetScopeCode,true);
        }

        if(pathActionTask != null && !CollectionUtils.isEmpty(pathActionTask.getOrderNodes())){
            pathActionTask.setTaskBuildParams(taskBuildParams);
        }


        return pathActionTask;
    }

    /**
     * astar计算
     * @param isEmpty
     * @param matrixMap
     * @param vehicleInfo
     * @param agvCurrentDirection
     * @param taskId
     * @param currentLocationId
     * @param targetLocationId
     * @param mapScopeCode
     * @param vehicleCode
     * @param passPoints
     * @return
     */
    public AStarPathDTO getPaths(boolean isEmpty,MatrixMap matrixMap,VehicleInfo vehicleInfo,Integer agvCurrentDirection,String taskId,String currentLocationId,String targetLocationId,String mapScopeCode,String vehicleCode,List<String> passPoints, VehicleNoChangeDTO vehicleNoChangeDTO, List<TaskBuildParam> taskBuildParams){
        AStarPathDTO aStarPathDTO = null;
        AStarShortestPath starShortestPath = null;
        if (isEmpty) {
            try {
                starShortestPath = pathService.getEmptyAStarShortestPath(matrixMap, vehicleInfo, agvCurrentDirection, taskId,currentLocationId, targetLocationId, mapScopeCode, vehicleNoChangeDTO, true, taskBuildParams);
                aStarPathDTO = pathService.getDrivePath(matrixMap, mapScopeCode, currentLocationId, targetLocationId, starShortestPath, taskId, vehicleCode, passPoints, vehicleInfo, vehicleNoChangeDTO, true, agvCurrentDirection, taskBuildParams);
            }catch (Exception e){
                rmsLogService.error(vehicleInfo.getSiteId(),"任务[{}]计算路径异常:{}",taskId,Util.getExceptionInfo(e));
            }
            try {
                if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
                    starShortestPath = pathService.getEmptyAStarShortestPath(matrixMap, vehicleInfo, agvCurrentDirection, taskId,currentLocationId, targetLocationId, mapScopeCode, vehicleNoChangeDTO, false, taskBuildParams);
                    aStarPathDTO = pathService.getDrivePath(matrixMap, mapScopeCode, currentLocationId, targetLocationId, starShortestPath, taskId, vehicleCode, passPoints, vehicleInfo, vehicleNoChangeDTO, false, agvCurrentDirection, taskBuildParams);
                }
            }catch (Exception e){
                rmsLogService.error(vehicleInfo.getSiteId(),"任务[{}]计算路径异常:{}",taskId,Util.getExceptionInfo(e));
            }
        } else {
            try {
                starShortestPath = pathService.getHeavyAStarShortestPath(matrixMap,mapScopeCode,currentLocationId, targetLocationId,vehicleInfo,agvCurrentDirection,taskId,vehicleNoChangeDTO,true, taskBuildParams);
                aStarPathDTO = pathService.getDrivePath(matrixMap, mapScopeCode, currentLocationId, targetLocationId, starShortestPath, taskId, vehicleCode, passPoints, vehicleInfo, vehicleNoChangeDTO, true, agvCurrentDirection, taskBuildParams);
            }catch (Exception e){
                rmsLogService.error(vehicleInfo.getSiteId(),"任务[{}]计算路径异常:{}",taskId,Util.getExceptionInfo(e));
            }
            try {
                if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
                    starShortestPath = pathService.getHeavyAStarShortestPath(matrixMap,mapScopeCode,currentLocationId, targetLocationId,vehicleInfo,agvCurrentDirection,taskId,vehicleNoChangeDTO,false, taskBuildParams);
                    aStarPathDTO = pathService.getDrivePath(matrixMap, mapScopeCode, currentLocationId, targetLocationId, starShortestPath, taskId, vehicleCode, passPoints, vehicleInfo, vehicleNoChangeDTO, false, agvCurrentDirection, taskBuildParams);
                }
            }catch (Exception e){
                rmsLogService.error(vehicleInfo.getSiteId(),"任务[{}]计算路径异常:{}",taskId,Util.getExceptionInfo(e));
            }
        }
        return aStarPathDTO;
    }
    /**
     * 查找可用电梯
     * @param currentCell
     * @param targetCell
     * @param sourceMatrixMap
     * @param siteId
     * @param vehicleTask
     * @param commonSiteMemory
     * @param customAction
     * @param requestParams
     * @param params
     * @param vehicleType
     * @param vehicleInfo
     * @param sourceScopeCode
     * @param targetScopeCode
     * @return
     */
    public Elevator getCanUseElevator(Cell currentCell,Cell targetCell,MatrixMap sourceMatrixMap,MatrixMap targetMatrixMap,Integer siteId,VehicleTask vehicleTask,
                                       CommonSiteMemory commonSiteMemory,CustomAction customAction,Map<String,Object> requestParams,Map<String,Object> params,
                                       VehicleType vehicleType,VehicleInfo vehicleInfo,String sourceScopeCode,String targetScopeCode,String actionCode){
        String taskId = vehicleTask.getTaskId();
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        List<Elevator> elevators = layout.getElevatorList();
        if(CollectionUtils.isEmpty(elevators)){
            rmsLogService.debug(siteId,"任务[{}]计算路径失败,当前点[{}]到目标点[{}]不在同一个逻辑区，地图未配置电梯属性!",taskId,currentCell.getLocationId(),targetCell.getLocationId());
            return null;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
        Map<String, DeviceEntity> deviceEntityMap = null;
        if(vehicle.getIsSimulator() == null || !vehicle.getIsSimulator()){
            deviceEntityMap = GlobalMemory.deviceMap.values().stream().filter(deviceEntity -> siteId.equals(deviceEntity.getSiteId()) && deviceEntity.getDeviceLocation() != null).collect(Collectors.toMap(DeviceEntity::getDeviceLocation, Function.identity(),(k1, k2)->k1));
            if(CollectionUtils.isEmpty(deviceEntityMap)){
                rmsLogService.debug(siteId,"任务[{}]计算路径失败,当前点[{}]到目标点[{}]不在同一个逻辑区，电梯未绑定!",taskId,currentCell.getLocationId(),targetCell.getLocationId());
                return null;
            }
        }
        Elevator elevator = null;
        List<AppointResource> appointElevators = null;
        if (customAction != null) {
            appointElevators = customAction.getElevators();
        }
        Map<String,Elevator> elevatorMap = elevators.stream().collect(Collectors.toMap(Elevator::getCode, Function.identity(),(key1, key2)->key1));
        List<String> resultCodes = new ArrayList<>();
        if(CollectionUtils.isEmpty(appointElevators)){
            //未指定
            //查看当前小车是否在电梯内
            List<ResourceScore> scores = customTaskDispatcher.computeScore(null,new ArrayList<>(elevatorMap.keySet()),ParamType.ELEVATOR,vehicleType,commonSiteMemory,layout.getSysCellMap().get(currentCell.getLocationId()), CustomLoadParam.vehicleContainerCoverts(vehicleInfo.getContainers()),vehicleInfo,sourceScopeCode,vehicleTask,new VehicleTaskPrepare(vehicleInfo.getId(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(),vehicleInfo.getVehicleModel()),actionCode,false, SortType.Distance);
            if(!CollectionUtils.isEmpty(scores)){
                resultCodes = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
            }
        }else{
            for(AppointResource appointElevator : appointElevators){
                List<String> codes = appointElevator.getCode();
                for(String code : codes){
                    if(code.startsWith("@")){
                        List<String> elevatorCodes = ReplaceUtil.getActionCodes(null,requestParams,params,code);
                        if(!CollectionUtils.isEmpty(elevatorCodes)){
                            resultCodes.addAll(elevatorCodes);
                        }
                    }else{
                        resultCodes.add(code);
                    }
                }
            }
        }
        if(!CollectionUtils.isEmpty(resultCodes)){
            List<Elevator> notEmptyElevator = new ArrayList<>();
            String useElevator = GlobalMemory.getDeviceByTaskId(taskId);

            if(useElevator != null && resultCodes.contains(useElevator)){
                Elevator result = MatrixMapUtil.getElevator(layout,useElevator);
                if(result != null && result.getLogicLocations() != null
                        && !CollectionUtils.isEmpty(result.getInteriorCell())
                        && result.getLogicLocations().get(currentCell.getAreaCode()) != null
                        && result.getLogicLocations().get(targetCell.getAreaCode()) != null){
                    //查看当前楼层是否有入口目标楼层是否有出口
                    //查看点位是否是小车可以过去
                    boolean startFlag = false;
                    if(result.getInteriorCell().contains(currentCell.getLocationId())){
                        startFlag = true;
                    }else{
                        Map<String,DoorPath> start = result.getLogicLocations().get(currentCell.getAreaCode()).getDoors();
                        if(!CollectionUtils.isEmpty(start) && start.containsKey(sourceMatrixMap.getId())){
                            DoorPath doorPath = start.get(sourceMatrixMap.getId());
                            if(!CollectionUtils.isEmpty(doorPath.getOpenRelationIds())){
                                for(String relationId:doorPath.getOpenRelationIds()){
                                    if(sourceMatrixMap.getRouteMap().get(sourceScopeCode).getRelationMap().containsKey(relationId)){
                                        startFlag = true;
                                        break;
                                    }
                                }
                            }
                        }
                    }
                    boolean targetFlag = false;
                    if(result.getInteriorCell().contains(targetCell.getLocationId())){
                        targetFlag = true;
                    }else{
                        /*Map<String,DoorPath> target = result.getLogicLocations().get(targetCell.getAreaCode()).getDoors();
                        if(!CollectionUtils.isEmpty(target) && target.containsKey(targetMatrixMap.getId())){
                            DoorPath doorPath = target.get(targetMatrixMap.getId());
                            if(!CollectionUtils.isEmpty(doorPath.getClose())){
                                for(String relationId:doorPath.getClose()){
                                    if(targetMatrixMap.getRouteMap().get(targetScopeCode).getRelationMap().containsKey(relationId)){
                                        targetFlag = true;
                                        break;
                                    }
                                }
                            }
                        }*/
                    }
                    if(startFlag && targetFlag){
                        elevator = result;
                    }
                }
            }
            if(elevator == null){
                for(String resultCode : resultCodes){
                    Elevator result = MatrixMapUtil.getElevator(layout,resultCode);
                    if(result != null && result.getLogicLocations() != null
                            && !CollectionUtils.isEmpty(result.getInteriorCell())
                            && result.getLogicLocations().get(currentCell.getAreaCode()) != null
                            && result.getLogicLocations().get(targetCell.getAreaCode()) != null){
                        //查看当前楼层是否有入口目标楼层是否有出口
                        //查看点位是否是小车可以过去
                        boolean startFlag = false;
                        if(result.getInteriorCell().contains(currentCell.getLocationId())){
                            startFlag = true;
                        }else{
                            Map<String, DoorPath> start = result.getLogicLocations().get(currentCell.getAreaCode()).getDoors();
                            if(!CollectionUtils.isEmpty(start) && start.containsKey(sourceMatrixMap.getId())){
                                DoorPath doorPath = start.get(sourceMatrixMap.getId());
                                if(!CollectionUtils.isEmpty(doorPath.getOpenRelationIds())){
                                    for(String relationId:doorPath.getOpenRelationIds()){
                                        if(sourceMatrixMap.getRouteMap().get(sourceScopeCode).getRelationMap().containsKey(relationId)){
                                            startFlag = true;
                                            break;
                                        }
                                    }
                                }
                            }
                        }

                        boolean targetFlag = false;
                        if(result.getInteriorCell().contains(targetCell.getLocationId())){
                            targetFlag = true;
                        }else{
                            /*Map<String,DoorPath> target = result.getLogicLocations().get(targetCell.getAreaCode()).getDoors();
                            if(!CollectionUtils.isEmpty(target) && target.containsKey(targetMatrixMap.getId())){
                                DoorPath doorPath = target.get(targetMatrixMap.getId());
                                if(!CollectionUtils.isEmpty(doorPath.getClose())){
                                    for(String relationId:doorPath.getClose()){
                                        if(targetMatrixMap.getRouteMap().get(targetScopeCode).getRelationMap().containsKey(relationId)){
                                            targetFlag = true;
                                            break;
                                        }
                                    }
                                }
                            }*/
                            //TODO 判断是否目标楼层有出去的线
                            targetFlag = true;
                        }
                        if(startFlag && targetFlag){
                            //todo 查看小车是模拟车还是真车在查找电梯设备
                            //查看电梯是否有任务在执行
                            //查看电梯是否有空余位置
                            if(vehicle.getIsSimulator() == null || !vehicle.getIsSimulator()){
                                if(deviceEntityMap != null){
                                    DeviceEntity deviceEntity = deviceEntityMap.get(resultCode);
                                    if(deviceEntity != null){
                                        List<String> e = GlobalMemory.getDeviceTasks(result.getCode());
                                        if(CollectionUtils.isEmpty(e) || e.size() < result.getInteriorCell().size()){
                                            elevator = result;
                                        }else{
                                            notEmptyElevator.add(result);
                                        }
                                        break;
                                    }
                                }
                            }else{
                                elevator = result;
                                break;
                            }
                        }
                    }
                }
            }
            if(elevator == null && !CollectionUtils.isEmpty(notEmptyElevator)){
                //当前所有电梯都有任务
                //直接使用优先级最高的
                elevator = notEmptyElevator.get(0);
            }
        }
        return elevator;
    }

    public AStarPathDTO getElevatorPaths(Integer siteId,MatrixMap sourceMatrixMap,MatrixMap targetMatrixMap,SysCell currentCell,SysCell targetCell,boolean isEmpty,VehicleInfo vehicleInfo,VehicleType vehicleType,Integer agvCurrentDirection,String mapScopeCode,String outScopeCode,String vehicleCode,List<String> passPoints,Elevator elevator,String taskId, VehicleNoChangeDTO vehicleNoChangeDTO, List<TaskBuildParam> taskBuildParams){
        //先计算到入口处
        List<String> pathLocationIds = new ArrayList<>();
        List<Relation> relations = new ArrayList<>();
        String openRelationId = getElevatorRelation(elevator,sourceMatrixMap,true,currentCell,mapScopeCode);
        if(openRelationId == null){
            rmsLogService.debug(siteId,"任务[{}]计算路径失败,当前点[{}]到目标点[{}]不在同一个逻辑区，使用的电梯[{}]没有可用入口!",taskId,currentCell.getLocationId(),targetCell.getLocationId(),elevator.getName());
            return null;
        }
        /*String closeRelationId = getElevatorRelation(elevator,targetMatrixMap,false,targetCell,outScopeCode);
        if(closeRelationId == null){
            rmsLogService.debug(siteId,"任务[{}]计算路径失败,当前点[{}]到目标点[{}]不在同一个逻辑区，使用的电梯[{}]没有可用出口!",taskId,currentCell.getLocationId(),targetCell.getLocationId(),elevator.getName());
            return null;
        }*/
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        SysCell elevatorCell = layout.getSysCellMap().get(elevator.getInteriorCell().get(0));
        Relation openRelation = sourceMatrixMap.getRouteMap().get(mapScopeCode).getRelationMap().get(openRelationId);
        Cell openStartCell = sourceMatrixMap.getCellMap().get(openRelation.getSource());
        Cell openEndCell = sourceMatrixMap.getCellMap().get(openRelation.getTarget());
        //起始点到入口路线
        AStarPathDTO openPaths = getPaths(isEmpty,sourceMatrixMap,vehicleInfo,agvCurrentDirection,taskId,currentCell.getLocationId(),openStartCell.getLocationId(),mapScopeCode,vehicleCode,passPoints, vehicleNoChangeDTO, taskBuildParams);
        if(null == openPaths || CollectionUtils.isEmpty(openPaths.getPathLocationIds())){
            rmsLogService.debug(siteId,"任务[{}]计算当前点[{}]到电梯入口点[{}]失败!",taskId,currentCell.getLocationId(),openStartCell.getLocationId());
            return null;
        }
        pathLocationIds.addAll(openPaths.getPathLocationIds());
        if (!CollectionUtils.isEmpty(openPaths.getRelations())) {
            relations.addAll(openPaths.getRelations());
        }
        relations.add(openRelation);
        //入口路线到电梯
        AStarPathDTO toElevatorPaths = getPaths(isEmpty,sourceMatrixMap,vehicleInfo,openRelation.getAngle(),taskId,openEndCell.getLocationId(),elevatorCell.getLocationId(),mapScopeCode,vehicleCode,passPoints, vehicleNoChangeDTO, taskBuildParams);
        if(null == toElevatorPaths || CollectionUtils.isEmpty(toElevatorPaths.getPathLocationIds())){
            rmsLogService.debug(siteId,"任务[{}]计算电梯入口点[{}]到电梯点[{}]失败!",taskId,openEndCell.getLocationId(),elevatorCell.getLocationId());
            return null;
        }
        pathLocationIds.addAll(toElevatorPaths.getPathLocationIds());
        if (!CollectionUtils.isEmpty(toElevatorPaths.getRelations())) {
            relations.addAll(toElevatorPaths.getRelations());
        }

        AStarPathDTO closePaths = getPaths(isEmpty,targetMatrixMap,vehicleInfo,agvCurrentDirection,taskId,elevatorCell.getLocationId(),targetCell.getLocationId(),outScopeCode,vehicleCode,passPoints, vehicleNoChangeDTO, taskBuildParams);
        if(null == closePaths || CollectionUtils.isEmpty(closePaths.getPathLocationIds())){
            rmsLogService.debug(siteId,"任务[{}]计算电梯点[{}]到电梯出口点[{}]失败!",taskId,elevatorCell.getLocationId(),targetCell.getLocationId());
            return null;
        }

        /*Relation closeRelation = targetMatrixMap.getRouteMap().get(outScopeCode).getRelationMap().get(closeRelationId);
        Cell closeStartCell = targetMatrixMap.getCellMap().get(closeRelation.getSource());
        Cell closeEndCell = targetMatrixMap.getCellMap().get(closeRelation.getTarget());
        //电梯到出口路线
        AStarPathDTO outElevatorPaths = getPaths(isEmpty,targetMatrixMap,vehicleInfo,agvCurrentDirection,taskId,elevatorCell.getLocationId(),closeStartCell.getLocationId(),outScopeCode,vehicleCode,passPoints, vehicleNoChangeDTO, taskBuildParams);
        if(null == outElevatorPaths || CollectionUtils.isEmpty(outElevatorPaths.getPathLocationIds())){
            rmsLogService.debug(siteId,"任务[{}]计算电梯点[{}]到电梯出口点[{}]失败!",taskId,elevatorCell.getLocationId(),closeStartCell.getLocationId());
            return null;
        }
        outElevatorPaths.getPathLocationIds().remove(0);
        pathLocationIds.addAll(outElevatorPaths.getPathLocationIds());
        if (!CollectionUtils.isEmpty(outElevatorPaths.getRelations())) {
            relations.addAll(outElevatorPaths.getRelations());
        }
        relations.add(closeRelation);

        //出口路线到目标点
        AStarPathDTO closePaths = getPaths(isEmpty,targetMatrixMap,vehicleInfo,agvCurrentDirection,taskId,closeEndCell.getLocationId(),targetCell.getLocationId(),mapScopeCode,vehicleCode,passPoints, vehicleNoChangeDTO, taskBuildParams);
        if(null == closePaths || CollectionUtils.isEmpty(closePaths.getPathLocationIds())){
            rmsLogService.debug(siteId,"任务[{}]计算电梯出口点[{}]到目标点[{}]失败!",taskId,closeEndCell.getLocationId(),targetCell.getLocationId());
            return null;
        }*/
        closePaths.getPathLocationIds().remove(0);
        pathLocationIds.addAll(closePaths.getPathLocationIds());
        if (!CollectionUtils.isEmpty(closePaths.getRelations())) {
            relations.addAll(closePaths.getRelations());
        }
        return new AStarPathDTO(pathLocationIds, relations);
    }

    /**
     * 寻找电梯出入口
     * @param elevator
     * @param matrixMap
     * @param openFlag
     * @param sysCell
     * @return
     */
    private String getElevatorRelation(Elevator elevator,MatrixMap matrixMap,boolean openFlag,SysCell sysCell,String scopeCode){
        String relationId = null;
        double distance = 0;
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(matrixMap.getSiteId());
        ScopeInfo scopeInfo = matrixMap.getRouteMap().get(scopeCode);
        Map<String,Relation> relationMap = scopeInfo.getRelationMap();
        Map<String,Cell> cellMap = matrixMap.getCellMap();
        DoorPath doorPath = elevator.getLogicLocations().get(matrixMap.getAreaCode()).getDoors().get(matrixMap.getId());
        List<String> relations = null;
        if(openFlag){
            relations = doorPath.getOpenRelationIds();
        //}else{
        //    relations = doorPath.getClose();
        }
        if(!CollectionUtils.isEmpty(relations)){
            for(String line : relations){
                Relation relation = relationMap.get(line);
                if(relation == null){
                    continue;
                }
                String cellId = null;
                if(openFlag){
                    cellId = relation.getSource();
                }else{
                    cellId = relation.getTarget();
                }
                Cell targetCell = cellMap.get(cellId);
                if(targetCell != null){
                    double cellDistance = Util.getDistance(sysCell,layout.getSysCellMap().get(targetCell.getLocationId()));
                    //找距离最近的电梯出入点
                    if(distance == 0 || cellDistance < distance){
                        relationId = line;
                        distance = cellDistance;
                    }
                }
            }
        }
        return relationId;
    }


    protected List<CustomAction> sortPreActions(String currentLocation,CommonSiteMemory commonSiteMemory,
                                                List<CustomAction> customActions,Map<String,Object> appointTarget,
                                                VehicleInfo vehicleInfo,VehicleTask vehicleTask,Layout layout,String paramKey){
        if(!CollectionUtils.isEmpty(customActions)){
            if(customActions.size() == 1){
                return customActions;
            }else{
                Map<String,CustomAction> customActionMap = new HashMap<>();
                for(CustomAction customAction : customActions){
                    customActionMap.put(customAction.getCode(),customAction);
                }
                List<CustomAction> resultActions = new ArrayList<>();
                SysCell currentCell = layout.getSysCellMap().get(currentLocation);
                while (customActionMap.size()>0){
                    CustomAction customAction = sortPreAction(currentCell,commonSiteMemory,customActionMap,appointTarget,vehicleInfo,vehicleTask,layout,paramKey);
                    resultActions.add(customAction);
                    String actionCode = customAction.getCode();
                    String preTargetCell = String.valueOf(appointTarget.get(actionCode+"-"+paramKey+"_location"));
                    currentCell = layout.getSysCellMap().get(preTargetCell);
                    customActionMap.remove(actionCode);
                }
                return resultActions;
            }
        }else{
            return customActions;
        }
    }

    public CustomAction sortPreAction(SysCell currentCell,CommonSiteMemory commonSiteMemory,Map<String,CustomAction> customActions,
                                      Map<String,Object> appointTarget,
                                      VehicleInfo vehicleInfo,VehicleTask vehicleTask,Layout layout,String paramKey){
        if(customActions.size() == 1){
            return new ArrayList<>(customActions.values()).get(0);
        }
        CustomAction lastCustom = null;
        double distance = 0;
        for(CustomAction customAction : customActions.values()){
            String actionCode = customAction.getCode();
            String preTargetCell = String.valueOf(appointTarget.get(actionCode+"-"+paramKey+"_location"));
            SysCell targetCell = layout.getSysCellMap().get(preTargetCell);
            AStarPathDTO aStarPathDTO = null;
            String scopeCode = null;
            if(customAction.getPathCode() != null){
                scopeCode = customAction.getPathCode().get(vehicleInfo.getCurrentMapId());
            }
            scopeCode = matrixMapService.getScopeCode(commonSiteMemory.getSiteId(),scopeCode,vehicleInfo,vehicleInfo.getCurrentMapId());
            if(currentCell.getAreaCode().equals(targetCell.getAreaCode()) || ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode()) || ParamType.ELEVATOR.toString().equals(targetCell.getAreaCode())){
                MatrixMap matrixMap = matrixMapService.getMemoryMatrixMap(vehicleInfo.getCurrentMapId());
                AStarShortestPath starShortestPath = pathService.getHeavyAStarShortestPath(matrixMap, scopeCode,currentCell.getLocationId(), targetCell.getLocationId(), vehicleInfo,vehicleInfo.getDirection(),vehicleTask.getTaskId(),null,false, null);
                aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), targetCell.getLocationId(), starShortestPath, vehicleTask.getTaskId(), vehicleInfo.getVehicleCode(), null, vehicleInfo, null, false, vehicleInfo.getDirection(), null);
                if (null == aStarPathDTO || (CollectionUtils.isEmpty(aStarPathDTO.getRelations()) && CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds()))){

                }else{
                    double finalDistance = Util.getPathDistance(aStarPathDTO.getRelations());
                    if(distance == 0 || distance > finalDistance){
                        distance = finalDistance;
                        lastCustom = customAction;
                    }
                }
            }
        }
        if(lastCustom == null){
            lastCustom = new ArrayList<>(customActions.values()).get(0);
        }
        return lastCustom;
    }

    /**
     * 创建任务
     * @param vehicleTask
     * @param vehicleType
     * @param vehicleModel
     * @param mapId
     * @param step
     * @return
     */
    protected PathActionTask createStepTask(VehicleTask vehicleTask,String vehicleModel,String vehicleType,String mapId,Integer step,String paramKey,long trafficPriority){
        PathActionTask pathActionTask = new PathActionTask();
        pathActionTask.setSiteId(vehicleTask.getSiteId());
        pathActionTask.setClusterIndex(vehicleTask.getClusterIndex());
        pathActionTask.setVehicleType(vehicleType);
        pathActionTask.setVehicleModel(vehicleModel);
        pathActionTask.setVehicleCode(vehicleTask.getCurrentVehicleCode());
        pathActionTask.setStep(step);
        pathActionTask.setTaskId(vehicleTask.getTaskId());
        pathActionTask.setTaskStepId(vehicleTask.getTaskId()+Constant.HYPHEN+step);
        pathActionTask.setTaskStatus(vehicleTask.getTaskStatus());
        pathActionTask.setClusterIndex(vehicleTask.getClusterIndex());
        pathActionTask.setMatrixMapId(mapId);
        pathActionTask.setRouteMap(vehicleTask.getMapScopeCode());
        pathActionTask.setMapScopeCode(vehicleTask.getMapScopeCode());
        pathActionTask.setPriority(vehicleTask.getJobPriority());
        pathActionTask.setVehicleUniqueId(Util.createId(vehicleTask.getSiteId(),vehicleModel,vehicleTask.getCurrentVehicleCode()));
        //pathActionTask.setPathActions(emptyPathWithActions);
        pathActionTask.setCreateTime(LocalDateTime.now());
        pathActionTask.setUpdateTime(LocalDateTime.now());
        pathActionTask.setLastSendTime(System.currentTimeMillis());
        pathActionTask.setTaskType(vehicleTask.getVehicleTaskType());
        pathActionTask.setParamKey(paramKey);
        pathActionTask.setTrafficPriority(trafficPriority);
        return pathActionTask;
    }

    /**
     * 寻找可用资源
     * @param taskLimiters
     * @param siteId
     * @param paramKey
     * @param commonSiteMemory
     * @param vehicleTask
     * @param vehicleTaskPrepare
     * @param vehicleInfo
     * @param lastActions
     * @param appointResourceMap
     * @param actionName
     * @param actionCode
     * @param nextActionCode
     * @param replaceParams
     * @param actualTarget
     * @param lockTime
     * @param memoryNeedLockDTO
     * @param vehicleContainers
     * @param scopeCode
     * @return
     */
    protected boolean findResource(List<TaskLimiter> taskLimiters, Integer siteId, String paramKey, CommonSiteMemory commonSiteMemory,
                                 VehicleTask vehicleTask, VehicleTaskPrepare vehicleTaskPrepare, VehicleInfo vehicleInfo,
                                 List<VehicleAction> lastActions, Map<String,AppointResource> appointResourceMap,
                                 String actionName, String actionCode, String nextActionCode,
                                 Map<String,Object> replaceParams, Map<String,Object> actualTarget, Map<String,Boolean> lockTime,LoadSpecification loadSpecification,
                                 MemoryNeedLockDTO memoryNeedLockDTO, List<CustomLoadParam> vehicleContainers, SysCell currentCell, String scopeCode){
        List<String> sort = sortFindResource(appointResourceMap, vehicleTask,actionName,actionCode,replaceParams,actualTarget,vehicleTaskPrepare);
        if(sort == null){
            customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
            return false;
        }
        List<VehicleAction> actions = new ArrayList<>();
        if(!CollectionUtils.isEmpty(lastActions)){
            actions = lastActions.stream().filter(vehicleAction -> vehicleAction.getVehicleType() == null || vehicleInfo.getVehicleType().equals(vehicleAction.getVehicleType())).collect(Collectors.toList());
        }
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        List<CustomLoadParam> checkUpAndDownSort = taskBuildService.checkUpAndDownSort(siteId,vehicleModel.getAdapterType(vehicle),actions);
        //rmsLogService.debug(siteId,"任务[{}]动作{},loadParam{}",vehicleTask.getTaskId(),Util.GSON.toJson(actions),Util.GSON.toJson(checkUpAndDownSort));
        List<String> executeResource = new ArrayList<>();
        String targetCode = null;
        String taskId = vehicleTask.getTaskId();
        //先根据动作处理需要的资源，主要是load和storage
        CustomLoadParam putLoad = null;
        CustomLoadParam fetchLoad = null;
        for(CustomLoadParam customLoadParam : checkUpAndDownSort){
            //如果是取，就找load；如果是放，就找storage
            if(!CollectionUtils.isEmpty(customLoadParam.getTo_vehicle_storages())){
                //取载具
                fetchLoad = customLoadParam;
            }else if(!CollectionUtils.isEmpty(customLoadParam.getFrom_vehicle_storages())){
                //放载具
                putLoad = customLoadParam;
            }
        }

        //处理载具
        AppointResource loadResource = appointResourceMap.get(ParamType.LOAD.toString());
        if(loadResource != null){
            String type = ReplaceUtil.getResourceType(loadResource,null,null,null,vehicleTask.getRequestParams(),actualTarget);
            if(type != null && type.contains(ParamType.LOAD.toString())){
                targetCode = getCanUseResource(taskLimiters,paramKey,replaceParams,actualTarget,loadResource,fetchLoad,putLoad,loadSpecification,vehicleTask,vehicleTaskPrepare,vehicleInfo,actionCode,nextActionCode,actionName,lockTime,commonSiteMemory,memoryNeedLockDTO,vehicleContainers,currentCell,ParamType.LOAD.toString(),scopeCode);
                if(targetCode == null){
                    //rmsLogService.debug(siteId,"任务[{}]任务动作[{}]获取资源失败!",taskId,actionCode);
                    customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                    return false;
                }
            }
        }
        //处理储位资源
        AppointResource storageResource = appointResourceMap.get(ParamType.STORE.toString());
        if(storageResource != null){
            String type = ReplaceUtil.getResourceType(storageResource,null,null,null,vehicleTask.getRequestParams(),actualTarget);
            if(type != null && type.contains(ParamType.STORE.toString())){
                targetCode = getCanUseResource(taskLimiters,paramKey,replaceParams,actualTarget,storageResource,fetchLoad,putLoad,loadSpecification,vehicleTask,vehicleTaskPrepare,vehicleInfo,actionCode,nextActionCode,actionName,lockTime,commonSiteMemory,memoryNeedLockDTO,vehicleContainers,currentCell,ParamType.STORE.toString(),scopeCode);
                if(targetCode == null){
                    //rmsLogService.debug(siteId,"任务[{}]任务动作[{}]获取资源失败!",taskId,actionCode);
                    customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                    return false;
                }
            }
        }
        //处理目标资源
        AppointResource targetResource = appointResourceMap.get(ParamType.TARGET.toString());
        if(targetResource != null){
            String type = ReplaceUtil.getResourceType(targetResource,null,null,null,vehicleTask.getRequestParams(),actualTarget);
            if(type != null && !type.contains(ParamType.LOAD.toString()) && !type.contains(ParamType.STORE.toString())){
                targetCode = getCanUseResource(taskLimiters,paramKey,replaceParams,actualTarget,targetResource,fetchLoad,putLoad,loadSpecification,vehicleTask,vehicleTaskPrepare,vehicleInfo,actionCode,nextActionCode,actionName,lockTime,commonSiteMemory,memoryNeedLockDTO,vehicleContainers,currentCell,ParamType.TARGET.toString(),scopeCode);
                if(targetCode == null){
                    //rmsLogService.debug(siteId,"任务[{}]任务动作[{}]获取资源失败!",taskId,actionCode);
                    customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                    return false;
                }
            }
        }
        return true;
    }

    protected boolean needRunPreAction(CommonSiteMemory commonSiteMemory,String taskId,CustomCheckParam customCheckParam,Map<String,Object> replaceParams,Map<String,Object> requestParams,Map<String,Object> actualTarget){
        if(customCheckParam != null && !CollectionUtils.isEmpty(customCheckParam.getConditions())){
            boolean flag = true;
            for(CustomCondition customCondition : customCheckParam.getConditions()){
                boolean check = checkCustomExpression(commonSiteMemory,taskId,customCondition,replaceParams,requestParams,actualTarget);
                if(!check){
                    flag = false;
                    break;
                }
            }
            return flag;
        }
        return false;
    }

    protected boolean checkCustomExpression(CommonSiteMemory commonSiteMemory,String taskId,CustomCondition customCondition,Map<String,Object> replaceParams,Map<String,Object> requestParams,Map<String,Object> actualTarget){
        String leftParam = customCondition.getKey();
        String rightParam = customCondition.getValue();
        String expression = customCondition.getExpression();
        String parser = customCondition.getParser();
        boolean check = false;
        if(expression != null){
            String left = null;
            String right = null;
            if(leftParam != null && !leftParam.equals("null")){
                if(!leftParam.contains("@")){
                    leftParam = "@"+leftParam;
                }
                List<String> codes = ReplaceUtil.getActionCodes(replaceParams,requestParams,actualTarget,leftParam);
                if(!CollectionUtils.isEmpty(codes)){
                    left = codes.get(0);
                }else if(customCondition.getKey() != null && !customCondition.getKey().contains("@")){
                    left = customCondition.getKey();
                }
            }
            if(rightParam != null && !rightParam.equals("null")){
                if(!rightParam.contains("@")){
                    rightParam = "@"+rightParam;
                }
                List<String> codes = ReplaceUtil.getActionCodes(replaceParams,requestParams,actualTarget,rightParam);
                if(!CollectionUtils.isEmpty(codes)){
                    right = codes.get(0);
                }else if(customCondition.getValue() != null && !customCondition.getValue().contains("@")){
                    right = customCondition.getValue();
                }
            }

            if(left != null){
                check = left.equals(right);
            }else if(right != null){
                check = false;
            }else{
                check = true;
            }

            if(expression.equals("!=")){
                check = !check;
            }else if(expression.equals("==")){

            }else{
                //todo 可能是需要调用方法

            }
        }else if(parser != null){
            check = taskService.checkParser(parser,commonSiteMemory,taskId,actualTarget);
        }
        return check;
    }

    /**
     * 自定义任务节点依赖整理
     * @param appointResourceMap
     * @param vehicleTask
     * @param actionName
     * @param actionCode
     * @param replaceParam
     * @param appointTargetMap
     * @param vehicleTaskPrepare
     * @return
     */
    protected List<String> sortFindResource(Map<String,AppointResource> appointResourceMap,VehicleTask vehicleTask,String actionName,String actionCode,Map<String,Object> replaceParam,Map<String,Object> appointTargetMap,VehicleTaskPrepare vehicleTaskPrepare){
        AppointResource target = appointResourceMap.get(ParamType.TARGET.toString());
        AppointResource load = appointResourceMap.get(ParamType.LOAD.toString());
        AppointResource storage = appointResourceMap.get(ParamType.STORE.toString());
        String targetType = ReplaceUtil.getResourceType(target,null,null,replaceParam,vehicleTask.getRequestParams(),appointTargetMap);
        //先找目标
        if(targetType == null){
            rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]可用资源未提供资源类型!",vehicleTask.getTaskId(),actionCode);
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noTargetResource,MessageConstant.platform_task_failed_noTargetResource,actionCode);
            return null;
        }
        String loadType = null;
        String storageType= null;
        if(load != null){
            loadType = ReplaceUtil.getResourceType(load,null,null,replaceParam,vehicleTask.getRequestParams(),appointTargetMap);
            if(loadType == null){
                rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]载具可用资源未提供资源类型!",vehicleTask.getTaskId(),actionCode);
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noLoadResourceType,MessageConstant.platform_task_failed_noLoadResourceType,actionCode);
                return null;
            }
        }
        if(storage != null){
            storageType = ReplaceUtil.getResourceType(storage,null,null,replaceParam,vehicleTask.getRequestParams(),appointTargetMap);
            if(storageType == null){
                rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]储位可用资源未提供资源类型!",vehicleTask.getTaskId(),actionCode);
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noStorageResourceType,MessageConstant.platform_task_failed_noStorageResourceType,actionCode);
                return null;
            }
        }

        String targetString = ParamType.TARGET.toString();
        String loadString = ParamType.LOAD.toString();
        String storageString = ParamType.STORE.toString();
        List<String> compare = new ArrayList<>();
        Map<String,String> resourceSort = new HashMap<>();
        if(targetType.contains(loadString) || targetType.contains(storageString)){
            if(targetType.contains(loadString)){
                if(load == null){
                    rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]资源未配置载具!",vehicleTask.getTaskId(),actionCode);
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noLoadResource,MessageConstant.platform_task_failed_noLoadResource,actionCode);
                    return null;
                }
                List<String> findTypes = load.getNeedFindTypes();
                if(findTypes == null){
                    findTypes = new ArrayList<>();
                }
                if(!findTypes.contains(targetString)){
                    findTypes.add(targetString);
                }
                load.setNeedFindTypes(findTypes);
                resourceSort.put(targetString,loadString);
            }
            if(targetType.contains(storageString)){
                if(storage == null){
                    rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]资源未配置储位!",vehicleTask.getTaskId(),actionCode);
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noStorageResource,MessageConstant.platform_task_failed_noStorageResource,actionCode);
                    return null;
                }
                List<String> findTypes = storage.getNeedFindTypes();
                if(findTypes == null){
                    findTypes = new ArrayList<>();
                }
                if(!findTypes.contains(targetString)){
                    findTypes.add(targetString);
                }
                storage.setNeedFindTypes(findTypes);
                resourceSort.put(targetString,storageString);
            }

        }
        compare.add(targetString);
        if(loadType != null){
            if(loadType.contains(storageString) || loadType.contains(targetString)){
                if(loadType.contains(storageString)){
                    if(storage == null){
                        rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]资源未配置储位!",vehicleTask.getTaskId(),actionCode);
                        vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noStorageResource,MessageConstant.platform_task_failed_noStorageResource,actionCode);
                        return null;
                    }
                    List<String> findTypes = storage.getNeedFindTypes();
                    if(findTypes == null){
                        findTypes = new ArrayList<>();
                    }
                    if(!findTypes.contains(loadString)){
                        findTypes.add(loadString);
                    }
                    if(!CollectionUtils.isEmpty(load.getNeedFindTypes())){
                        findTypes = Util.listAddDistinct(findTypes,load.getNeedFindTypes());
                    }
                    storage.setNeedFindTypes(findTypes);
                    resourceSort.put(loadString,storageString);
                }
                if(loadType.contains(targetString)){
                    List<String> findTypes = target.getNeedFindTypes();
                    if(findTypes == null){
                        findTypes = new ArrayList<>();
                    }
                    if(!findTypes.contains(loadString)){
                        findTypes.add(loadString);
                    }
                    if(!CollectionUtils.isEmpty(load.getNeedFindTypes())){
                        findTypes = Util.listAddDistinct(findTypes,load.getNeedFindTypes());
                    }
                    target.setNeedFindTypes(findTypes);
                    resourceSort.put(loadString,targetString);
                }

            }else{
                if(!targetType.contains(loadString) && (storageType == null || !storageType.contains(loadString))){
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotKownToLoadOrTarget,MessageConstant.platform_task_failed_canNotKownToLoadOrTarget,actionCode);
                    return null;
                }
            }
            compare.add(loadString);
        }
        if(storageType != null){
            if(storageType.contains(loadString) || storageType.contains(targetString)){
                if(storageType.contains(loadString)){
                    if(load == null){
                        rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]资源未配置载具!",vehicleTask.getTaskId(),actionCode);
                        vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noLoadResource,MessageConstant.platform_task_failed_noLoadResource,actionCode);
                        return null;
                    }
                    List<String> findTypes = load.getNeedFindTypes();
                    if(findTypes == null){
                        findTypes = new ArrayList<>();
                    }
                    if(!findTypes.contains(storageString)){
                        findTypes.add(storageString);
                    }
                    if(!CollectionUtils.isEmpty(storage.getNeedFindTypes())){
                        findTypes = Util.listAddDistinct(findTypes,storage.getNeedFindTypes());
                    }
                    load.setNeedFindTypes(findTypes);
                    resourceSort.put(storageString,loadString);
                }
                if(storageType.contains(targetString)){
                    List<String> findTypes = target.getNeedFindTypes();
                    if(findTypes == null){
                        findTypes = new ArrayList<>();
                    }
                    if(!findTypes.contains(storageString)){
                        findTypes.add(storageString);
                    }
                    if(!CollectionUtils.isEmpty(storage.getNeedFindTypes())){
                        findTypes = Util.listAddDistinct(findTypes,storage.getNeedFindTypes());
                    }
                    target.setNeedFindTypes(findTypes);
                    resourceSort.put(storageString,targetString);
                }

            }else{
                if(!targetType.contains(storageString) && (loadType == null || !loadType.contains(storageString))){
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotKownToStorageOrTarget,MessageConstant.platform_task_failed_canNotKownToStorageOrTarget,actionCode);
                    return null;
                }
            }
            compare.add(storageString);
        }
        //依赖链子
        for(Map.Entry<String,String> sort : resourceSort.entrySet()){
            String key = sort.getKey();
            String value = sort.getValue();
            String valueRely = resourceSort.get(value);
            if(valueRely != null && (valueRely.equals(value) || valueRely.equals(key))){
                //出现依赖死循环
                rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]可用资源时出现依赖死循环!",vehicleTask.getTaskId(),actionCode);
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_endlessLoop,MessageConstant.platform_task_failed_endlessLoop,actionCode);
                return null;
            }

            int valueIndex = compare.indexOf(value);
            int keyIndex = compare.indexOf(key);
            compare.set(keyIndex,value);
            compare.set(valueIndex,key);
            if(valueRely != null){
                valueIndex = compare.indexOf(value);
                int valeRelyIndex = compare.indexOf(valueRely);
                compare.set(valueIndex,valueRely);
                compare.set(valeRelyIndex,value);
            }

        }
        return compare;
    }

    /**
     * 获取可用资源
     * @param vehicleTask
     * @param lockTime
     * @param commonSiteMemory
     * @param memoryNeedLockDTO
     * @return
     */
    protected String getCanUseResource(List<TaskLimiter> taskLimiters,String paramKey,Map<String,Object> replaceParam,Map<String,Object> appointTargetMap,
                                     AppointResource targetResource,CustomLoadParam fetchLoad,CustomLoadParam putLoad,LoadSpecification loadSpecification,VehicleTask vehicleTask,VehicleTaskPrepare vehicleTaskPrepare,VehicleInfo vehicleInfo,
                                     String code,String nextActionCode,String name,Map<String,Boolean> lockTime,CommonSiteMemory commonSiteMemory,
                                     MemoryNeedLockDTO memoryNeedLockDTO,List<CustomLoadParam> containerLoads,SysCell currentCell,String resourceType,String scopeCode){
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
        if(appointTargetMap.get(ParamType.TARGET+"-"+ParamType.CELL) != null){
            String currentLocationId = String.valueOf(appointTargetMap.get(ParamType.TARGET+"-"+ParamType.CELL));
            currentCell = layout.getSysCellMap().get(currentLocationId);
        }
        if(currentCell == null){
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleCellIsNull,MessageConstant.platform_task_failed_useVehicleCellIsNull,code);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            return null;
        }
        String targetCode = null;
        String stepResource = null;
        String stepResourceType = null;
        String stepTargetLocation = null;
        String stepTargetLogic = null;
        String stepTargetAngle = null;
        String stepLoad = null;
        String stepStorage = null;
        if(paramKey != null){
            stepResource = Constant.stepTargetResource+"-"+paramKey;
            stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
            stepTargetLocation = Constant.stepTargetLocation+"-"+paramKey;
            stepTargetLogic = Constant.stepTargetLogic+"-"+paramKey;
            stepTargetAngle = Constant.stepTargetAngle+"-"+paramKey;
            stepLoad = Constant.stepLoad+"-"+paramKey;
            stepStorage = Constant.stepStorage+"-"+paramKey;
        }

        //查看当前节点所要锁的资源锁
        Boolean needLockTarget = null;
        Boolean needLockStore = null;
        Boolean needLockLoad = null;
        if(lockTime != null){
            if(lockTime.get(ParamType.STORE.toString()) != null){
                needLockStore = lockTime.get(ParamType.STORE.toString());
            }
            if(lockTime.get(ParamType.LOAD.toString()) != null){
                needLockLoad = lockTime.get(ParamType.LOAD.toString());
            }
            if(lockTime.get(ParamType.TARGET.toString()) != null){
                needLockTarget = lockTime.get(ParamType.TARGET.toString());
            }

//            if(storeLockMap != null){
//                LockTime storeLock = storeLockMap.get(Constant.LOCK);
//                if(storeLock != null && !LockTime.NO.equals(storeLock) && !LockTime.BeginStepTaskNotLock.equals(storeLock)){
//                    needLockStore = true;
//                }
//            }
//
//            if(targetLockMap != null){
//                LockTime targetLock = targetLockMap.get(Constant.LOCK);
//                if(targetLock != null && !LockTime.NO.equals(targetLock) && !LockTime.BeginStepTaskNotLock.equals(targetLock)){
//                    needLockTarget = true;
//                }
//            }
//
//            if(loadLockMap != null){
//                LockTime loadLock = loadLockMap.get(Constant.LOCK);
//                if(loadLock != null && !LockTime.NO.equals(loadLock) && !LockTime.BeginStepTaskNotLock.equals(loadLock)){
//                    needLockLoad = true;
//                }
//            }
        }

        //查看是否需要寻找load或载具


        //先找target的资源
        //查找当前节点使用的资源类型
        String type = ReplaceUtil.getResourceType(targetResource,null,paramKey,replaceParam,vehicleTask.getRequestParams(),appointTargetMap);
        String modelType = targetResource.getType();

        //查找当前节点使用的资源范围
        List<String> resourceCodes = new ArrayList<>();
        List<String> codes = targetResource.getCode();
        if(CollectionUtils.isEmpty(codes) && paramKey != null){
            String replaceStepResource = "@"+stepResource;
            resourceCodes = ReplaceUtil.getActionCodes(replaceParam,vehicleTask.getRequestParams(),appointTargetMap,replaceStepResource);
        }else{
            for(String paramCode : codes){
                if(paramCode.startsWith("@")){
                    if(paramCode.contains(Constant.nextStepObj)){
                        List<Object> o = new ArrayList<>();
                        o = getOtherStepObj(paramCode,layout,replaceParam,appointTargetMap,commonSiteMemory,vehicleTask,o);
                        String[] keys = paramCode.replaceFirst("@", "").split("\\.");
                        String nextStepObj = keys[0];
                        int i = nextStepObj.indexOf("[");
                        nextStepObj = nextStepObj.substring(0,i);
                        appointTargetMap.put(nextStepObj,o);
                        List<String> paramCodes = ReplaceUtil.getActionCodes(replaceParam,vehicleTask.getRequestParams(),appointTargetMap,paramCode);
                        if(!CollectionUtils.isEmpty(paramCodes)){
                            resourceCodes.addAll(paramCodes);
                        }
                    }else{
                        List<String> paramCodes = ReplaceUtil.getActionCodes(replaceParam,vehicleTask.getRequestParams(),appointTargetMap,paramCode);
                        if(!CollectionUtils.isEmpty(paramCodes)){
                            resourceCodes.addAll(paramCodes);
                        }
                    }
                }else{
                    resourceCodes.add(paramCode);
                }
            }
        }




        //查看当前节点是否有放载具动作


        Map<ParamType,Object> params = null;
        long time = System.currentTimeMillis();
        if(resourceType.equals(ParamType.TARGET.toString())){
            params = getTargetResource(taskLimiters,paramKey,containerLoads,fetchLoad,putLoad,loadSpecification,appointTargetMap,type,resourceCodes,targetResource,currentCell,vehicleInfo,vehicleTask,vehicleTaskPrepare,commonSiteMemory,needLockTarget,needLockStore,needLockLoad,memoryNeedLockDTO,code,nextActionCode,name,stepResource,stepResourceType,stepTargetLocation,stepTargetAngle,stepTargetLogic,replaceParam,appointTargetMap,scopeCode);
            if(!CollectionUtils.isEmpty(params)){
                targetCode = String.valueOf(params.get(ParamType.TARGET));
            }
            rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]小车[{}]查找节点[{}]可用资源耗时:{}",vehicleTask.getTaskId(),vehicleInfo.getVehicleCode(),code,System.currentTimeMillis()-time);
        }else if(resourceType.contains(ParamType.LOAD.toString())){
            //获取pod
            //rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]fetch动作[{}]",vehicleTask.getTaskId(),Util.GSON.toJson(fetchLoad));
            params = getCanUsePod(taskLimiters,resourceCodes,containerLoads,fetchLoad,code,nextActionCode,type,targetResource.getParamType(),currentCell,needLockStore,needLockTarget,needLockLoad,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParam,appointTargetMap,scopeCode,vehicleTaskPrepare);
            rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]小车[{}]查找节点[{}]可用资源耗时:{}",vehicleTask.getTaskId(),vehicleInfo.getVehicleCode(),code,System.currentTimeMillis()-time);
            if(CollectionUtils.isEmpty(params) || params.get(ParamType.TARGET) == null){
                if(CollectionUtils.isEmpty(vehicleTaskPrepare.getFailedReasonKeys())){
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseLoads,MessageConstant.platform_task_failed_noCanUseLoads,code);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                }
                return null;
            }else{
                if(!CollectionUtils.isEmpty(targetResource.getNeedFindTypes()) && targetResource.getNeedFindTypes().contains(ParamType.TARGET.toString())){
                    Load load = (Load)params.get(ParamType.TARGET);
                    if(paramKey == null){
                        stepTargetLocation = code+"_location";
                        stepTargetLogic = code+"_logic";
                        stepResource = code+"_id";
                        stepResourceType = code+"_type";
                        stepTargetAngle = code+"_angle";
                        //appointTargetMap.put(stepLoad,loads);
                    }
                    SysCell cell = layout.getSysCellMap().get(load.getLocationId());
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                    MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,cell);
                    Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                    Integer targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(load.getLocationId(),matrixMap,commonSiteMemory);

                    appointTargetMap.put(stepTargetLocation,cell.getLocationId());
                    appointTargetMap.put(stepTargetLogic,cell.getAreaCode());
                    appointTargetMap.put(stepResource,load.getId());
                    appointTargetMap.put(stepResourceType,ParamType.LOAD.toString());
                    appointTargetMap.put(stepTargetAngle,targetAngle);
                    appointTargetMap.put(ParamType.TARGET+"-"+ParamType.CELL,cell.getLocationId());
                    appointTargetMap.put(Constant.vehicleLogic,cell.getAreaCode());
                    targetCode = load.getId();

                    //rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]节点[{}]获取载具成功,载具[{}]当前点[{}],任务内存[{}]!",vehicleTask.getTaskId(),code,load.getLoadCode(),cell.getId(),appointTargetMap.get(stepTargetLocation));
                }
                //actualTarget.put(customAction.getCode(),appointTarget);
            }
        }else if(resourceType.contains(ParamType.STORE.toString())){
            params = getCanUseStorage(taskLimiters,resourceCodes,type,containerLoads,fetchLoad,putLoad,code,nextActionCode,targetResource,currentCell,needLockStore,needLockTarget,needLockLoad,loadSpecification,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParam,appointTargetMap,scopeCode,vehicleTaskPrepare);
            rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]小车[{}]查找节点[{}]可用资源耗时:{}",vehicleTask.getTaskId(),vehicleInfo.getVehicleCode(),code,System.currentTimeMillis()-time);
            if(CollectionUtils.isEmpty(params) ||  params.get(ParamType.TARGET) == null){
                if(CollectionUtils.isEmpty(vehicleTaskPrepare.getFailedReasonKeys())){
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseStorages,MessageConstant.platform_task_failed_noCanUseStorages,code);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                }
                return null;
            }else{
                if(!CollectionUtils.isEmpty(targetResource.getNeedFindTypes()) && targetResource.getNeedFindTypes().contains(ParamType.TARGET.toString())){
                    Storage storage = (Storage) params.get(ParamType.TARGET);
                    //rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]使用小车[{}}获取资源储位[{}]",vehicleTask.getTaskId(),vehicleInfo.getId(),Util.GSON.toJson(storage));
                    if(paramKey == null){
                        stepTargetLocation = code+"_location";
                        stepTargetLogic = code+"_logic";
                        stepResource = code+"_id";
                        stepResourceType = code+"_type";
                        stepTargetAngle = code+"_angle";
                    }
                    SysCell cell = layout.getSysCellMap().get(storage.getLocationId());
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                    MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,cell);
                    Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                    Integer targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(storage.getLocationId(),matrixMap,commonSiteMemory);

                    appointTargetMap.put(stepTargetLocation,cell.getLocationId());
                    appointTargetMap.put(stepTargetLogic,cell.getAreaCode());
                    appointTargetMap.put(stepResource,storage.getId());
                    appointTargetMap.put(stepResourceType,ParamType.STORE.toString());
                    appointTargetMap.put(stepTargetAngle,targetAngle);
                    appointTargetMap.put(ParamType.TARGET+"-"+ParamType.CELL,cell.getLocationId());
                    appointTargetMap.put(Constant.vehicleLogic,cell.getAreaCode());
                    targetCode = storage.getId();
                }

                //vehicleTask.addLoads(targetCode);
            }
        }
        String actionCode = code;
        if(paramKey == null){
            //前置节点
            String dependStep = code.substring(code.lastIndexOf("-"));
            //appointTargetMap.put(Constant.stepLoad+dependStep,fetchLoads);
            stepLoad = Constant.stepLoad+dependStep;
            stepStorage = Constant.stepStorage+dependStep;
            stepTargetAngle = code+"_angle";
            actionCode = code.substring(0,code.lastIndexOf("-"));
        }

        List<CustomLoadParam> stepLoads = ReplaceUtil.getListValue(appointTargetMap.get(stepLoad));
        List<CustomLoadParam> stepStorages = ReplaceUtil.getListValue(appointTargetMap.get(stepStorage));
        if(fetchLoad != null && fetchLoad.getLoadCode() != null){
            //rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]取货动作[{}]",vehicleTask.getTaskId(),Util.GSON.toJson(fetchLoad));
            fetchLoad.setActionCode(actionCode);
            boolean flag = true;
            int i = 0;
            for(int index = 0;index < stepLoads.size();index++){
                CustomLoadParam loadParam = stepLoads.get(index);
                if(loadParam.getLoadId() != null && loadParam.getLoadId().equals(fetchLoad.getLoadId()) && loadParam.getActionId() != null && loadParam.getActionId().equals(fetchLoad.getActionId()) && loadParam.getActionCode().equals(actionCode)){
                    flag = false;
                    i = index;
                    break;
                }
            }
            if(flag){
                stepLoads.add(fetchLoad);
            }else{
                stepLoads.set(i,fetchLoad);
            }

            appointTargetMap.put(stepLoad,stepLoads);


            String loadId = fetchLoad.getLoadId();
            List<String> fromStorages = fetchLoad.getFrom_storages();
            List<String> storages = new ArrayList<>();
            if(!CollectionUtils.isEmpty(fromStorages)){
                storages.addAll(fromStorages);
                for(CustomLoadParam customLoadParam : stepStorages){
                    if(fromStorages.contains(customLoadParam.getStorageId()) && loadId.equals(customLoadParam.getLoadId())){
                        storages.remove(customLoadParam.getStorageId());
                    }
                }
            }
            if(!CollectionUtils.isEmpty(storages)){
                for(String fromStorage : storages){
                    Storage storage = commonSiteMemory.getStorageById(fromStorage);
                    if(storage != null && storage.getVehicleAngle() != null && appointTargetMap.get(stepTargetAngle) == null){
                        appointTargetMap.put(stepTargetAngle,storage.getVehicleAngle());
                    }
                    CustomLoadParam customLoadParam = new CustomLoadParam();
                    customLoadParam.setStorageId(fromStorage);
                    customLoadParam.setLoadId(loadId);
                    customLoadParam.setLoadCode(fetchLoad.getLoadCode());
                    customLoadParam.setAngle(fetchLoad.getAngle());
                    stepStorages.add(customLoadParam);
                }
            }
            appointTargetMap.put(stepStorage,stepStorages);
        }
//        if(putLoad != null && putLoad.getLoadCode() == null){
//            AlertItem alertItem = new AlertItem();
//            alertItem.setAlertItemType(AlertItemType.SYSTEM);
//            alertItem.setAlertItemLevel(AlertItemLevel.ERROR);
//            alertItem.setAlertCode("putLoadError");
//            alertItem.setAlertNameI18NKey("putLoadError");
//            alertItem.setAlertContentI18NKey("putLoadError");
//            alertItem.setAlertCount("1");
//            alertItem.setLocationId(vehicleInfo.getCurrentLocationId());
//            alertItem.setCreateTime(LocalDateTime.now());
//            Map<String,AlertItem> alertItemMap = new HashMap<>();
//            alertItemMap.put("putLoadError" +"_"+AlertItemLevel.ERROR+"_"+ vehicleInfo.getCurrentLocationId(),alertItem);
//            AlertDetail alertDetail = new AlertDetail();
//            alertDetail.setAlertItemMap(alertItemMap);
//            alertDetail.setVehicleCode(vehicleInfo.getVehicleCode());
//            alertDetail.setTaskId(vehicleTask.getTaskId());
//            String key = vehicleTask.getTaskId();
//
//            //更新小车信息 用于推送页面 感叹号
//            AlertCenter alertCenter = new AlertCenter();
//            Map<String, AlertDetail> alertDetailMap = new HashMap<>();
//            alertDetailMap.put(key, alertDetail);
//            alertCenter.setAlertDetailMap(alertDetailMap);
//            alertCenter.setAlertType(AlertType.TASK_ALERT);
//            alertCenter.setVehicleCode(vehicleInfo.getVehicleCode());
//            alertCenter.setVehicleType(vehicleInfo.getVehicleType());
//            alertCenter.setVehicleModel(vehicleInfo.getVehicleModel());
//            alertCenter.setSiteId(vehicleTask.getSiteId());
//            alertCenter.setTaskId(vehicleTask.getTaskId());
//            alertCenter.setCreateTime(LocalDateTime.now());
//            alertCenter.setUpdateTime(LocalDateTime.now());
//            alertCenter.setCreatedByUser(UserThreadLocalManager.getUserName());
//            alertCenter.setNeedReport(true);
//            if (StringUtils.isEmpty(alertCenter.getId())) {
//                alertCenter.setId(ObjectId.get().toString());
//            }
//            alertCenterService.pushAlertToMonitor(vehicleInfo.getSiteId(),true,alertCenter);
//            rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]put数据丢失,result{},put{},appointTarget{}",vehicleTask.getTaskId(),Util.GSON.toJson(params),Util.GSON.toJson(putLoad),Util.GSON.toJson(appointTargetMap));
//        }
        if(putLoad != null && putLoad.getLoadCode() != null){
            putLoad.setActionCode(actionCode);
            boolean flag = true;
            if(putLoad.getLoadId() == null && vehicleTask.getTaskId().equals(putLoad.getLoadCode())){
                putLoad.setLoadId("@"+Constant.vehicleContainers+"[0].loadId");
                putLoad.setLoadCode("@"+Constant.vehicleContainers+"[0].loadCode");
            }
            for(CustomLoadParam loadParam : stepLoads){
                if(loadParam.getLoadId().equals(putLoad.getLoadId()) && loadParam.getActionId() != null && loadParam.getActionId().equals(putLoad.getActionId()) && loadParam.getActionCode().equals(actionCode)){
                    flag = false;
                    break;
                }
            }
            if(flag){
                stepLoads.add(putLoad);
            }
            appointTargetMap.put(stepLoad,stepLoads);

            List<String> to_storages = putLoad.getTo_storages();
            List<String> storages = new ArrayList<>();
            if(!CollectionUtils.isEmpty(to_storages)){
                storages.addAll(to_storages);
                for(CustomLoadParam customLoadParam : stepStorages){
                    if(customLoadParam.getStorageId() != null && to_storages.contains(customLoadParam.getStorageId())){
                        storages.remove(customLoadParam.getStorageId());
                    }
                }
            }
            if(!CollectionUtils.isEmpty(storages)){
                for(String toStorage : storages){
                    Storage storage = commonSiteMemory.getStorageById(toStorage);
                    if(storage != null && storage.getVehicleAngle() != null && appointTargetMap.get(stepTargetAngle) == null){
                        appointTargetMap.put(stepTargetAngle,storage.getVehicleAngle());
                    }
                    CustomLoadParam customLoadParam = new CustomLoadParam();
                    customLoadParam.setStorageId(toStorage);
                    stepStorages.add(customLoadParam);
                }
            }
            appointTargetMap.put(stepStorage,stepStorages);
        }

        if(fetchLoad == null && putLoad == null){
            //当前步骤既没有取也没有放，但涉及到了载具和储位
            if(resourceType.contains(ParamType.LOAD.toString())){
                Load load = (Load)params.get(ParamType.TARGET);
                if(load != null){
                    //防止重复添加
                    boolean flag = true;
                    for(CustomLoadParam customLoadParam : stepLoads){
                        if(customLoadParam.getLoadId() != null && customLoadParam.getLoadId().equals(load.getId())){
                            flag = false;
                            break;
                        }
                    }
                    if(flag){
                        CustomLoadParam customLoadParam = new CustomLoadParam();
                        customLoadParam.setLoadId(load.getId());
                        customLoadParam.setLoadCode(load.getLoadCode());
                        customLoadParam.setAngle(load.getAngle());
                        stepLoads.add(customLoadParam);
                        appointTargetMap.put(stepLoad,stepLoads);
                    }
                }
            }
            if(resourceType.contains(ParamType.STORE.toString())){
                Storage storage = (Storage) params.get(ParamType.TARGET);
                if(storage != null){
                    boolean flag = true;
                    for(CustomLoadParam customLoadParam : stepStorages){
                        if(customLoadParam.getStorageId() != null && customLoadParam.getStorageId().equals(storage.getId())){
                            flag = false;
                            break;
                        }
                    }
                    if(flag){
                        CustomLoadParam customLoadParam = new CustomLoadParam();
                        customLoadParam.setStorageId(storage.getId());
                        stepStorages.add(customLoadParam);
                        appointTargetMap.put(stepStorage,stepStorages);
                        if(storage != null && storage.getVehicleAngle() != null && appointTargetMap.get(stepTargetAngle) == null){
                            appointTargetMap.put(stepTargetAngle,storage.getVehicleAngle());
                        }
                    }
                }
            }
        }

        if(modelType.startsWith("@")){
            Object value = null;
            if(paramKey != null){
                value = appointTargetMap.get(stepResourceType);
            }else{
                value = appointTargetMap.get(code+"_type");
            }
            appointTargetMap.put(modelType.substring(1),value);
        }
        return targetCode;
    }

    /**
     * 获取目标的资源
     * @param taskLimiters
     * @param paramKey
     * @param containerLoads
     * @param fetchLoad
     * @param putLoad
     * @param appointTargetMap
     * @param type
     * @param resourceCodes
     * @param targetResource
     * @param vehicleInfo
     * @param vehicleTask
     * @param vehicleTaskPrepare
     * @param commonSiteMemory
     * @param needLockTarget
     * @param needLockStore
     * @param needLockLoad
     * @param memoryNeedLockDTO
     * @param code
     * @param nextActionCode
     * @param name
     * @param stepResource
     * @param stepResourceType
     * @param stepTargetLocation
     * @param stepTargetAngle
     * @param replaceParams
     * @param appointTarget
     * @param scopeCode
     * @return
     */
    protected Map<ParamType,Object> getTargetResource(List<TaskLimiter> taskLimiters,String paramKey,List<CustomLoadParam> containerLoads,CustomLoadParam fetchLoad,CustomLoadParam putLoad,LoadSpecification loadSpecification,
                                                    Map<String,Object> appointTargetMap,String type,List<String> resourceCodes,AppointResource targetResource,SysCell currentCell,
                                                    VehicleInfo vehicleInfo,VehicleTask vehicleTask,VehicleTaskPrepare vehicleTaskPrepare,CommonSiteMemory commonSiteMemory,
                                                    Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,MemoryNeedLockDTO memoryNeedLockDTO,
                                                    String code,String nextActionCode,String name,String stepResource,String stepResourceType,String stepTargetLocation,String stepTargetAngle,String stepTargetLogic,
                                                    Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode){

        Map<ParamType,Object> params = new HashMap<>();
        if(type.contains(ParamType.STATION.toString())){
            //获取站点
            params = getStation(taskLimiters,fetchLoad,putLoad,containerLoads,resourceCodes,targetResource,currentCell,vehicleInfo,vehicleTask,commonSiteMemory,needLockTarget,needLockStore,needLockLoad,loadSpecification,memoryNeedLockDTO,code,nextActionCode,type,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,true);
            if(CollectionUtils.isEmpty(params)){
                params = getStation(taskLimiters,fetchLoad,putLoad,containerLoads,resourceCodes,targetResource,currentCell,vehicleInfo,vehicleTask,commonSiteMemory,needLockTarget,needLockStore,needLockLoad,loadSpecification,memoryNeedLockDTO,code,nextActionCode,type,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,false);
            }
            if(CollectionUtils.isEmpty(params)){
                return null;
            }else{
                Station station = (Station)params.get(ParamType.TARGET);
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
                SysCell cell = layout.getSysCellMap().get(station.getStopLocationId());
                if(paramKey != null){
                    appointTargetMap.put(stepResource,station.getCode());
                    appointTargetMap.put(stepResourceType,ParamType.STATION);

                    appointTargetMap.put(stepTargetLocation,cell.getLocationId());
                    appointTargetMap.put(stepTargetLogic,cell.getAreaCode());
                    appointTargetMap.put(stepTargetAngle,station.getVehicleAngle());
                }else{
                    //前置节点
                    appointTargetMap.put(code+"_id",station.getCode());
                    appointTargetMap.put(code+"_type",ParamType.STATION);
                    appointTargetMap.put(code+"_location",cell.getLocationId());
                    appointTargetMap.put(code+"_logic",cell.getAreaCode());
                    appointTargetMap.put(code+"_angle",station.getVehicleAngle());
                }
                appointTargetMap.put(ParamType.TARGET+"-"+ParamType.CELL,cell.getLocationId());
                appointTargetMap.put(Constant.vehicleLogic,cell.getAreaCode());
                memoryNeedLockDTO.setStation(station.getCode());
            }
        }else if(type.contains(ParamType.CHARGER.toString())){
            MapCharger mapCharger = getCharger(containerLoads,taskLimiters,resourceCodes,type,needLockTarget,needLockStore,code,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,scopeCode,vehicleTaskPrepare,false);
            if(mapCharger == null){
                return null;
            }else{
                params.put(ParamType.TARGET,mapCharger);
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
                SysCell cell = layout.getSysCellMap().get(memoryNeedLockDTO.getChargerLocationId());
                if(paramKey != null){
                    appointTargetMap.put(stepResource,mapCharger.getCode());
                    appointTargetMap.put(stepResourceType,ParamType.CHARGER);
                    appointTargetMap.put(stepTargetLocation,memoryNeedLockDTO.getChargerLocationId());
                    appointTargetMap.put(stepTargetLogic,cell.getAreaCode());
                }else{
                    //前置节点
                    appointTargetMap.put(code+"_id",mapCharger.getCode());
                    appointTargetMap.put(code+"_type",ParamType.CHARGER);
                    appointTargetMap.put(code+"_location",memoryNeedLockDTO.getChargerLocationId());
                    appointTargetMap.put(code+"_logicId",cell.getAreaCode());
                }
                appointTargetMap.put(ParamType.TARGET+"-"+ParamType.CELL,memoryNeedLockDTO.getChargerLocationId());
                appointTargetMap.put(Constant.vehicleLogic,cell.getAreaCode());
            }
        }else if(type.contains(ParamType.REST.toString())){
            String targetCode = customTaskDispatcher.getCanUseRestLocation(taskLimiters, paramKey, containerLoads, fetchLoad, putLoad, loadSpecification, appointTargetMap, type, resourceCodes, targetResource, currentCell, vehicleInfo, vehicleTask, vehicleTaskPrepare, commonSiteMemory, needLockTarget, needLockStore, needLockLoad, memoryNeedLockDTO, code, nextActionCode, name, stepResource, stepResourceType, stepTargetLocation, stepTargetAngle, stepTargetLogic, replaceParams, appointTarget, scopeCode);
            if(targetCode == null){
                vehicleTaskPrepare.setFailedReasons(MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOREST,MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOREST);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                return null;
            }else{
                params.put(ParamType.TARGET,targetCode);
            }
        }else{
            ParamType paramType = ParamType.CELL;
            if(type.contains(ParamType.SAFETY.toString())){
                paramType = ParamType.SAFETY;
            }else if(type.contains(ParamType.ROTATE.toString())){
                paramType = ParamType.ROTATE;
            }else if(type.contains(ParamType.TASK_CELL.toString())){
                paramType = ParamType.TASK_CELL;
            }
            params = getParamCellId(taskLimiters,fetchLoad,putLoad,containerLoads,resourceCodes,type,needLockTarget,needLockStore,needLockLoad,loadSpecification,code,nextActionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,replaceParams,appointTarget,paramType,scopeCode,vehicleTaskPrepare);
            if(CollectionUtils.isEmpty(params)){
                return null;
            }else{
                //判断下当前点上有没有储位

                String targetCode = String.valueOf(params.get(ParamType.TARGET));
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
                SysCell cell = layout.getSysCellMap().get(targetCode);
                Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,cell);
                Integer targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(targetCode,matrixMap,commonSiteMemory);
                if(paramKey != null){
                    appointTargetMap.put(stepResource,targetCode);
                    appointTargetMap.put(stepResourceType,paramType);
                    appointTargetMap.put(stepTargetLocation,targetCode);
                    appointTargetMap.put(stepTargetLogic,cell.getAreaCode());
                    appointTargetMap.put(stepTargetAngle,targetAngle);
                    //appointTargetMap.put(stepLoad,loads);
                }else{
                    //前置节点
                    appointTargetMap.put(code+"_id",targetCode);
                    appointTargetMap.put(code+"_type",paramType);
                    appointTargetMap.put(code+"_location",targetCode);
                    appointTargetMap.put(code+"_logic",cell.getAreaCode());
                    appointTargetMap.put(code+"_angle",targetAngle);
                }
                appointTargetMap.put(ParamType.TARGET+"-"+ParamType.CELL,targetCode);
                appointTargetMap.put(Constant.vehicleLogic,cell.getAreaCode());
            }
        }
        return params;
    }

    /**
     * 获取站点
     * @param vehicleTask
     * @param commonSiteMemory
     * @param needLockTarget
     * @param memoryNeedLockDTO
     * @param actionCode
     * @return
     */
    protected Map<ParamType,Object> getStation(List<TaskLimiter> taskLimiters,CustomLoadParam fetchLoad,CustomLoadParam putLoad,List<CustomLoadParam> vehicleStorages,
                                             List<String> codes,AppointResource target,SysCell currentCell,VehicleInfo vehicleInfo,VehicleTask vehicleTask,
                                             CommonSiteMemory commonSiteMemory,Boolean needLockTarget,Boolean needLockStorage,Boolean needLockLoad,LoadSpecification loadSpecification,
                                             MemoryNeedLockDTO memoryNeedLockDTO,String actionCode,String nextActionCode,String modelType,
                                             Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare,boolean needBalance){
        Map<ParamType,Object> stationMap = new HashMap<>();

        Integer siteId = commonSiteMemory.getSiteId();

        String useStation = null;
        String useCode = taskService.getStepResource(commonSiteMemory,vehicleTask,actionCode,appointTarget,ParamType.STATION);
        if(useCode != null){
            if(CollectionUtils.isEmpty(codes)){
                useStation = useCode;
            }else{
                if(modelType.contains(ParamType.GROUP.toString())){
                    List<String> members = commonSiteMemory.getCustomGroupCodes(codes);
                    if(!CollectionUtils.isEmpty(members)){
                        if(members.contains(useCode)){
                            useStation = useCode;
                        }
                    }
                }else if(codes.contains(useCode)){
                    useStation = useCode;
                }
            }
        }
        if(useStation != null){
            Station station = getCanUseStation(Collections.singletonList(useStation),vehicleTask,taskLimiters,commonSiteMemory,needLockTarget,needLockStorage,needLockLoad,loadSpecification,actionCode,nextActionCode,fetchLoad,putLoad,vehicleInfo,vehicleStorages,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
            if(station != null){
                stationMap.put(ParamType.TARGET,station);
                return stationMap;
            }
        }else{
            //获取实际的货架id
            //通过优先级排序进行打分
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
            if(modelType.contains("GROUP")){
                List<ResourceGroup> resourceGroups = new ArrayList<>();
                if(CollectionUtils.isEmpty(codes)){
                    //没有指定组内容
                    //根据小车所在组查找站点组
                    //根据小车类型所在组查找站点组
                    //根据载具所在组查找站点组
                    //根据载具类型查找站点组
                    List<ResourceGroup> groups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleInfo.getId(),ParamType.STATION.toString());
                    if(!CollectionUtils.isEmpty(groups)){
                        resourceGroups.addAll(groups);
                    }
                    groups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE+"_"+ParamType.TYPE,vehicleInfo.getVehicleType(),ParamType.STATION.toString());
                    if(!CollectionUtils.isEmpty(groups)){
                        resourceGroups.addAll(groups);
                    }
                    List<String> loads = memoryNeedLockDTO.getLoads();
                    if(!CollectionUtils.isEmpty(loads)){
                        List<String> loadModels = new ArrayList<>();
                        for(String loadCode : loads){
                            String loadId = Util.createId(siteId,memoryNeedLockDTO.getLoadType(),loadCode);
                            Load load = commonSiteMemory.getLoadById(loadId);
                            if(load != null){
                                groups = commonSiteMemory.getBindResourceGroups(ParamType.LOAD.toString(),Util.createId(siteId,memoryNeedLockDTO.getLoadType(),loadId),ParamType.STATION.toString());
                                if(!CollectionUtils.isEmpty(groups)){
                                    resourceGroups.addAll(groups);
                                }
                                if(!loadModels.contains(load.getLoadSpecificationCode())){
                                    loadModels.add(load.getLoadSpecificationCode());
                                    groups = commonSiteMemory.getBindResourceGroups(ParamType.LOAD+"_"+Constant.MODEL,load.getLoadSpecificationCode(),ParamType.STORE.toString());
                                    if(!CollectionUtils.isEmpty(groups)){
                                        resourceGroups.addAll(groups);
                                    }
                                }
                            }
                        }
                        groups = commonSiteMemory.getBindResourceGroups(ParamType.LOAD+"_"+ParamType.TYPE,memoryNeedLockDTO.getLoadType(),ParamType.STATION.toString());
                        resourceGroups.addAll(groups);
                    }
                }else{
                    List<ResourceGroup> customGroups = commonSiteMemory.getCustomGroups(codes);
                    if(!CollectionUtils.isEmpty(customGroups)){
                        resourceGroups.addAll(customGroups);
                    }
                }
                if(!CollectionUtils.isEmpty(resourceGroups)){
                    for(ResourceGroup resourceGroup : resourceGroups){
                        TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,resourceGroup.getCode(),modelType,vehicleTask,commonSiteMemory,false,needBalance);
                        if(taskLimiter != null){
                            continue;
                        }
                        List<ResourceScore> stationScore = customTaskDispatcher.computeScore(target.getParamType(),resourceGroup.getMembers(),ParamType.STATION,vehicleType,commonSiteMemory,currentCell,vehicleStorages,vehicleInfo,scopeCode,vehicleTask,vehicleTaskPrepare,actionCode,false, resourceGroup.getSortType());
                        List<String> stations = stationScore.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                        Station station = getCanUseStation(stations,vehicleTask,taskLimiters,commonSiteMemory,needLockTarget,needLockStorage,needLockLoad,loadSpecification,actionCode,nextActionCode,fetchLoad,putLoad,vehicleInfo,vehicleStorages,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                        if(station != null){
                            stationMap.put(ParamType.TARGET,station);
                            stationMap.put(ParamType.GROUP,resourceGroup);
                            return stationMap;
                        }
                    }
                }
            }else if(!CollectionUtils.isEmpty(codes)){
                Station station = getCanUseStation(codes,vehicleTask,taskLimiters,commonSiteMemory,needLockTarget,needLockStorage,needLockLoad,loadSpecification,actionCode,nextActionCode,fetchLoad,putLoad,vehicleInfo,vehicleStorages,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                if(station != null){
                    stationMap.put(ParamType.TARGET,station);
                    return stationMap;
                }
            }else{
                //未指定任何的充电桩组或充电桩
                //优先使用当前区域的
                if(!ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode())){
                    LogicMap logicMap = layout.getAreaList().get(currentCell.getAreaCode());
                    if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getStationList())){
                        List<ResourceScore> scores = customTaskDispatcher.computeScore(null,logicMap.getStationList().stream().map(Station::getCode).collect(Collectors.toList()),ParamType.STATION,vehicleType,commonSiteMemory,currentCell,null,vehicleInfo,scopeCode,vehicleTask,vehicleTaskPrepare,actionCode,false,logicMap.getStationSortType());
                        List<String> stations = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                        Station station = getCanUseStation(stations,vehicleTask,taskLimiters,commonSiteMemory,needLockTarget,needLockStorage,needLockLoad,loadSpecification,actionCode,nextActionCode,fetchLoad,putLoad,vehicleInfo,vehicleStorages,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                        if(station != null){
                            stationMap.put(ParamType.TARGET,station);
                            return stationMap;
                        }
                    }
                }

                for(LogicMap logicMap : layout.getAreaList().values()){
                    if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getStationList())){
                        List<ResourceScore> scores = customTaskDispatcher.computeScore(null,logicMap.getStationList().stream().map(Station::getCode).collect(Collectors.toList()),ParamType.STATION,vehicleType,commonSiteMemory,currentCell,null,vehicleInfo,scopeCode,vehicleTask,vehicleTaskPrepare,actionCode,false,logicMap.getStationSortType());
                        List<String> stations = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                        Station station = getCanUseStation(stations,vehicleTask,taskLimiters,commonSiteMemory,needLockTarget,needLockStorage,needLockLoad,loadSpecification,actionCode,nextActionCode,fetchLoad,putLoad,vehicleInfo,vehicleStorages,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                        if(station != null){
                            stationMap.put(ParamType.TARGET,station);
                            return stationMap;
                        }
                    }
                }
            }
        }

        return null;
    }

    public Station getCanUseStation(List<String> stations,VehicleTask vehicleTask,List<TaskLimiter> taskLimiters,CommonSiteMemory commonSiteMemory,
                                    Boolean needLockTarget,Boolean needLockStorage,Boolean needLockLoad,LoadSpecification loadSpecification,
                                    String actionCode,String nextActionCode,CustomLoadParam fetchLoad,CustomLoadParam putLoad,VehicleInfo vehicleInfo,List<CustomLoadParam> vehicleStorages,
                                    MemoryNeedLockDTO memoryNeedLockDTO,Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare,SysCell currentCell,boolean needBalance){
        String taskId = vehicleTask.getTaskId();
        Integer siteId = vehicleTask.getSiteId();
        Station station = null;
        int count = 0;
        CustomTask executeCustomTask = commonSiteMemory.getVehicleCustomTask(taskId);
        CustomLimit customLimit = executeCustomTask.getCustomStart().getCustomLimit();
        boolean useSameLogicResource = formTemplateService.getParamValue(siteId, "All", "useSameLogicResource", true);
        if (null != customLimit && null != customLimit.getUseMultipleLogic() && customLimit.getUseMultipleLogic()) {
            useSameLogicResource = false;
        }
        String vehicleAreaCode = currentCell.getAreaCode();
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        for(String stationCode:stations){
            Station workStation = MatrixMapUtil.getStationByStationCode(layout,stationCode);
            if(workStation == null || workStation.getStopLocationId() == null){
                //rmsLogService.trace(siteId,"任务[{}]节点[{}]无法使用站点[{}]，当前站点不存在或停止点不存在!",taskId,actionCode,stationCode);
                vehicleTaskPrepare.setFailedReasons(stationCode,MessageConstant.platform_task_failed_stationOrStopLocationNotFound,actionCode,stationCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            if(!Status.START.equals(workStation.getStationStatus())){
                vehicleTaskPrepare.setFailedReasons(stationCode,MessageConstant.platform_task_failed_stationIsNotStart,actionCode,stationCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            TaskLimiter limiter = taskLimiterService.taskIsLimit(taskLimiters,stationCode,ParamType.STATION.toString(),vehicleTask,commonSiteMemory,false, needBalance);
            if(limiter != null){
                //rmsLogService.trace(siteId,"任务[{}]节点[{}]无法使用站点[{}]，当前站点被限制[{}]!",taskId,actionCode,stationCode,Util.GSON.toJson(limiter));
                vehicleTaskPrepare.setFailedReasons(stationCode,MessageConstant.platform_task_failed_stationIsLimit,actionCode,stationCode,Util.GSON.toJson(limiter));
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            String locationId = workStation.getStopLocationId();
            SysCell cell = layout.getSysCellMap().get(locationId);
            if(cell == null || cell.getCellMap() == null){
                vehicleTaskPrepare.setFailedReasons(stationCode,MessageConstant.platform_task_failed_stationOrStopLocationNotFound,actionCode,stationCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,cell);
            if(matrixMap == null){
                vehicleTaskPrepare.setFailedReasons(stationCode,MessageConstant.platform_task_failed_stationOrStopLocationNotFound,actionCode,stationCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }

            Cell stationCell = cell.getCellMap().get(matrixMap.getId());
            if(stationCell == null){
                vehicleTaskPrepare.setFailedReasons(stationCode,MessageConstant.platform_task_failed_stationOrStopLocationNotFound,actionCode,stationCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }

            if(useSameLogicResource && !ParamType.ELEVATOR.toString().equals(cell.getAreaCode()) && !ParamType.ELEVATOR.toString().equals(vehicleAreaCode) && !cell.getAreaCode().equals(vehicleAreaCode)){
                vehicleTaskPrepare.setFailedReasons(stationCode,MessageConstant.platform_task_failed_logicIsNotSame,actionCode,stationCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            boolean flag = true;
            if(needLockTarget != null && needLockTarget){
                Integer targetAngle = vehicleInfo.getDirection();
                boolean lockTargetArea = formTemplateService.getParamValue(siteId,"All","lockTargetMethod",true);
                if(lockTargetArea){
                    targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(locationId,matrixMap,commonSiteMemory);
                }
                ResultDTO<List<LockCell>> resultDTO = targetLocationLockService.canLockTargetCellUsingTask(stationCell,taskId,targetAngle,vehicleInfo);
                flag = "0".equals(resultDTO.getCode());
            }
            if(flag){
                if(putLoad != null || fetchLoad != null){
                    String useCell = customTaskDispatcher.getTaskCanUseLocation(taskLimiters,fetchLoad,putLoad,vehicleStorages,Arrays.asList(locationId),ParamType.CELL.toString(),needLockTarget,needLockStorage,needLockLoad,loadSpecification,actionCode,nextActionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell.getLocationId(),memoryNeedLockDTO,replaceParams,appointTarget,ParamType.CELL,scopeCode,vehicleTaskPrepare);
                    if (useCell == null){
                        if(needLockTarget != null && needLockTarget){
                            targetLocationLockService.unlockTargetLocationLockedByTask(siteId,taskId,locationId);
                        }
                        //rmsLogService.trace(siteId,"任务[{}]节点[{}]无法使用站点[{}]，当前站点需要取放但未能使用点位!",taskId,actionCode,stationCode);
                        continue;
                    }
                }
                if(needLockTarget != null && needLockTarget){
                    memoryNeedLockDTO.addTargetCellId(actionCode,locationId);
                }
                station = workStation;
                break;

            }
        }
        //rmsLogService.trace(siteId,"自定义任务[{}]站点选择[{}],当前站点任务数量[{}],锁格时机[{}]",taskId,station,count,needLockTarget);
        return station;
    }

    /**
     * 获取可用充电桩
     * @param needLockTarget
     * @param needLockStore
     * @param actionCode
     * @param commonSiteMemory
     * @param vehicleTask
     * @param vehicleInfo
     * @param currentCell
     * @param memoryNeedLockDTO
     * @return
     */
    private MapCharger getCharger(List<CustomLoadParam> containers,List<TaskLimiter> taskLimiters,List<String> codes,String type,Boolean needLockTarget,Boolean needLockStore,String actionCode,CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,VehicleInfo vehicleInfo,SysCell currentCell,MemoryNeedLockDTO memoryNeedLockDTO,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare,boolean needBalance) {

        Integer siteId = commonSiteMemory.getSiteId();
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicle.getVehicleType());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);

        if(type.contains("GROUP")){
            List<ResourceGroup> resourceGroups = new ArrayList<>();
            if(CollectionUtils.isEmpty(codes)){
                //没有指定组内容
                //根据小车所在组查找充电组
                //根据小车类型所在组查找充电组
                List<ResourceGroup> groups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleInfo.getId(),ParamType.CHARGER.toString());
                if(!CollectionUtils.isEmpty(groups)){
                    resourceGroups.addAll(groups);
                }
                groups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE+"_"+ParamType.TYPE,vehicleInfo.getVehicleType(),ParamType.CHARGER.toString());
                if(!CollectionUtils.isEmpty(groups)){
                    resourceGroups.addAll(groups);
                }
            }else{
                List<ResourceGroup> customGroups = commonSiteMemory.getCustomGroups(codes);
                if(!CollectionUtils.isEmpty(customGroups)){
                    resourceGroups.addAll(customGroups);
                }
            }
            if(!CollectionUtils.isEmpty(resourceGroups)){
                for(ResourceGroup resourceGroup : resourceGroups){
                    TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,resourceGroup.getCode(),type,vehicleTask,commonSiteMemory,false,needBalance);
                    if(taskLimiter != null){
                        continue;
                    }
                    List<ResourceScore> scores = customTaskDispatcher.computeScore(null,resourceGroup.getMembers(),ParamType.CHARGER,vehicleType,commonSiteMemory,currentCell,null,vehicleInfo,scopeCode,vehicleTask,vehicleTaskPrepare,actionCode,false,resourceGroup.getSortType());
                    List<String> chargers = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                    MapCharger mapCharger = getCanUseCharger(chargers,layout,siteId,vehicleModel,vehicle,containers,taskLimiters,needLockTarget,actionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,scopeCode,vehicleTaskPrepare,needBalance);
                    if(mapCharger != null){
                        return mapCharger;
                    }
                }
            }
        }else if(!CollectionUtils.isEmpty(codes)){
            return getCanUseCharger(codes,layout,siteId,vehicleModel,vehicle,containers,taskLimiters,needLockTarget,actionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,scopeCode,vehicleTaskPrepare,needBalance);
        }else{
            //未指定任何的充电桩组或充电桩
            //优先使用当前区域的
            if(!ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode())){
                LogicMap logicMap = layout.getAreaList().get(currentCell.getAreaCode());
                if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getChargerList())){
                    List<ResourceScore> scores = customTaskDispatcher.computeScore(null,logicMap.getChargerList().stream().map(MapCharger::getCode).collect(Collectors.toList()),ParamType.CHARGER,vehicleType,commonSiteMemory,currentCell,null,vehicleInfo,scopeCode,vehicleTask,vehicleTaskPrepare,actionCode,false,logicMap.getChargerSortType());
                    List<String> chargers = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                    MapCharger mapCharger = getCanUseCharger(chargers,layout,siteId,vehicleModel,vehicle,containers,taskLimiters,needLockTarget,actionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,scopeCode,vehicleTaskPrepare,needBalance);
                    if(mapCharger != null){
                        return mapCharger;
                    }
                }
            }

            for(LogicMap logicMap : layout.getAreaList().values()){
                if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getChargerList())){
                    List<ResourceScore> scores = customTaskDispatcher.computeScore(null,logicMap.getChargerList().stream().map(MapCharger::getCode).collect(Collectors.toList()),ParamType.CHARGER,vehicleType,commonSiteMemory,currentCell,null,vehicleInfo,scopeCode,vehicleTask,vehicleTaskPrepare,actionCode,false,logicMap.getChargerSortType());
                    List<String> chargers = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                    MapCharger mapCharger = getCanUseCharger(chargers,layout,siteId,vehicleModel,vehicle,containers,taskLimiters,needLockTarget,actionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,scopeCode,vehicleTaskPrepare,needBalance);
                    if(mapCharger != null){
                        return mapCharger;
                    }
                }
            }
        }
        //将已有的进行距离排序

        return null;
    }

    private MapCharger getCanUseCharger(List<String> chargers,Layout layout,Integer siteId,VehicleModel vehicleModel,Vehicle vehicle,List<CustomLoadParam> containers,List<TaskLimiter> taskLimiters,Boolean needLockTarget,String actionCode,CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,VehicleInfo vehicleInfo,SysCell currentCell,MemoryNeedLockDTO memoryNeedLockDTO,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare,boolean needBalance){
        if(!CollectionUtils.isEmpty(chargers)){
            boolean useSameLogicResource = formTemplateService.getParamValue(siteId, "All", "useSameLogicResource", true);
            String vehicleAreaCode = currentCell.getAreaCode();
            boolean isSimulator = vehicle.getIsSimulator() != null && vehicle.getIsSimulator();

            for (String chargerCode : chargers) {
                MapCharger mapCharger = MatrixMapUtil.getMapCharger(layout,chargerCode);
                if(mapCharger == null){
                    rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}]，地图充电桩不存在",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),chargerCode);
                    continue;
                }
                ChargerVO chargerVO = chargerService.getCharger(siteId,chargerCode);
                if(isSimulator && chargerVO != null){
                    rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}]，虚拟小车不能使用真实充电桩",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId());
                    continue;
                }
                if(!isSimulator && chargerVO == null){
                    rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}]，虚拟小车不能使用真实充电桩",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId());
                    continue;
                }

                TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,mapCharger.getCode(),ParamType.CHARGER.toString(),vehicleTask,commonSiteMemory,false,needBalance);
                if(taskLimiter != null){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}]，充电桩被限流[{}]",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),mapCharger.getCode(),Util.GSON.toJson(taskLimiter));
                    vehicleTaskPrepare.setFailedReasons(mapCharger.getCode(),MessageConstant.platform_task_failed_chargerIsLimit,actionCode,mapCharger.getCode(),Util.GSON.toJson(taskLimiter));
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                String chargerId = null;
                if(chargerVO != null){
                    chargerId = chargerVO.getChargerId();
                }
                for(ChargerCell chargerCell : mapCharger.getChargingCells()){
                    String locationId = chargerCell.getLocationId();
                    SysCell c = layout.getSysCellMap().get(locationId);
                    //String storageCode = Util.createId(commonSiteMemory.getSiteId(), ParamType.GROUND,cell);
                    if(c == null || c.getCellMap() == null){
                        vehicleTaskPrepare.setFailedReasons(locationId,MessageConstant.platform_task_failed_chargerTargetCanNotLock,actionCode,locationId);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,c);
                    if(matrixMap == null){
                        vehicleTaskPrepare.setFailedReasons(locationId,MessageConstant.platform_task_failed_chargerTargetCanNotLock,actionCode,locationId);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }

                    Cell cell = c.getCellMap().get(matrixMap.getId());
                    if(cell == null){
                        vehicleTaskPrepare.setFailedReasons(locationId,MessageConstant.platform_task_failed_chargerTargetCanNotLock,actionCode,locationId);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    if(useSameLogicResource && !ParamType.ELEVATOR.toString().equals(c.getAreaCode()) && !ParamType.ELEVATOR.toString().equals(vehicleAreaCode) && !c.getAreaCode().equals(vehicleAreaCode)){
                        vehicleTaskPrepare.setFailedReasons(mapCharger.getCode(),MessageConstant.platform_task_failed_logicIsNotSame,actionCode,mapCharger.getCode());
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    boolean canUseCharger = true;

                    if (needLockTarget) {
                        Integer targetAngle = vehicleInfo.getDirection();
                        boolean lockTargetArea = formTemplateService.getParamValue(siteId,"All","lockTargetMethod",true);
                        if(lockTargetArea){
                            targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(locationId,matrixMap,commonSiteMemory);
                        }
                        ResultDTO<List<LockCell>> resultDTO = targetLocationLockService.canLockTargetCellUsingTask(cell, vehicleTask.getTaskId(), targetAngle, vehicleInfo);
                        if(!"0".equals(resultDTO.getCode())){
                            //rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}]，充电桩点位[{}]未能锁中",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),mapCharger.getCode(),c.getLocationId());
                            vehicleTaskPrepare.setFailedReasons(mapCharger.getCode(),MessageConstant.platform_task_failed_chargerTargetCanNotLock,actionCode,mapCharger.getCode(),c.getLocationId(),Util.GSON.toJson(resultDTO.getData()));
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            canUseCharger = false;
                        }
                    }
                    if (canUseCharger) {
                        boolean flag = commonSiteMemory.lockCharger(vehicleTask.getTaskId(),chargerId,mapCharger.getCode(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}],充电桩未能锁中",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),mapCharger.getCode());
                        rmsLogService.info(siteId, "锁充电桩:{},vehicleCode:{},[{}]", chargerId, vehicleInfo.getVehicleCode(),flag);
                        if(!flag){
                            vehicleTaskPrepare.setFailedReasons(mapCharger.getCode(),MessageConstant.platform_task_failed_canNotLockCharger,actionCode,mapCharger.getCode());
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            canUseCharger = false;
                        }
                    }
                    if (canUseCharger && CollectionUtils.isEmpty(chargerCell.getSupportTypes())){
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}]，充电桩未填写支持的小车类型",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),mapCharger.getCode(),c.getLocationId());
                        vehicleTaskPrepare.setFailedReasons(mapCharger.getCode(),MessageConstant.platform_task_failed_chargerNoSupportType,actionCode,mapCharger.getCode());
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        canUseCharger = false;
                    }
                    List<SupportType> supportTypes = chargerCell.getSupportTypes();
                    long count = supportTypes.stream().filter(supportType -> supportType.getVehicleType() != null && supportType.getVehicleType().equals(vehicleInfo.getVehicleType()) && (supportType.getVehicleModels() == null || supportType.getVehicleModels().contains(vehicleInfo.getVehicleModel()))).count();
                    if (canUseCharger && count <= 0){
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}]，充电桩不支持当前小车",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),mapCharger.getCode(),c.getLocationId());
                        vehicleTaskPrepare.setFailedReasons(mapCharger.getCode(),MessageConstant.platform_task_failed_chargerNotSupportVehicleType,actionCode,mapCharger.getCode());
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        canUseCharger = false;
                    }
                    //尝试计算到充电桩点的路径,计算出路径则尝试进行绑定
                    if(canUseCharger){
                        AStarPathDTO aStarPathDTO = null;
                        try {

                            if(scopeCode != null){
                                if(scopeCode.contains("-")){
                                    scopeCode = scopeCode.split("-")[1];
                                }
                            }
                            scopeCode = matrixMapService.getScopeCode(vehicleTask.getSiteId(),scopeCode,vehicleInfo,matrixMap.getId());

                            if (taskService.checkVehicleIsEmpty(containers)) {
                                AStarShortestPath starShortestPath = pathService.getEmptyAStarShortestPath(matrixMap, vehicleInfo, vehicleInfo.getDirection(), vehicleTask.getTaskId(),currentCell.getLocationId(), locationId, scopeCode, null, true, null);
                                aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), locationId, starShortestPath, vehicleTask.getTaskId(), vehicle.getVehicleCode(), null, vehicleInfo, null, true, vehicleInfo.getDirection(), null);
                                if(null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())){
                                    starShortestPath = pathService.getEmptyAStarShortestPath(matrixMap, vehicleInfo, vehicleInfo.getDirection(), vehicleTask.getTaskId(),currentCell.getLocationId(), locationId, scopeCode, null, false, null);
                                    aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), locationId, starShortestPath, vehicleTask.getTaskId(), vehicle.getVehicleCode(), null, vehicleInfo, null, false, vehicleInfo.getDirection(), null);
                                }
                            } else {
                                AStarShortestPath starShortestPath = pathService.getHeavyAStarShortestPath(matrixMap,scopeCode,currentCell.getLocationId(), locationId,vehicleInfo,vehicleInfo.getDirection(),vehicleTask.getTaskId(),null,true, null);
                                aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), locationId, starShortestPath, vehicleTask.getTaskId(), vehicle.getVehicleCode(), null, vehicleInfo, null, true, vehicleInfo.getDirection(), null);
                                if(null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())){
                                    starShortestPath = pathService.getHeavyAStarShortestPath(matrixMap,scopeCode,currentCell.getLocationId(), locationId,vehicleInfo,vehicleInfo.getDirection(),vehicleTask.getTaskId(),null,false, null);
                                    aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), locationId, starShortestPath, vehicleTask.getTaskId(), vehicle.getVehicleCode(), null, vehicleInfo, null, false, vehicleInfo.getDirection(), null);
                                }
                            }

                        } catch (Exception e) {
                            rmsLogService.error(siteId, e, "Vehicle:[{}]build path to chargerPoint:[{}] error,message[{}]", vehicleInfo.getId(), cell, Util.getExceptionInfo(e));
                        }
                        if(null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())){
                            //不能计算出路径则不能使用改充电桩
                            canUseCharger = false;
                            //rmsLogService.trace(siteId,"小车[{}]任务[{}]未能使用充电桩[{}]，小车当前无路径到达充电桩",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),mapCharger.getCode(),c.getLocationId());
                            vehicleTaskPrepare.setFailedReasons(mapCharger.getCode(),MessageConstant.platform_task_failed_noPathToCharger,actionCode,mapCharger.getCode());
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        }
                    }
                    if(canUseCharger){
                        rmsLogService.trace(siteId, "当前小车[{}]锁定充电桩[{}]", vehicleInfo.getId(), mapCharger.getCode());
                        if(needLockTarget){
                            memoryNeedLockDTO.addTargetCellId(actionCode,locationId);
                        }
                        memoryNeedLockDTO.setChargerCode(mapCharger.getCode());
                        memoryNeedLockDTO.setChargerLocationId(locationId);
                        if(chargerVO != null){
                            memoryNeedLockDTO.setChargerId(chargerVO.getChargerId());
                        }
                        return mapCharger;
                    }else{
                        if(needLockTarget){
                            //解除当前节点锁的目标点锁
                            if(memoryNeedLockDTO.getTargetLocations() != null && !memoryNeedLockDTO.getTargetLocations().contains(locationId)){
                                targetLocationLockService.unlockTargetLocationLockedByTask(siteId,vehicleTask.getTaskId(),locationId);
                            }
                        }
                        commonSiteMemoryService.unlockCharger(mapCharger.getCode(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel(),commonSiteMemory);
                    }

                }
            }
        }else{
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseCharger,MessageConstant.platform_task_failed_noCanUseCharger,actionCode);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
        }
        return null;
    }

    /**
     * 指定小车所有可以休息的点位，如果小车当前点位已经是可休息的，也会一起返回
     *
     * @param vehicleTask
     * @return
     */
    private Map<ParamType,Object> getParamCellId(List<TaskLimiter> taskLimiters,CustomLoadParam fetchLoad,CustomLoadParam putLoad,List<CustomLoadParam> containerLoads,
                                                 List<String> codes,String type,
                                                 Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,LoadSpecification loadSpecification,
                                                 String actionCode,String nextActionCode,CommonSiteMemory commonSiteMemory,
                                                 VehicleTask vehicleTask,VehicleInfo vehicleInfo,SysCell currentCell,MemoryNeedLockDTO memoryNeedLockDTO,
                                                 Map<String,Object> replaceParams,Map<String,Object> appointTarget,ParamType paramType,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare) {

        Map<ParamType,Object> restMap = new HashMap<>();
        String restCell = customTaskDispatcher.getTaskCanUseLocation(taskLimiters, fetchLoad, putLoad, containerLoads, codes, type, needLockTarget, needLockStore, needLockLoad, loadSpecification, actionCode, nextActionCode, commonSiteMemory, vehicleTask, vehicleInfo, currentCell.getLocationId(), memoryNeedLockDTO, replaceParams, appointTarget, paramType, scopeCode, vehicleTaskPrepare);
        if(restCell != null){
            restMap.put(ParamType.TARGET,restCell);
        }
        return restMap;
    }

    //获取可以使用的pod
    protected Map<ParamType,Object> getCanUsePod(List<TaskLimiter> taskLimiters,List<String> codes,List<CustomLoadParam> vehicleContainers,CustomLoadParam fetchLoad,
                                               String actionCode,String nextActionCode,String type,String paramType,SysCell currentCell,
                                               Boolean needLockStore,Boolean needLockTarget,Boolean needLockLoad,
                                               CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,VehicleInfo vehicleInfo,
                                               MemoryNeedLockDTO memoryNeedLockDTO,
                                               Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare){
        Map<ParamType,Object> loadMap = new HashMap<>();
        Load load = customTaskDispatcher.getTaskCanUseLoad(taskLimiters, codes, vehicleContainers, fetchLoad, actionCode, nextActionCode, type, paramType, currentCell.getLocationId(), needLockStore, needLockTarget, needLockLoad, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare);
        if(load != null){
            loadMap.put(ParamType.TARGET,load);
        }
        return loadMap;

    }

    //获取可以使用的储位
    protected Map<ParamType,Object> getCanUseStorage(List<TaskLimiter> taskLimiters, List<String> codes, String modelType, List<CustomLoadParam> vehicleContainers, CustomLoadParam fetchLoad, CustomLoadParam putLoad, String actionCode, String nextActionCode, AppointResource target, SysCell currentCell, Boolean needLockStore, Boolean needLockTarget, Boolean needLockLoad, LoadSpecification loadSpecification, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo, MemoryNeedLockDTO memoryNeedLockDTO, Map<String,Object> replaceParams, Map<String,Object> appointTarget, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare){
        Map<ParamType,Object> storageMap = new HashMap<>();
        Storage storage = customTaskDispatcher.getTaskCanUseStorage(taskLimiters, codes, modelType, vehicleContainers, fetchLoad, putLoad, actionCode, nextActionCode, target, currentCell.getLocationId(), needLockStore, needLockTarget, needLockLoad, loadSpecification, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare);
        if(storage != null){
            storageMap.put(ParamType.TARGET,storage);
        }
        return storageMap;
    }

    protected List<Object> getOtherStepObj(String paramCode,Layout layout,Map<String,Object> replaceParam,Map<String,Object> appointTargetMap,CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,List<Object> otherObj){
        //获取其余节点目标对象
        String[] keys = paramCode.replaceFirst("@", "").split("\\.");
        String nextStepObj = keys[0];
        int i = nextStepObj.lastIndexOf("-");
        String nextParamKey = null;
        if(nextStepObj.contains("[")){
            int j = nextStepObj.lastIndexOf("[");
            nextParamKey = nextStepObj.substring(i+1,j);
        }else{
            nextParamKey = nextStepObj.substring(i+1);
        }
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
        Map<String,CustomAction> customActionMap = customTask.getCustomActions();
        CustomAction customAction = null;
        for(CustomAction action : customActionMap.values()){
            if(action.getStep().equals(nextParamKey)){
                customAction = action;
            }
        }
        if(customAction != null){
            Map<String,AppointResource> appointResourceMap = customAction.getTargetAction().getTarget();
            for(AppointResource appointResource : appointResourceMap.values()){
                if(!appointResource.getType().contains("FROM") && appointResource.getCode() != null){
                    String type = ReplaceUtil.getResourceType(appointResource,null,nextParamKey,replaceParam,vehicleTask.getRequestParams(),appointTargetMap);
                    for(String code : appointResource.getCode()){
                        if(code.startsWith("@")){
                            if(code.contains(Constant.nextStepObj)){
                                getOtherStepObj(code,layout,replaceParam,appointTargetMap,commonSiteMemory,vehicleTask,otherObj);
                            }else{
                                List<String> paramCodes = ReplaceUtil.getActionCodes(replaceParam,vehicleTask.getRequestParams(),appointTargetMap,code);
                                if(!CollectionUtils.isEmpty(paramCodes)){
                                    for(String result : paramCodes){
                                        Object o = getOtherObj(type,result,appointResource.getParamType(),layout,commonSiteMemory);
                                        if(o != null){
                                            otherObj.add(o);
                                        }

                                    }
                                }
                            }
                        }else{
                            Object o = getOtherObj(type,code,appointResource.getParamType(),layout,commonSiteMemory);
                            if(o != null){
                                otherObj.add(o);
                            }
                        }
                    }
                }
            }
        }
        return otherObj;
    }

    protected Object getOtherObj(String type,String code,String paramType,Layout layout,CommonSiteMemory commonSiteMemory){
        if(type.contains(ParamType.GROUP.toString())){
            return commonSiteMemory.getCustomGroup(code);
        }else{
            if(ParamType.LOAD.toString().equals(type)){
                String loadUniqueId = null;
                if(paramType != null && !code.contains(paramType)){
                    loadUniqueId = Util.createId(commonSiteMemory.getSiteId(),paramType,code);
                }else{
                    loadUniqueId = code;
                }
                return commonSiteMemory.getLoadMap().get(loadUniqueId);

            }else if(ParamType.STORE.toString().equals(type)){
                String storageUniqueId = null;
                if(paramType != null && !code.contains(paramType)){
                    storageUniqueId = Util.createId(commonSiteMemory.getSiteId(),paramType,code);
                }else{
                    storageUniqueId = code;
                }
                return commonSiteMemory.getInterActiveStorageMap().get(storageUniqueId);
            }else if(ParamType.STATION.toString().equals(type)){

                return MatrixMapUtil.getStationByStationCode(layout,code);
            }else if(ParamType.CHARGER.toString().equals(type)){

                return MatrixMapUtil.getMapCharger(layout,code);
            }else if(ParamType.ELEVATOR.toString().equals(type)){
                return MatrixMapUtil.getElevator(layout,code);
            }else{
                Map<String,SysCell> locationCellMap = layout.getSysCellMap();
                return locationCellMap.get(code);
            }
        }
    }
}
