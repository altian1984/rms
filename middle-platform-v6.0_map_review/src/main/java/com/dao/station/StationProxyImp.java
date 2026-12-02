package com.dao.station;

import com.dao.common.ResultCode;
import com.dao.common.Status;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockStationValue;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.DaoPubCommonTopic;
import com.dao.dto.station.AutoTaskConfig;
import com.dao.dto.station.StationCallDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.mapc.AStarShortestPath;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.Relation;
import com.dao.matrixMap.entity.SysCell;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.matrixMap.entity.logic.StationType;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.orderpool.TaskOrder;
import com.dao.orderpool.TaskOrderService;
import com.dao.resource.entity.AppointResource;
import com.dao.resource.service.StorageLockService;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.task.TaskDispatcher;
import com.dao.task.TaskPathService;
import com.dao.task.TaskService;
import com.dao.task.dto.VehicleTaskDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.util.*;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class StationProxyImp implements StationProxyService{

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected StationTaskRepository stationTaskRepository;

    @Autowired
    protected StationTaskHistoryRepository stationTaskHistoryRepository;

    @LazyInjectOnce
    protected TaskOrderService taskOrderService;

    @Autowired
    protected TaskService taskService;

    @Autowired
    protected CustomTaskService customTaskService;

    @Autowired
    protected CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    protected TaskDispatcher taskDispatcher;

    @Autowired
    protected StorageLockService storageLockService;

    @LazyInjectOnce
    protected MatrixMapService matrixMapService;

    @Autowired
    protected StationAutoTaskConfigRepository stationAutoTaskConfigRepository;

    @Autowired
    private MessagePub messagePub;

    @Override
    public StationProxy getStationProxy() {
        return null;
    }

    @Override
    public Map<String, StationTypeDTO> getStationParams() {
        return null;
    }

    @Override
    public StationProxy getStationProxyByStation(Integer siteId, Station station) {
        return null;
    }

    @Override
    public void callAndReleaseStation(Integer siteId) {

    }

    @Override
    public Object getAutoTaskConfigByStationCode(Integer siteId, String stationCode) {
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if(layout == null){
            rmsLogService.debug(siteId, "获取激活地图失败，地图为空");
            return null;
        }
        Station station = MatrixMapUtil.getStationByStationCode(layout,stationCode);
        if(station  == null){
            return null;
        }
        AutoTaskConfig autoTaskConfig = stationAutoTaskConfigRepository.getAutoTaskConfig(Util.createId(siteId,layout.getId(),station.getCustomType()));
        if (autoTaskConfig != null && autoTaskConfig.getStationCallDTOMap() != null && autoTaskConfig.getStationCallDTOMap().containsKey(stationCode)){
            return autoTaskConfig.getStationCallDTOMap().get(stationCode);
        }
        return null;
    }

    @Override
    public AutoTaskConfig saveAutoCall(Integer siteId, Object o) {
        try {
            Layout map = matrixMapService.getCachedActiveMapBySiteId(siteId);
            if (null == map) {
                throw new RMSException(ResultCode.FAILED.getCode(), "platform.exception.task.noActiveMap");
            }
            StationCallDTO stationCallDTO = Util.GSON.fromJson(Util.GSON.toJson(o),StationCallDTO.class);
            String stationType = stationCallDTO.getStationType();
            String id = Util.createId(siteId,map.getId(),stationType);
            AutoTaskConfig autoTaskConfig = stationAutoTaskConfigRepository.getAutoTaskConfig(id);
            if ((null != stationCallDTO.getStationCodes() || null != stationCallDTO.getStationCode())
                    && ("auto".equals(stationCallDTO.getStationCallModel()) || "manual".equals(stationCallDTO.getStationCallModel()))) {
                stationCallDTO.setSiteId(siteId);
                stationCallDTO.setMapId(map.getId());
                if (null == stationCallDTO.getIsAutoRelease()) {
                    stationCallDTO.setIsAutoRelease(false);
                }
                if (null == stationCallDTO.getIsAutoCall()) {
                    stationCallDTO.setIsAutoCall(false);
                }
                if(StationType.ORDER_WORK.toString().equals(stationCallDTO.getStationType()) || StationType.WORK.toString().equals(stationCallDTO.getStationType())
                        || StationType.ROLLER.toString().equals(stationCallDTO.getStationType())){
                    stationCallDTO.setStationType(StationType.WORK.toString());
                    rmsLogService.debug(siteId,"工作站点插件，站点类型[{}]",stationCallDTO.getStationType());
                }
                if(StationType.COMMON.toString().equals(stationCallDTO.getStationType())){
                    return autoTaskConfig;
                }


                if (null == autoTaskConfig) {
                    autoTaskConfig = new AutoTaskConfig();
                    autoTaskConfig.setConfigId(Util.createId(siteId,map.getId(),stationCallDTO.getStationType()));
                    autoTaskConfig.setSiteId(siteId);
                    autoTaskConfig.setMapId(map.getId());
                    autoTaskConfig.setUpdatedByUser(UserThreadLocalManager.getUserName());
                }
                Map<String, Object> monitorCallPodDTOMap = autoTaskConfig.getStationCallDTOMap();
                List<String> stationCodes = new ArrayList<>();
                if(stationCallDTO.getStationCode() != null){
                    stationCodes.add(stationCallDTO.getStationCode());
                }
                if(!CollectionUtils.isEmpty(stationCallDTO.getStationCodes())){
                    stationCodes.addAll(stationCallDTO.getStationCodes());
                }
                for(String stationCode : stationCodes){
                    StationCallDTO clone = Util.GSON.fromJson(Util.GSON.toJson(stationCallDTO),StationCallDTO.class);
                    clone.setStationCodes(null);
                    clone.setStationCode(stationCode);
                    if (null != monitorCallPodDTOMap) {
                        monitorCallPodDTOMap.put(stationCode, clone);
                    } else {
                        monitorCallPodDTOMap = new HashMap<>();
                        monitorCallPodDTOMap.put(stationCode, clone);
                    }
                }
                autoTaskConfig.setStationCallDTOMap(monitorCallPodDTOMap);
                stationAutoTaskConfigRepository.save(autoTaskConfig);
                messagePub.sendString(Util.GSON.toJson(autoTaskConfig), DaoPubCommonTopic.MONITOR_AUTO_TASK_CONFIG + Util.getMonitorPrefix(autoTaskConfig.getSiteId()));
                return autoTaskConfig;
            }

        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
        return null;
    }

    @Override
    public Integer getStationTask(Integer siteId, String stationCode) {
        List<String> tasks = taskService.getInTransitStationTask(siteId, stationCode);
        int quantity = 0;
        if (!org.apache.commons.collections.CollectionUtils.isEmpty(tasks)) {
            quantity = tasks.size();
        }
        return quantity;
    }

    @Override
    public void executeStationTask(Integer siteId, CommonSiteMemory commonSiteMemory, Station station, StationProxy stationProxy, List<StationTask> stationTasks) {
        if(!CollectionUtils.isEmpty(stationTasks)){
            Iterator<StationTask> stationTaskIterator = stationTasks.iterator();
//            String vehicleCode = null;
//            String vehicleType = null;
//            Integer vehicleIndex = null;
            Map<Integer, List<String>> waitVehicles = getStationWaitVehicles(stationTasks,commonSiteMemory,stationProxy);
            if (station == null){
                return;
            }
            //rmsLogService.trace(siteId,"站点[{}]等待的小车{}",station.getCode(), Util.GSON.toJson(waitVehicles));
            while(stationTaskIterator.hasNext()){
                StationTask stationTask = stationTaskIterator.next();
                TaskStatus taskStatus = stationTask.getStatus();
                //rmsLogService.trace(siteId,"准备执行站点任务[{}],状态[{}]",stationTask.getId(),taskStatus);
                try {
                    if(Status.STOP.equals(station.getStationStatus())){
                        //站点关闭，取消站点任务和小车任务
//                        if(taskStatus == null || TaskStatus.New.equals(taskStatus)){
//                            commonSiteMemory.getCancelStationTaskMap().put(stationTask.getId(),stationTask.getId());
//                        }else if(TaskStatus.Executing.equals(taskStatus)){
//                            //看下小车任务是否是新建状态
//                            if(CollectionUtils.isEmpty(stationTask.getTaskIds())){
//                                commonSiteMemory.getCancelStationTaskMap().put(stationTask.getId(),stationTask.getId());
//                            }else{
//
//                            }
//                        }
                    }
                    List<StationProxyTask> customTaskCodes = stationProxy.getStationProxyTasks();
                    if(CollectionUtils.isEmpty(customTaskCodes)){
                        rmsLogService.trace(siteId,"当前站点任务[{}]无法执行,站点没有模版流程",stationTask.getId());
                        continue;
                    }
                    Map<String,Object> executeParam = stationTask.getParams();
                    Map<String,String> customTasks = stationTask.getTaskIds();
                    if(customTasks == null){
                        customTasks = new HashMap<>();
                    }
                    Integer currentStep = stationTask.getCurrentStep();
                    if(currentStep == null){
                        currentStep = 0;
                    }
                    if(CollectionUtils.isEmpty(executeParam)){
                        executeParam = new HashMap<>();
                    }

                    if(currentStep >= customTaskCodes.size()){
                        //任务完成
                        //所有任务完成
                        //准备结束站点任务
                        //站点任务完成
                        stationTaskIterator.remove();
                        commonSiteMemory.removeStationTask(stationTask);
                        finish(siteId,stationTask);
                        taskStatus = TaskStatus.Finished;
                        stationTask.setStatus(taskStatus);
                        saveStaionTaskHistory(stationTask);
                        stationTaskRepository.delete(stationTask);
                        String orderId = stationTask.getOrderId();
                        TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(orderId);
                        if(taskOrder != null){
                            taskOrder.setCurrentStep(taskOrder.getCurrentStep()+1);
                            taskOrder.setExecute(false);
                            taskOrderService.saveOrderIntoDB(taskOrder);
                        }
                        rmsLogService.trace(siteId,"当前站点任务[{}]完成",stationTask.getId());
                        continue;
                    }
                    if(commonSiteMemory.getCancelStationTaskMap().containsKey(stationTask.getId())){
                        rmsLogService.trace(siteId,"当前站点任务[{}]准备取消",stationTask.getId());
                        taskStatus = TaskStatus.Cancelling;
                        stationTask.setStatus(taskStatus);
                        //根据站点任务id取消小车任务
                        boolean flag = true;
                        for(int i = 0;i <= currentStep.intValue();i++){
                            StationProxyTask stationProxyTask = customTaskCodes.get(i);
                            String customTaskCode = stationProxyTask.getCustomTaskCode();
                            if(stationTask.getTaskIds() != null){
                                String taskId = stationTask.getTaskIds().get(customTaskCode+"-"+i);
                                VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                                if(vehicleTask == null){
                                    vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                                }
                                if(vehicleTask == null || TaskStatus.Finished.equals(vehicleTask.getTaskStatus()) || TaskStatus.Cancelled.equals(vehicleTask.getTaskStatus())){

                                }else{
                                    rmsLogService.trace(siteId,"站点任务[{}]取消小车任务[{}]",stationTask.getId(),taskId);
                                    VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
                                    vehicleTaskDTO.setSiteId(siteId);
                                    vehicleTaskDTO.setIsForce(true);
                                    vehicleTaskDTO.setTaskIdList(Arrays.asList(taskId));
                                    taskService.cancelTask(vehicleTaskDTO);
                                    flag = false;
                                }
                            }
                        }
                        if(flag){
                            //任务取消完成
                            rmsLogService.trace(siteId,"站点任务[{}]取消完成",stationTask.getId());
                            stationTaskIterator.remove();
                            commonSiteMemory.removeStationTask(stationTask);
                            commonSiteMemory.stationTaskCanceled(stationTask.getId());
                            stationTask.setStatus(TaskStatus.Cancelled);
                            saveStaionTaskHistory(stationTask);
                            stationTaskRepository.delete(stationTask);
                        }
                    }

                    if(stationTask.isExecute()){
                        rmsLogService.trace(siteId,"当前站点任务[{}]已执行",stationTask.getId());
                        continue;
                    }

                    if(station != null && !Status.STOP.equals(station.getStationStatus())){
                        if(TaskStatus.New.equals(taskStatus) && Status.PAUSE.equals(station.getStationStatus())){
                            continue;
                        }

                        String createTask = getExecuteCustomTaskCode(siteId,stationTask,customTasks,executeParam,stationProxy);
                        if(createTask == null){
                            //当前未满足执行条件
                            rmsLogService.trace(siteId,"站点任务[{}]无法执行当前节点",stationTask.getId());
                            continue;
                        }
                        rmsLogService.trace(siteId,"站点任务[{}]执行自定义任务[{}]",stationTask.getId(),createTask);
                        if(TaskStatus.Finished.toString().equals(createTask)){
                            //所有任务完成
                            //准备结束站点任务
                            //站点任务完成
                            stationTaskIterator.remove();
                            commonSiteMemory.removeStationTask(stationTask);
                            finish(siteId,stationTask);
                            taskStatus = TaskStatus.Finished;
                            stationTask.setStatus(taskStatus);
                            saveStaionTaskHistory(stationTask);
                            stationTaskRepository.delete(stationTask);
                            String orderId = stationTask.getOrderId();
                            TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(orderId);
                            if(taskOrder != null){
                                taskOrder.setCurrentStep(taskOrder.getCurrentStep()+1);
                                taskOrder.setExecute(false);
                            }
                        }else{
                            currentStep = stationTask.getCurrentStep();
                            stationTask.setStatus(TaskStatus.Executing);
                            try {
                                Map<String, Object> param = new HashMap<>(executeParam);
                                StationProxyTask stationProxyTask = customTaskCodes.get(currentStep);
                                if(stationProxyTask.getParams() != null){
                                    param.putAll(stationProxyTask.getParams());
                                }
                                //防止流程中有多个wait,wait的这辆车只能由站点模式中后一个任务节点去使用
                                String vehicleUniqueId = null;
                                CustomTask customTask = customTaskService.getCustomTaskByCustomCode(siteId,createTask);
                                if(customTask == null){
                                    CustomTask normalCustomTask = GlobalMemory.customTaskMap.get(createTask);
                                    if(normalCustomTask == null){
                                        throw new RMSException(ResultCode.FAILED.getCode(), "当前没有[{}]任务",createTask);
                                    }
                                    customTask = normalCustomTask;
                                }
                                AppointResource appointResource = customTask.getCustomStart().getVehicle();
                                if(!CollectionUtils.isEmpty(appointResource.getCode())){
                                    boolean appoint = false;
                                    if(stationTask.getAppointVehicleUniqueId() != null){
                                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(stationTask.getAppointVehicleUniqueId());
                                        if(vehicleInfo == null){
                                            continue;
                                        }
                                        String paramType = appointResource.getParamType();
                                        if(paramType == null || paramType.startsWith("@") || vehicleInfo.getVehicleType().equals(paramType)){
                                            for(String code : appointResource.getCode()){
                                                if(code.startsWith("@")){
                                                    if(paramType == null){
                                                        param.put(code.substring(1),vehicleInfo.getId());
                                                    }else{
                                                        param.put(code.substring(1),vehicleInfo.getVehicleCode());
                                                        if(paramType.startsWith("@")){
                                                            param.put(paramType.substring(1),vehicleInfo.getVehicleType());
                                                        }
                                                    }
                                                    appoint = true;
                                                    break;
                                                }
                                            }
                                        }else{
                                            continue;
                                        }
                                    }
                                    int lastStep = currentStep-1;
                                    if(lastStep >= 0){
                                        StationProxyTask last = customTaskCodes.get(lastStep);
                                        String createCode = customTasks.get(last.getCustomTaskCode()+"-"+lastStep);
                                        while ("skip".equals(createCode)){
                                            lastStep = lastStep-1;
                                            if(lastStep < 0){
                                                break;
                                            }
                                            last = customTaskCodes.get(lastStep);
                                            createCode = customTasks.get(last.getCustomTaskCode()+"-"+lastStep);
                                        }
                                    }
                                    if(!appoint && lastStep >= 0){
                                        boolean useWaitVehicle = stationProxyTask.getUseWaitVehicle() != null && stationProxyTask.getUseWaitVehicle();
                                        if(!CollectionUtils.isEmpty(waitVehicles)){
                                            List<String> vehicles = waitVehicles.get(lastStep);
                                            if(!CollectionUtils.isEmpty(vehicles)){
                                                for(String vehicle : vehicles){
                                                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicle);
                                                    VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatusMap().get(vehicle);
                                                    if(vehicleInfo != null && vehicleWorkStatusDTO != null && (VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) || VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus()))){
                                                        String paramType = appointResource.getParamType();
                                                        if(paramType == null || paramType.startsWith("@") || vehicleInfo.getVehicleType().equals(paramType)){
                                                            boolean flag = false;
                                                            for(String code : appointResource.getCode()){
                                                                if(code.startsWith("@")){
                                                                    if(paramType == null){
                                                                        param.put(code.substring(1),vehicle);
                                                                    }else{
                                                                        param.put(code.substring(1),vehicleInfo.getVehicleCode());
                                                                        if(paramType.startsWith("@")){
                                                                            param.put(paramType.substring(1),vehicleInfo.getVehicleType());
                                                                        }
                                                                    }
                                                                    flag = true;
                                                                    break;
                                                                }
                                                            }
                                                            if(flag){
                                                                vehicleUniqueId = vehicleInfo.getId();
                                                                break;
                                                            }
                                                        }
                                                    }
                                                }
                                                if(vehicleUniqueId == null && useWaitVehicle){
                                                    continue;
                                                }
                                            }else if(useWaitVehicle){
                                                continue;
                                            }
                                        }else if(useWaitVehicle){
                                            //当前未有可用的等待状态的小车
                                            continue;
                                        }
                                    }
                                }

                                CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                                customTaskDTO.setParams(param);
                                customTaskDTO.setOrderId(stationTask.getId());
                                customTaskDTO.setSiteId(siteId);
                                customTaskDTO.setCode(createTask);
                                customTaskDTO.setPriority(stationTask.getPriority());
                                customTaskDTO.setCustomOrderCode(stationTask.getCustomOrderCode());
                                VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                                if(vehicleTask != null && vehicleTask.getTaskId() != null){
                                    List<String> vehicles = waitVehicles.get(currentStep-1);
                                    if(!CollectionUtils.isEmpty(vehicles)){
                                        vehicles.remove(vehicleUniqueId);
                                    }
                                    waitVehicles.put(currentStep-1,vehicles);
                                    customTasks.put(createTask+"-"+currentStep,vehicleTask.getTaskId());
                                    stationTask.setTaskIds(customTasks);
                                    if(stationProxyTask.getIsSendNext() != null && stationProxyTask.getIsSendNext() && CollectionUtils.isEmpty(stationProxyTask.getWhileExpression()) && currentStep + 1 < customTaskCodes.size()){
                                        stationTask.setExecute(false);
                                        stationTask.setCurrentStep(currentStep+1);
                                    }else{
                                        stationTask.setExecute(true);
                                    }
                                    stationTaskRepository.save(stationTask);
                                }
                            }catch (Exception e){
                                rmsLogService.error(siteId,"站点任务[{}]创建小车任务时error:{}",stationTask.getId(), Util.getExceptionInfo(e));
                            }
                        }

                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"执行站点任务[{}]出现异常:{}",stationTask.getId(), Util.getExceptionInfo(e));
                }
            }
        }
    }

    /**
     * 获取站点等待的小车
     * @param stationTasks
     * @param commonSiteMemory
     * @param stationProxy
     * @return
     */
    public Map<Integer,List<String>> getStationWaitVehicles(List<StationTask> stationTasks,CommonSiteMemory commonSiteMemory,StationProxy stationProxy){
        Map<Integer,List<String>> waitVehicles = new HashMap<>();
        if(CollectionUtils.isEmpty(stationTasks)){
            return waitVehicles;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        //顺便看下等待任务
        Map<String,StationTask> stationTaskMap = stationTasks.stream().collect(Collectors.toMap(StationTask::getId, Function.identity(),(k1, k2)->k1));
        List<VehicleTask> waitTasks = commonSiteMemory.getExecuteTaskMap().values().stream().filter(vehicleTask->stationTaskMap.containsKey(vehicleTask.getOrderId()) && TaskStatus.Wait.equals(vehicleTask.getTaskStatus())).collect(Collectors.toList());

        if(!CollectionUtils.isEmpty(waitTasks)){
            for(VehicleTask waitTask : waitTasks){
                String customId = waitTask.getOrderId();
                if(customId != null){
                    StationTask stationTask = stationTaskMap.get(customId);
                    if(stationTask != null){
                        if(commonSiteMemory.getCancelStationTaskMap().containsKey(stationTask.getId())){
                            continue;
                        }
                        Map<String,Object> params = stationTask.getParams();
                        Map<String,String> taskIds = stationTask.getTaskIds();

                        if(stationProxy != null){
                            List<StationProxyTask> customTaskCodes = stationProxy.getStationProxyTasks();
                            if(CollectionUtils.isEmpty(customTaskCodes)){
                                continue;
                            }
                            if(CollectionUtils.isEmpty(params)){
                                params = new HashMap<>();
                            }
                            StationProxyTask stationProxyTask = null;
                            for(int j = 0;j < customTaskCodes.size();j++){
                                stationProxyTask = customTaskCodes.get(j);
                                //todo 校验当前是否可以创建自定义任务或跳过
                                String customTaskCode = stationProxyTask.getCustomTaskCode();
                                if(!CollectionUtils.isEmpty(taskIds)){
                                    String taskId = taskIds.get(customTaskCode+"-"+j);
                                    if(taskId != null && !taskId.equals("skip")){
                                        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                                        if(vehicleTask == null){
                                            vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                                        }
                                        if(vehicleTask != null && (TaskStatus.Wait.equals(vehicleTask.getTaskStatus()) || (CollectionUtils.isEmpty(vehicleTask.getLoads()) && TaskStatus.Executing.equals(vehicleTask.getTaskStatus())))){
                                            List<String> vehicles = waitVehicles.get(j);
                                            if(vehicles == null){
                                                vehicles = new ArrayList<>();
                                            }
                                            vehicles.add(Util.createId(siteId,vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()));
                                            waitVehicles.put(j,vehicles);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return waitVehicles;
    }

    /**
     * 获取可执行的任务code
     * @param siteId
     * @param stationTask
     * @param customTasks
     * @param executeParam
     * @param stationProxy
     * @return
     */
    public String getExecuteCustomTaskCode(Integer siteId,StationTask stationTask,Map<String,String> customTasks,Map<String,Object> executeParam,StationProxy stationProxy){
        List<StationProxyTask> customTaskCodes = stationProxy.getStationProxyTasks();
        Integer currentStep = stationTask.getCurrentStep();
        if(currentStep == null){
            currentStep = 0;
        }
        if(currentStep >= customTaskCodes.size()){
            return TaskStatus.Finished.toString();
        }
        String stationTaskId = stationTask.getId();

        StationProxyTask stationProxyTask = customTaskCodes.get(currentStep);
        //todo 校验当前是否可以创建自定义任务或跳过
        String customTaskCode = stationProxyTask.getCustomTaskCode();

        boolean executeFlag = true;
        if(!CollectionUtils.isEmpty(stationProxyTask.getExecuteExpression())){

            for(String executeExpression : stationProxyTask.getExecuteExpression()){
                Map<String, Object> expressionParams = new HashMap<>(executeParam);
                if(stationProxyTask.getParams() != null){
                    expressionParams.putAll(stationProxyTask.getParams());
                }
                expressionParams.put("siteId",siteId);
                expressionParams.put("stationTaskId",stationTaskId);
                if(!checkExpression(executeExpression,expressionParams)){
                    rmsLogService.trace(siteId,"当前站点任务[{}]节点执行条件[{}][{}]不满足",stationTask.getId(),executeExpression,expressionParams);
                    executeFlag = false;
                    break;
                }
            }
        }

        boolean skipFlag = true;
        if(!CollectionUtils.isEmpty(stationProxyTask.getSkipExpression())){
            for(String skipExpression : stationProxyTask.getSkipExpression()){
                Map<String, Object> expressionParams = new HashMap<>(executeParam);
                if(stationProxyTask.getParams() != null){
                    expressionParams.putAll(stationProxyTask.getParams());
                }
                expressionParams.put("siteId",siteId);
                expressionParams.put("stationTaskId",stationTaskId);
                if(!checkExpression(skipExpression,expressionParams)){
                    skipFlag = false;
                    break;
                }
            }
        }else{
            skipFlag = false;
        }



        if(skipFlag){
            //如果符合跳过条件则进入下一个节点
            //记录当前节点已经跳过，防止重启的时候当前节点判断通过执行
            customTasks.put(customTaskCode+"-"+currentStep,"skip");
            stationTask.setCurrentStep(currentStep+1);
            return getExecuteCustomTaskCode(siteId,stationTask,customTasks,executeParam,stationProxy);
        }

        List<String> whileExpressions = stationProxyTask.getWhileExpression();
        if(!CollectionUtils.isEmpty(whileExpressions)){
            boolean breakWhile = true;
            for(String whileExpression : whileExpressions){
                Map<String, Object> expressionParams = new HashMap<>(executeParam);
                if(stationProxyTask.getParams() != null){
                    expressionParams.putAll(stationProxyTask.getParams());
                }
                expressionParams.put("siteId",siteId);
                expressionParams.put("stationTaskId",stationTaskId);
                if(!checkExpression(whileExpression,expressionParams)){
                    breakWhile = false;
                    break;
                }
            }
            if(breakWhile){
                //如果符合跳过条件则进入下一个节点
                //记录当前节点已经跳过，防止重启的时候当前节点判断通过执行
                customTasks.put(customTaskCode+"-"+currentStep,"skip");
                stationTask.setCurrentStep(currentStep+1);
                return getExecuteCustomTaskCode(siteId,stationTask,customTasks,executeParam,stationProxy);
            }
        }
        if(executeFlag){
            stationTask.setCurrentStep(currentStep);
            return customTaskCode;
        }
        return null;
    }

    @Override
    public boolean checkExpression(String expression,Map<String,Object> params){
        boolean flag = false;
        try {

            Class clazz = null;
            Method method = null;
            try {
                clazz = this.getClass();
                method = clazz.getMethod(expression,new Class[]{Map.class});
            }catch (NoSuchMethodException exception){

            }
            Object result = null;
            if(method != null){
                result = method.invoke(clazz.newInstance(),params);
            }else{
                result = Util.executeScript(expression,params);
            }
            if(result != null){
                return (boolean)result;
            }
            return flag;
        }catch (Exception e){
            throw new RMSException();
        }
        //return flag;
    }

    @Override
    public void release(Integer siteId, Station station) {

    }

    @Override
    public void finish(Integer siteId, StationTask stationTask) {

    }

    @Override
    public StationReport getRealTimeStationReport(Integer siteId, String stationCode) {
        Station station = MatrixMapUtil.getStationByStationCode(matrixMapService.getCachedActiveMapBySiteId(siteId),stationCode);
        StationReport stationReport = new StationReport();
        stationReport.setStationCode(stationCode);
        if(station == null){
            return stationReport;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        StationStopDTO stationStopDTO = commonSiteMemory.getStationStopDTOMap().get(stationCode);
        String period = DateUtil.format(System.currentTimeMillis(),"yyyy-MM-dd HH");
        LocalDateTime nowTime = LocalDateTime.now();
        if(stationStopDTO != null && period.equals(stationStopDTO.getPeriod())){
            if(stationStopDTO.getNowHourCount() != 0){
                int minute = nowTime.getMinute();
                if(minute == 0){
                    minute = 1;
                }
                long count = stationStopDTO.getNowHourCount()*60/minute;
                if(stationStopDTO.getLastHourCount() != 0 && count < stationStopDTO.getLastHourCount()){
                    stationReport.setArriveCount((int)stationStopDTO.getLastHourCount());
                }else{
                    stationReport.setArriveCount((int)count);
                }
                if(stationStopDTO.getNowArriveTime() != 0){
                    stationReport.setArriveTime((int)(stationStopDTO.getNowArriveTime()/stationStopDTO.getNowHourCount()));
                }else if(stationStopDTO.getLastArriveTime() != 0 && stationStopDTO.getLastHourCount() != 0){
                    stationReport.setArriveTime((int)(stationStopDTO.getLastArriveTime()/stationStopDTO.getLastHourCount()));
                }
                if(stationStopDTO.getNowStopTime() != 0){
                    stationReport.setStationStopTime((int)(stationStopDTO.getNowStopTime()/stationStopDTO.getNowHourCount()));
                }else if(stationStopDTO.getLastStopTime() != 0 && stationStopDTO.getLastHourCount() != 0){
                    stationReport.setStationStopTime((int)(stationStopDTO.getLastStopTime()/stationStopDTO.getLastHourCount()));
                }
                if(stationStopDTO.getNowStayTime() != 0){
                    stationReport.setStationStayTime((int)(stationStopDTO.getNowStayTime()/stationStopDTO.getNowHourCount()));
                }else if(stationStopDTO.getLastStayTime() != 0 && stationStopDTO.getLastHourCount() != 0){
                    stationReport.setStationStayTime((int)(stationStopDTO.getLastStayTime()/stationStopDTO.getLastHourCount()));
                }
            }else if(stationStopDTO.getLastHourCount() != 0){
                stationReport.setArriveCount((int)stationStopDTO.getLastHourCount());
                if(stationStopDTO.getLastArriveTime() != 0){
                    stationReport.setArriveTime((int)(stationStopDTO.getLastArriveTime()/stationStopDTO.getLastHourCount()));
                }
                if(stationStopDTO.getLastStopTime() != 0){
                    stationReport.setStationStopTime((int)(stationStopDTO.getLastStopTime()/stationStopDTO.getLastHourCount()));
                }
                if(stationStopDTO.getLastStayTime() != 0){
                    stationReport.setStationStayTime((int)(stationStopDTO.getLastStayTime()/stationStopDTO.getLastHourCount()));
                }
            }
        }



        List<TaskOrder> taskOrders = new ArrayList<>();
        taskOrders.addAll(commonSiteMemory.getTaskOrderMap().values());
        taskOrders.addAll(commonSiteMemory.getExecuteTaskOrderMap().values());

        List<OrderStationReport> newOrder = new ArrayList<>();

        List<OrderStationReport> sendingOrder = new ArrayList<>();

        List<OrderStationReport> inTransitOrder = new ArrayList<>();

        List<OrderStationReport> inOrder = new ArrayList<>();

        List<OrderStationReport> arriveOrder = new ArrayList<>();
        for(TaskOrder taskOrder : taskOrders){
            try {
                if(ParamType.STATION.toString().equals(taskOrder.getTargetType()) && stationCode.equals(taskOrder.getTarget())){
                    TaskStatus taskStatus = taskOrder.getStatus();
                    if(!TaskStatus.Finished.equals(taskStatus) && !TaskStatus.Cancelling.equals(taskStatus) && !TaskStatus.Cancelled.equals(taskStatus)){
                        if(TaskStatus.New.equals(taskStatus)){
                            OrderStationReport orderStationReport = new OrderStationReport(taskOrder,commonSiteMemory,null,null,-1);
                            newOrder.add(orderStationReport);
                        }else{
                            if(CollectionUtils.isEmpty(taskOrder.getTaskIds())){
                                OrderStationReport orderStationReport = new OrderStationReport(taskOrder,commonSiteMemory,null,null,-1);
                                newOrder.add(orderStationReport);
                            }else{
                                Integer step = taskOrder.getCurrentStep();
                                if(step == null){
                                    step = 0;
                                }
                                if(step < taskOrder.getTaskIds().size()){
                                    String vehicleTaskId = null;
                                    String taskId = taskOrder.getTaskIds().get(step);
                                    StationTask stationTask = commonSiteMemory.getStationTaskMap().get(taskId);
                                    if(stationTask != null && !CollectionUtils.isEmpty(stationTask.getTaskIds())){
                                        Integer stationStep = stationTask.getCurrentStep();
                                        if(stationStep == null){
                                            stationStep = 0;
                                        }
                                        for(String id : stationTask.getTaskIds().keySet()){
                                            if(id.contains("-"+stationStep)){
                                                vehicleTaskId = stationTask.getTaskIds().get(id);
                                                break;
                                            }
                                        }
                                    }
                                    if(vehicleTaskId == null){
                                        vehicleTaskId = taskId;
                                    }

                                    //获取小车任务
                                    VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(vehicleTaskId);
                                    if(vehicleTask != null){
                                        //小车任务在pipeline池中则表示已经下发但没有小车执行
                                        OrderStationReport orderStationReport = new OrderStationReport(taskOrder,commonSiteMemory,null,null,-1);
                                        sendingOrder.add(orderStationReport);
                                    }else{
                                        vehicleTask = commonSiteMemory.getTaskFromExecute(vehicleTaskId);
                                        if(vehicleTask != null){
                                            //已经有小车开始执行了，则查找当前的执行步骤
                                            Integer taskStep = vehicleTask.getCurrentStepId();
                                            String actionCode = vehicleTask.getCurrentActionCode();
                                            if(taskStep != null && actionCode != null){
                                                //当前步骤查找是否是去站点的步骤
                                                CustomTask customTask = commonSiteMemory.getCustomTaskMap().get(vehicleTaskId);
                                                CustomAction customAction = customTask.getCustomActions().get(actionCode);
                                                if(customAction != null){
                                                    String paramKey = customAction.getStep();
                                                    Object targetLocation = null;
                                                    if(vehicleTask.getActualTarget() != null){
                                                        targetLocation = vehicleTask.getActualTarget().get(Constant.stepTargetLocation+"-"+paramKey);
                                                    }
                                                    long time = -1;
                                                    boolean arrive = false;
                                                    if(targetLocation != null && station.getStopLocationId().equals(String.valueOf(targetLocation))){
                                                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
                                                        if(vehicleInfo != null){
                                                            if(station.getStopLocationId().equals(vehicleInfo.getCurrentLocationId())){
                                                                time = 0;
                                                                arrive = true;
                                                            }else{
                                                                time = vehicleInfo.getTaskRemainTime();
                                                                if(time <= 0){
                                                                    time = -1;
                                                                }
                                                            }
                                                        }
                                                    }
                                                    OrderStationReport orderStationReport = new OrderStationReport(taskOrder,commonSiteMemory,vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),time);
                                                    if(arrive){
                                                        arriveOrder.add(orderStationReport);
                                                    }else {
                                                        LockStationValue lockStationValue = commonSiteMemory.getStationLockMap().get(stationCode);
                                                        if(lockStationValue != null && lockStationValue.getArriveStationVehicles() != null && lockStationValue.getArriveStationVehicles().contains(Util.createId(siteId,vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()))){
                                                            inOrder.add(orderStationReport);
                                                        }else{
                                                            inTransitOrder.add(orderStationReport);
                                                        }
                                                    }
                                                }else if(customTask.getCustomWaits() != null && customTask.getCustomWaits().containsKey(actionCode)){

                                                }else{
                                                    OrderStationReport orderStationReport = new OrderStationReport(taskOrder,commonSiteMemory,vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),-1);
                                                    inTransitOrder.add(orderStationReport);
                                                }
                                            }else{
                                                OrderStationReport orderStationReport = new OrderStationReport(taskOrder,commonSiteMemory,vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),-1);
                                                inTransitOrder.add(orderStationReport);
                                            }
                                        }else{
                                            OrderStationReport orderStationReport = new OrderStationReport(taskOrder,commonSiteMemory,null,null,-1);
                                            sendingOrder.add(orderStationReport);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }catch (Exception e){
                rmsLogService.error(siteId,"统计订单站点报表异常:{}",Util.getExceptionInfo(e));
            }
        }
        stationReport.setMaxInTransit(stationStopDTO.getMaxInTransit());
        stationReport.setNewOrder(newOrder);
        stationReport.setSendingOrder(sendingOrder);
        stationReport.setInOrder(inOrder);
        stationReport.setInTransitOrder(inTransitOrder);
        stationReport.setArriveOrder(arriveOrder);
        return stationReport;
    }

    @Override
    public StationDetail changeStationDetail(StationDetail stationDetail) {
        return stationDetail;
    }

    public List<String> locationLoads(Integer siteId, String locationId) {
        if(siteId == null || locationId == null){
            return null;
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        SysCell sysCell = layout.getSysCellMap().get(locationId);
        if(sysCell == null || sysCell.getCellMap() == null){
            return null;
        }
        CommonSiteMemoryManager siteMemoryManager = new CommonSiteMemoryManager();
        CommonSiteMemory commonSiteMemory = siteMemoryManager.getSiteMemory(siteId);
        List<String> storages = commonSiteMemory.getStorageMap().values().stream().filter(item->locationId.equals(item.getLocationId())).map(Storage::getId).collect(Collectors.toList());
        if(CollectionUtils.isEmpty(storages)){
            storages = new ArrayList<>();
            storages.add(Util.createId(siteId, ParamType.GROUND,locationId));
        }

        List<String> loadIds = new ArrayList<>();
        for(String storageId : storages){
            String loadId = storageLockService.getLoadIdsInStorage(siteId,storageId,locationId, sysCell.getAreaCode());
            if(loadId != null){
                loadIds.add(loadId);
            }
        }
        return loadIds;
    }

    public boolean isOrderAndSortExecute(Map<String,Object> params){
        Integer siteId = Integer.parseInt(String.valueOf(params.get("siteId")));
        String stationTaskId = String.valueOf(params.get("stationTaskId"));
        CommonSiteMemoryManager siteMemoryManager = new CommonSiteMemoryManager();
        CommonSiteMemory commonSiteMemory = siteMemoryManager.getSiteMemory(siteId);
        StationTask stationTask = commonSiteMemory.getStationTaskMap().get(stationTaskId);
        if(stationTask == null){
            return true;
        }
        if(stationTask.getOrderId() != null){
            String orderId = stationTask.getOrderId();
            TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(orderId);
            if(taskOrder == null){
                return true;
            }
            if(taskOrder.getBatchNumber() == null){
                //无批次号，不排队
                return true;
            }
            if(taskOrder.getArrivalSequence() == null){
                return true;
            }
            List<TaskOrder> taskOrders = commonSiteMemory.getExecuteTaskOrderByArrivalSequenceAndSort(taskOrder.getOrderCode(),taskOrder.getBatchNumber(),taskOrder.getArrivalSequence());
            if(CollectionUtils.isEmpty(taskOrders)){
                return true;
            }else{
                TaskOrder lastWaitOrder = null;
                for(int i = 0;i < taskOrders.size();i++){
                    TaskOrder order = taskOrders.get(i);
                    List<String> taskIds = order.getTaskIds();
                    if(!CollectionUtils.isEmpty(taskIds) && taskIds.contains(stationTaskId)){
                        //nowOrder = order;
                        if(i > 0){
                            lastWaitOrder = taskOrders.get(i-1);
                        }
                        break;
                    }
                }
                if(lastWaitOrder == null){
                    return true;
                }
                //上个任务可能也去排队区了
                //找下上个任务到站了没有
                LockStationValue lockStationValue = commonSiteMemory.getStationLockMap().get(stationTask.getStationCode());
                if(lockStationValue != null){
                    //先看下上个任务出站了吗
                    if(lockStationValue.getTaskOrderIds().contains(lastWaitOrder.getId())){
                        //上个订单出战了
                        //当前订单还在站点
                        //看下是否有到点信息
                        boolean flag = false;
                        if(!CollectionUtils.isEmpty(lastWaitOrder.getTaskIds())){
                            for(String orderTaskId : lastWaitOrder.getTaskIds()){
                                StationTask orderStationTask = commonSiteMemory.getStationTaskMap().get(orderTaskId);
                                if(orderStationTask == null){
                                    VehicleTask orderVehicleTask = commonSiteMemory.getTaskFromExecute(orderTaskId);
                                    if(orderVehicleTask != null && lockStationValue.getArriveStationVehicles().contains(Util.createId(siteId,orderVehicleTask.getVehicleModel(),orderVehicleTask.getCurrentVehicleCode()))){
                                        flag = true;
                                        break;
                                    }
                                }else if(!CollectionUtils.isEmpty(orderStationTask.getTaskIds())){
                                    Map<String,String> stationTasks = orderStationTask.getTaskIds();
                                    if(!CollectionUtils.isEmpty(stationTasks)){
                                        for(String id : stationTasks.values()){
                                            VehicleTask orderVehicleTask = commonSiteMemory.getTaskFromExecute(orderTaskId);
                                            if(orderVehicleTask != null && lockStationValue.getArriveStationVehicles().contains(Util.createId(siteId,orderVehicleTask.getVehicleModel(),orderVehicleTask.getCurrentVehicleCode()))){
                                                flag = true;
                                                break;
                                            }
                                        }
                                        if(flag){
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                        if(flag){
                            //上个订单入站了
                            return true;
                        }
                    }else{
                        //上个订单出站了
                        return true;
                    }
                }
                //准备找排队区
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
                Station station = MatrixMapUtil.getStationByStationCode(layout,stationTask.getStationCode());
                if(station == null || CollectionUtils.isEmpty(station.getWaitLocations())){
                    //站点不存在或没有排队区
                    return true;
                }
                String loadId = Util.createId(siteId,stationTask.getLoadType(),stationTask.getLoadCode());
                Load load = commonSiteMemory.getLoadById(loadId);
                if(load != null){
                    String location = getWaitCells(stationTaskId,stationTask.getLastWaitCell(),load.getLocationId(),station,commonSiteMemory);
                    String lastWaitCell = stationTask.getWaitCell();
                    if(lastWaitCell != null){
                        commonSiteMemory.unlockStationWait(lastWaitCell,stationTask.getId());
                        stationTask.setLastWaitCell(lastWaitCell);
                    }
                    stationTask.setWaitCell(location);
                    stationTask.setArriveStation(2);
                    buildStationWait(stationTask,location);
                }else{
                    return true;
                }

            }
        }
        return false;
    }

    public void buildStationWait(StationTask stationTask,String waitCell){
        Integer siteId = stationTask.getSiteId();
        StationProxyRepository stationProxyRepository = SpringUtil.getBean(StationProxyRepository.class);
        String id = Util.createId(siteId,stationTask.getStationCode());
        StationProxy stationProxy = stationProxyRepository.findById(id).orElse(null);
        if(stationProxy == null){
            CommonSiteMemoryManager commonSiteMemoryManager = new CommonSiteMemoryManager();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            Station station = MatrixMapUtil.getStationByStationCode(layout,stationTask.getStationCode());
            if(station != null){
                try {
                    StationProxyService stationProxyService = SpringUtil.getBean(Constant.STATION_PROXY+station.getCustomType(),StationProxyService.class);
                    if(stationProxyService != null){
                        stationProxy = stationProxyService.getStationProxyByStation(siteId,station);
                    }
                }catch (Exception e){
                    rmsLogService.debug(siteId, "当前未提供站点类型-{}的插件",station.getCustomType());
                }
            }
        }
        Map<String,Object> params= stationTask.getParams();
        if(stationProxy != null){
            List<StationProxyTask> stationProxyTasks = stationProxy.getStationProxyTasks();
            if(!CollectionUtils.isEmpty(stationProxyTasks)){
                boolean build = false;
                for(int i = stationProxyTasks.size()-1;i >= 0;i--){
                    if(build){
                        break;
                    }
                    StationProxyTask stationProxyTask = stationProxyTasks.get(i);
                    String customTaskCode = stationProxyTask.getCustomTaskCode();
                    CustomTaskService customService = SpringUtil.getBean(CustomTaskService.class);
                    CustomTask customTask = customService.getCustomTaskByCustomCode(siteId,customTaskCode);
                    if(customTask == null){
                        customTask = GlobalMemory.customTaskMap.get(customTaskCode);
                    }
                    if(customTask != null){
                        if(!CollectionUtils.isEmpty(customTask.getCustomActions())){
                            for(int j = customTask.getCodes().size()-1; j >= 0;j--){
                                String actionCode = customTask.getCodes().get(j);
                                CustomAction customAction = customTask.getCustomActions().get(actionCode);
                                if(customAction == null){
                                    continue;
                                }
                                build = ReplaceUtil.buildTaskResourceParams(customAction,Arrays.asList(waitCell), ParamType.QUEUE.toString(),params,stationProxyTask.getParams(),siteId,build,false);
                                if(build){
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 获取站点排队点
     * @param stationTaskId
     * @param station
     * @param commonSiteMemory
     * @return
     */
    private String getWaitCells(String stationTaskId,String lastWaitCell,String currentLocationId,Station station,CommonSiteMemory commonSiteMemory){
        String defaultWaitLocation = currentLocationId;
        if(currentLocationId == null || !station.getWaitLocations().contains(defaultWaitLocation)){
            defaultWaitLocation = station.getWaitLocations().get(0);
        }
        if(currentLocationId == null){
            return defaultWaitLocation;
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
        SysCell currentCell = layout.getSysCellMap().get(currentLocationId);
        if(currentCell == null || currentCell.getCellMap() == null){
            return defaultWaitLocation;
        }
        String mapId = new ArrayList<>(currentCell.getCellMap().keySet()).get(0);
        MatrixMap matrixMap = matrixMapService.getMemoryMatrixMap(mapId);
        if(matrixMap == null){
            return defaultWaitLocation;
        }
        Map<String,Map<String, List<Relation>>> relationMap= MatrixMapUtil.getRelates(matrixMap,Constant.DEFAULT);
        Map<String,List<Relation>> waitRelations = relationMap.get(currentCell.getLocationId());
        if(CollectionUtils.isEmpty(waitRelations)){
            return defaultWaitLocation;
        }
        TaskPathService taskPathService = SpringUtil.getBean(TaskPathService.class);
        AStarShortestPath starShortestPath = taskPathService.getAStarShortest(matrixMap,null,0, Constant.DEFAULT);
        for(String waitLocation : station.getWaitLocations()){
            if(waitLocation.equals(lastWaitCell)){
                continue;
            }
            SysCell sysCell = layout.getSysCellMap().get(waitLocation);
            if(sysCell != null && sysCell.getCellMap() != null &&  waitRelations.get(sysCell.getLocationId()) != null){
                boolean flag = commonSiteMemory.canLockArriveStationWait(sysCell.getLocationId(),stationTaskId);
                rmsLogService.trace(commonSiteMemory.getSiteId(), "站点任务[{}]尝试锁排队点[{}],[{}]!", stationTaskId, sysCell.getLocationId(), flag);
                if(flag){
                    boolean canUse = false;
                    try {
                        AStarPathDTO aStarPathDTO = taskPathService.getDrivePath(matrixMap,null,currentCell.getLocationId(),sysCell.getLocationId(),starShortestPath,null,null,null, null, null, false, 0, null);
                        if(null != aStarPathDTO && !CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())
                                && aStarPathDTO.getPathLocationIds().size() == 2){
                            canUse = true;
                        }

                    }catch (Exception e){

                    }
                    if(canUse){
                        return sysCell.getLocationId();
                    }else{
                        commonSiteMemory.unlockStationWait(sysCell.getLocationId(),stationTaskId);
                    }
                }
            }
        }
        return defaultWaitLocation;
    }

    public boolean allLocationHasLoad(Map<String,Object> params){
        Integer siteId = Integer.parseInt(String.valueOf(params.get("siteId")));
        List<String> locationIds = ReplaceUtil.getParamValue("@allLocationIdHasLoad",params);
        boolean flag = true;
        for(String locationId : locationIds){
            List<String> loads = locationLoads(siteId,locationId);
            if(CollectionUtils.isEmpty(loads)){
                flag = false;
                break;
            }
        }
        return flag;
    }

    public boolean locationHasFullLoad(Map<String,Object> params){
        Integer siteId = Integer.parseInt(String.valueOf(params.get("siteId")));
        List<String> locationIds = ReplaceUtil.getParamValue("@locationIdHasFullLoad",params);
        boolean flag = false;
        for(String locationId : locationIds){
            List<String> loads = locationLoads(siteId,locationId);
            if(!CollectionUtils.isEmpty(loads)){
                CommonSiteMemoryManager siteMemoryManager = new CommonSiteMemoryManager();
                CommonSiteMemory commonSiteMemory = siteMemoryManager.getSiteMemory(siteId);
                for(String loadId : loads){
                    Load load = commonSiteMemory.getLoadById(loadId);
                    if(load != null && load.getFullEfficiency() != null && load.getFullEfficiency().equals((float)100)){
                        flag = true;
                        break;
                    }
                }
                if(flag){
                    break;
                }
            }
        }
        return flag;
    }

    public boolean locationHasEmptyLoad(Map<String,Object> params){
        Integer siteId = Integer.parseInt(String.valueOf(params.get("siteId")));
        List<String> locationIds = ReplaceUtil.getParamValue("@locationIdHasEmptyLoad",params);
        boolean flag = false;
        for(String locationId : locationIds){
            List<String> loads = locationLoads(siteId,locationId);
            if(!CollectionUtils.isEmpty(loads)){
                CommonSiteMemoryManager siteMemoryManager = new CommonSiteMemoryManager();
                CommonSiteMemory commonSiteMemory = siteMemoryManager.getSiteMemory(siteId);
                for(String loadId : loads){
                    Load load = commonSiteMemory.getLoadById(loadId);
                    if(load != null && (load.getFullEfficiency() == null || load.getFullEfficiency().equals((float)0))){
                        flag = true;
                        break;
                    }
                }
                if(flag){
                    break;
                }
            }
        }
        return flag;
    }

    public boolean locationHasLoad(Map<String,Object> params){
        Integer siteId = Integer.parseInt(String.valueOf(params.get("siteId")));
        List<String> locationIds = ReplaceUtil.getParamValue("@locationIdHasLoad",params);
        boolean flag = false;
        for(String locationId : locationIds){
            List<String> loads = locationLoads(siteId,locationId);
            if(!CollectionUtils.isEmpty(loads)){
                flag = true;
                break;
            }
        }
        return flag;
    }

    public boolean locationHasAppointLoad(Map<String,Object> params){
        Integer siteId = Integer.parseInt(String.valueOf(params.get("siteId")));
        List<String> locationIds = ReplaceUtil.getParamValue("@location",params);
        String stationTaskId = String.valueOf(params.get("stationTaskId"));
        CommonSiteMemoryManager siteMemoryManager = new CommonSiteMemoryManager();
        CommonSiteMemory commonSiteMemory = siteMemoryManager.getSiteMemory(siteId);
        StationTask stationTask = commonSiteMemory.getStationTaskMap().get(stationTaskId);
        if(stationTask == null){
            return true;
        }
        boolean flag = false;
        String stationLoadId = Util.createId(siteId,stationTask.getLoadType(),stationTask.getLoadCode());
        for(String locationId : locationIds){
            List<String> loads = locationLoads(siteId,locationId);
            if(!CollectionUtils.isEmpty(loads) && loads.contains(stationLoadId)){
                flag = true;
                break;
            }
        }
        return flag;
    }


    public boolean allLocationNoLoad(Map<String,Object> params){
        Integer siteId = Integer.parseInt(String.valueOf(params.get("siteId")));
        List<String> locationIds = ReplaceUtil.getParamValue("@allLocationIdNoLoad",params);
        boolean flag = true;
        for(String locationId : locationIds){
            List<String> loads = locationLoads(siteId,locationId);
            if(!CollectionUtils.isEmpty(loads)){
                flag = false;
                break;
            }
        }
        //String locationId = String.valueOf(params.get("locationIdNoLoad"));
        return flag;
    }

    public boolean locationNoLoad(Map<String,Object> params){
        Integer siteId = Integer.parseInt(String.valueOf(params.get("siteId")));
        List<String> locationIds = ReplaceUtil.getParamValue("@locationIdNoLoad",params);
        boolean flag = false;
        for(String locationId : locationIds){
            List<String> loads = locationLoads(siteId,locationId);
            if(CollectionUtils.isEmpty(loads)){
                flag = true;
                break;
            }
        }
        //String locationId = String.valueOf(params.get("locationIdNoLoad"));
        return flag;
    }

    public void saveStaionTaskHistory(StationTask stationTask){
        if(stationTask != null){
            StationTaskHistory stationTaskHistory = Util.GSON.fromJson(Util.GSON.toJson(stationTask),StationTaskHistory.class);
            stationTaskHistoryRepository.save(stationTaskHistory);
        }
    }
}
