package com.dao.task;


import com.dao.charger.entity.ChargeRecord;
import com.dao.charger.service.ChargeRecordService;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ActionType;
import com.dao.entity.model.VehicleModel;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.entity.*;
import com.dao.program.NashornService;
import com.dao.sysaction.service.ActionParamService;
import com.dao.tasklog.*;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTaskRepository;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.webhook.entity.WebHookMessage;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import com.google.gson.reflect.TypeToken;
import com.mongodb.client.MongoClients;
import com.dao.charger.dto.ChargerAvailableDTO;
import com.dao.charger.service.ChargerService;
import com.dao.common.MQConstant;
import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockTargetCellValue;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.WebHookTopic;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadType;
import com.dao.entity.lock.LockCell;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.message.MessagePub;
import com.dao.resource.entity.AppointResource;
import com.dao.resource.service.StorageLockService;
import com.dao.scene.custom.entity.*;
import com.dao.sysaction.dto.PauseActionDTO;
import com.dao.task.dto.*;
import com.dao.task.entity.*;
import com.dao.traffic.PathActionTask;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleService;
import com.dao.webhook.dto.SubTaskPushDTO;
import com.dao.webhook.dto.TaskDetailPushDTO;
import com.dao.webhook.eventhanlder.RMSEventBus;
import com.dao.webhook.service.WebHookPushService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;
import javax.script.ScriptException;
import javax.script.SimpleBindings;
import java.io.IOException;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.commons.lang3.builder.ReflectionToStringBuilder;

@Slf4j
@Service
public class TaskService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    @LazyInjectOnce
    private TaskDispatcher taskDispatcher;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private MongoTemplate mongoTemplate;
    
    @Autowired
    private LoadService loadService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private TaskDataHistoryRepository taskDataHistoryRepository;

    @Autowired
    private TaskBuildService taskBuildService;

    @Autowired
    private ChargerService chargerService;

    @Autowired
    private WebHookPushService webHookPushService;


    @Autowired
    private RMSEventBus rmsEventBus;

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private MatrixMapService matrixMapService;

    @Autowired
    private StorageLockService storageLockService;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private TaskLogRepository taskLogRepository;

    @Autowired
    private NashornService nashornService;

    @Autowired
    private ActionParamService actionParamService;

    @Autowired
    private PathActionTaskRepository pathActionTaskRepository;

    @Autowired
    private ChargeRecordService chargeRecordService;

    @Autowired
    private TaskFailedReasonService taskFailedReasonService;

    @Autowired
    private TaskLogService taskLogService;


    public void cancelTask(VehicleTaskDTO vehicleTaskDTO){
        Integer siteId = vehicleTaskDTO.getSiteId();
        List<String> taskIds = vehicleTaskDTO.getTaskIdList();
        boolean isForce = vehicleTaskDTO.getIsForce() == null || vehicleTaskDTO.getIsForce();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (String taskId : taskIds) {
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
            if(vehicleTask == null){
                //在执行队列看一下
                vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                if(vehicleTask == null){
                    //执行队列没有则找数据库
                    vehicleTask = taskRepository.findByTaskId(taskId);
                    if(vehicleTask != null){
                        rmsLogService.debug(siteId,"任务[{}]丢失，直接取消任务!",vehicleTask.getTaskId());
                        taskDispatcher.taskCanceled(vehicleTask,null);
                    }
                }
            }
            if (vehicleTask == null) {
                continue;
            }
            rmsLogService.info(vehicleTask.getSiteId(), "小车[{}] 任务[{}] 要求被取消,是否强制执行[{}]", vehicleTask.getCurrentVehicleCode(), vehicleTask.getTaskId(),isForce);
            commonSiteMemory.taskCancel(vehicleTask.getTaskId(),isForce);
            //taskDispatcher.cancel(vehicleTask,isForce);
        }
    }

    /**
     * 适配器取消充电任务
     *
     * @param siteId
     * @param vehicleCode
     * @param vehicleModel
     * @param vehicleType
     * @param isForce
     */
    public void cancelChargerTaskByAdapter(Integer siteId,String vehicleCode,String vehicleModel,String vehicleType,boolean isForce){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel);
        VehicleTask executeTask = commonSiteMemory.getTaskFromExecute(taskId);
        if (null != executeTask && (VehicleTaskType.CHARGE_RUN.toString().equals(executeTask.getVehicleTaskType())
                || executeTask.getChargerCode() != null)) {
            rmsLogService.info(executeTask.getSiteId(), "小车[{}] 任务[{}] 要求被取消,是否强制执行[{}]", executeTask.getCurrentVehicleCode(), executeTask.getTaskId(),isForce);
            commonSiteMemory.taskCancel(executeTask.getTaskId(),isForce);
        }
    }

    /**
     * 查询等待队列任务
     *
     * @param siteId
     * @return
     */
    public List<VehicleTask> getPipeLineTaskList(Integer siteId) {
        List<VehicleTask> redisTaskListDTOS = new ArrayList<>();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        long startTime = System.currentTimeMillis();
        List<VehicleTask> agvTaskList = commonSiteMemory.getAllPipelineTaskList();
        long finishPipeLineTime = System.currentTimeMillis();
        long useTime = finishPipeLineTime - startTime;
        rmsLogService.debug(siteId, "查询等待任务1用时：" + String.valueOf(useTime));
        if (!CollectionUtils.isEmpty(agvTaskList)) {
            for (VehicleTask task : agvTaskList) {
                //等待队列的 不能执行的原因 国际化
                VehicleTask agvTask = Util.GSON.fromJson(Util.GSON.toJson(task),VehicleTask.class);
                if(agvTask.getPrepareFailedReasonKey() != null){
                    String translateValue = i18nService.getValueFromI18nByLanguage(agvTask.getPrepareFailedReasonKey(), UserThreadLocalManager.getUserLanguage());
                    if(translateValue != null){
                        List<String> params = agvTask.getPrepareFailedReasonParam();
                        if(CollectionUtils.isEmpty(params)){
                            params = new ArrayList<>();
                        }
                        List<String> reasonParam = new ArrayList<>();
                        for(String param: params){
                            String translateParam = i18nService.getValueFromI18nByLanguage(param, UserThreadLocalManager.getUserLanguage());
                            if(translateParam == null){
                                translateParam = "";
                            }
                            reasonParam.add(translateParam);
                        }
                        FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
                        agvTask.setPrepareFailedReason(ft.getMessage());
                    }
                }
                Collection<LoadType> allLoadType = loadService.getAllLoadType(siteId);
                String userLanguage = UserThreadLocalManager.getUserLanguage();
                String vehicleLoadType = agvTask.getLoadType();
                if (vehicleLoadType != null){
                    LoadType loadType = allLoadType.stream().filter(load -> vehicleLoadType.equals(load.getCode())).findFirst().orElse(null);
                    if(loadType != null){
                        String typeName = i18nService.getValueFromI18nByLanguage(loadType.getName(), userLanguage);
                        agvTask.setLoadTypeName(typeName);
                    }
                }
                String translate = vehicleService.getVehicleTypeTranslate(agvTask.getSiteId(), agvTask.getVehicleType());
                agvTask.setVehicleTypeName(translate);
                redisTaskListDTOS.add(agvTask);
            }
        }
        return redisTaskListDTOS;
    }

    /**
     * 批量更新等待队列的优先级
     *
     * @param vehicleTaskDTO
     */
    public void batchUpdatePipeLineTaskPriority(VehicleTaskDTO vehicleTaskDTO) {
        Integer siteId = vehicleTaskDTO.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (String taskId : vehicleTaskDTO.getTaskIdList()) {
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
            if (vehicleTask == null) {
                rmsLogService.apiError(siteId, "等待任务不存在，有可能已经正在执行，taskId[{}]", taskId);
                continue;
            }
            vehicleTask.setJobPriority(vehicleTaskDTO.getValue());
        }
    }

    /**
     * 根据taskId获取任务
     *
     * @param taskId (taskId-stepId) no stepId
     */
    public VehicleTask getTaskById(String taskId) {
        Optional<VehicleTask> agvTask = taskRepository.findById(taskId);
        return agvTask.orElse(null);
    }

    /**
     * 根据taskId获取任务
     *
     * @param taskId (taskId-stepId) no stepId
     */
    public VehicleTask getTaskHistoryById(String taskId) {
        Optional<VehicleTaskDataHistory> agvTask = taskDataHistoryRepository.findById(taskId);
        return agvTask.map(vehicleTaskHistory -> Util.GSON.fromJson(Util.GSON.toJson(vehicleTaskHistory), VehicleTask.class)).orElse(null);
    }

    /**
     * 根据orderCode获取任务
     *
     * @param orderCode
     */
    public List<VehicleTask> getTaskHistoryByOrderCode(Integer siteId,String orderCode) {
        List<VehicleTaskDataHistory> agvTask = taskDataHistoryRepository.findBySiteIdAndCustomTaskCode(siteId,orderCode);
        return agvTask.stream().map(vehicleTaskHistory -> Util.GSON.fromJson(Util.GSON.toJson(vehicleTaskHistory), VehicleTask.class)).collect(Collectors.toList());
    }

    public List<PathActionTask> getVehicleTaskPathHistory(String taskId){
        return pathActionTaskRepository.findByTaskId(taskId);
    }

    /**
     * 保存任务历史
     *
     * @param vehicleTask
     */
    public void saveTaskHistory(VehicleTask vehicleTask) {
        if(vehicleTask != null && vehicleTask.getTaskId() != null){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
            commonSiteMemory.getTaskFailedReasons().remove(vehicleTask.getTaskId());
            synchronized (vehicleTask.getTaskId()){
                VehicleTaskDataHistory vehicleTaskDataHistory = Util.GSON.fromJson(Util.GSON.toJson(vehicleTask),VehicleTaskDataHistory.class);
                try {
                    VehicleTaskReport vehicleTaskReport = vehicleTask.getVehicleTaskReport();
                    if(vehicleTaskReport != null){
                        vehicleTaskDataHistory.setTaskReport(CompressionUtil.compress(Util.GSON.toJson(vehicleTaskReport)));
                    }
                }catch (Exception e){
                    rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]统计异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
                }
                boolean flag = false;
                while (!flag){
                    try {
                        taskDataHistoryRepository.save(vehicleTaskDataHistory);
                        flag = true;
                    }catch (Exception e){
                        rmsLogService.error(vehicleTask.getSiteId(),"保存历史任务[{}]异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
                    }
                }
            }
        }
    }

    public static void main(String[] args) throws IOException {
        String s = "SYSTEM_ACTION_NotifyAction-674696f408676122d8a08d20-10";
        int index = s.indexOf("-");
        System.out.println(s.substring(0,index));
        MongoTemplate template = new MongoTemplate(MongoClients.create("mongodb://wcs:wcs@192.168.0.15:37017/wcs?minPoolSize=3&connectTimeoutMS=200000&socketTimeoutMS=200000"),"wcs");
        Query query = new Query();
        Criteria criteria = new Criteria();
        criteria.and("taskId").is("674573138d35a02173d002a8");
        query.addCriteria(criteria);
        List<PathActionTask> pathActionTasks = template.find(query,PathActionTask.class);
        VehicleTaskReport vehicleTaskReport = new VehicleTaskReport();

        Map<Integer,Map<String, VehicleStepTaskReport>> taskStepReportMap = new HashMap<>();
        if(!CollectionUtils.isEmpty(pathActionTasks)){
            for(PathActionTask pathActionTask : pathActionTasks){
                List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
                long taskStartTime = pathActionTask.getStartTime();
                long taskEndTime = pathActionTask.getEndTime();
                double timeConsumer = 0;
                Integer taskSpeed = null;
                VehicleStepTaskReport vehicleStepTaskReport = new VehicleStepTaskReport();
                vehicleStepTaskReport.setTargetLocationId(pathActionTask.getTargetLocationId());
                vehicleStepTaskReport.setCustomCode(pathActionTask.getCustomCode());
                vehicleStepTaskReport.setCustomName(pathActionTask.getCustomName());
                vehicleTaskReport.addTargetLocations(pathActionTask.getTargetLocationId());
                if(!CollectionUtils.isEmpty(orderNodes)){
                    long yardCount = orderNodes.size();
                    long distanceCount = 0;
                    double runTime = 0;

                    Map<String,Integer> vehicleActionCount = new HashMap<>();
                    Map<String,Double> vehicleActionConsumer = new HashMap<>();
                    Map<String,Double> locationStop = new HashMap<>();
                    Map<String,Double> locationHot = new HashMap<>();
                    Map<String,Double> locationWait = new HashMap<>();
                    for(int i = 0;i < orderNodes.size();i++){
                        OrderNode orderNode = orderNodes.get(i);
                        OrderEdge orderEdge = null;
                        if(orderEdges != null && i < orderEdges.size()){
                            orderEdge = orderEdges.get(i);
                        }
                        long lineStartTime = 0;
                        long nextReleaseTime = 0;
                        if(i+1 < orderNodes.size()){
                            OrderNode nextOrderNode = orderNodes.get(i+1);
                            nextReleaseTime = nextOrderNode.getReleaseTime();
                        }
                        if(!CollectionUtils.isEmpty(orderNode.getActions())){
                            for(VehicleAction vehicleAction : orderNode.getActions()){
                                Integer speed = vehicleAction.getMultiSpeed();
                                if(speed == null){
                                    speed = 1;
                                }

                                if(vehicleAction.getActionState() != null){
                                    if(taskSpeed == null || taskSpeed.intValue() != speed.intValue()){
                                        taskSpeed = speed;
                                    }
                                    if(ActionState.FINISHED.equals(vehicleAction.getActionState())){
                                        String actionType= vehicleAction.getActionType();
                                        Integer count = vehicleActionCount.get(actionType);
                                        if(count == null){
                                            count = 0;
                                        }
                                        vehicleActionCount.put(actionType,count+1);
                                        if(vehicleAction.getStartTime() != 0 && vehicleAction.getFinishTime() != 0){
                                            long actionTime = vehicleAction.getFinishTime() - vehicleAction.getStartTime();
                                            actionTime = actionTime * speed;
                                            if(actionTime >= 0){
                                                Double times = vehicleActionConsumer.get(actionType);
                                                if(times == null){
                                                    times = 0.0;
                                                }
                                                vehicleActionConsumer.put(actionType,times+actionTime);
                                            }else{
                                                //rmsLogService.debug(siteId,"任务[{}]统计点位[{}]动作[{}]执行时间出现负数,发送统计警告",taskId,orderNode.getNodePosition().getLocationId(),actionType);
                                            }
                                        }else{
                                            //rmsLogService.debug(siteId,"任务[{}]统计点位[{}]动作[{}]执行时间失败,动作未记录开始或结束时间,发送统计警告",taskId,orderNode.getNodePosition().getLocationId(),actionType);
                                        }
                                    }
                                }
                            }
                        }
                        if(orderEdge != null && ActionState.FINISHED.equals(orderEdge.getActionState())){
                            if(orderEdge.getDistance() != null){
                                distanceCount += orderEdge.getDistance();
                            }
                            if(orderEdge.getStartTime() != null && orderEdge.getStartTime() != 0){
                                lineStartTime = orderEdge.getStartTime();
                            }
                            if(orderEdge.getStartTime() != null && orderEdge.getStartTime() != 0 && orderEdge.getFinishTime() != 0){
                                double time = orderEdge.getFinishTime()-orderEdge.getStartTime();
                                if(time >= 0){
                                    Integer speed = 1;
                                    if(!CollectionUtils.isEmpty(orderEdge.getActions())){
                                        VehicleAction vehicleAction = orderEdge.getActions().get(0);
                                        speed = vehicleAction.getMultiSpeed();
                                    }
                                    runTime += time*speed;
                                }else{
                                    //rmsLogService.debug(siteId,"任务[{}]统计路线[{}]执行时间出现负数,发送统计警告",taskId,orderEdge.getStartNodeId()+"-"+orderEdge.getEndNodeId());
                                }
                            }else{
                                //rmsLogService.debug(siteId,"任务[{}]统计路线[{}]执行时间失败,路线未记录开始或结束时间,发送统计警告",taskId,orderEdge.getStartNodeId()+"-"+orderEdge.getEndNodeId());
                            }
                        }

                        long nodeEndTime = orderNode.getFinishTime();
                        if(ActionState.FINISHED.equals(orderNode.getActionState())){
                            if(nodeEndTime > 0){
                                String locationId = orderNode.getNodePosition().getLocationId();
                                if(lineStartTime != 0 && nextReleaseTime != 0){
                                    if(nodeEndTime <= nextReleaseTime){
                                        long locationTime = nextReleaseTime-nodeEndTime;
                                        if(orderNode.getCellEventAction() != null && orderNode.getCellEventAction().containsKey(ActionType.NoReExecute.toString())){
                                            Double time = locationWait.get(locationId);
                                            if(time == null){
                                                time = 0.0;
                                            }
                                            locationWait.put(locationId,time + locationTime);
                                        }
                                        Double time = locationHot.get(locationId);
                                        if(time == null){
                                            time = 0.0;
                                        }
                                        locationHot.put(locationId,time + locationTime);
                                    }else{
                                        if(nodeEndTime <= lineStartTime){
                                            if(lineStartTime - nodeEndTime >= 1000){
                                                Double time = locationStop.get(locationId);
                                                if(time == null){
                                                    time = 0.0;
                                                }
                                                locationStop.put(locationId,time + lineStartTime-nodeEndTime);
                                            }
                                        }else{
                                            //rmsLogService.debug(siteId,"任务[{}]统计点位[{}]停留时间出现负数,发送统计警告",taskId,orderNode.getNodePosition().getLocationId());
                                        }
                                    }
                                }
                            }
                        }
                    }

//                    String paramKey = pathActionTask.getParamKey();
//                    String stepLoad = Constant.stepLoad+"-"+paramKey;
//                    if(params.get(stepLoad) != null){
//                        Object o = params.get(stepLoad);
//                        if (o != null) {
//                            if (o instanceof List<?>) {
//                                for (Object load : (List<?>) o) {
//                                    if (load instanceof CustomLoadParam) {
//                                        CustomLoadParam fetchLoad = (CustomLoadParam) load;
//                                        if (fetchLoad.getLoadId() != null) {
//                                            vehicleStepTaskReport.addLoads(fetchLoad.getLoadId());
//                                            vehicleTaskReport.addLoads(fetchLoad.getLoadId());
//                                        }
//                                    }
//                                }
//                            }
//                        }
//                    }
//
//                    String stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
//                    if(params.get(stepResourceType) != null && ParamType.STATION.toString().equals(params.get(stepResourceType))){
//                        String stepResource = Constant.stepTargetResource+"-"+paramKey;
//                        if(params.get(stepResource) != null){
//                            String stationCode = String.valueOf(params.get(stepResource));
//                            vehicleStepTaskReport.setStationCode(stationCode);
//                            vehicleTaskReport.addStations(stationCode);
//                        }
//                    }else{
//                        stepResourceType = pathActionTask.getCustomCode()+"_type";
//                        if(params.get(stepResourceType) != null && ParamType.STATION.toString().equals(params.get(stepResourceType))){
//                            String stepResource = pathActionTask.getCustomCode()+"_id";
//                            if(params.get(stepResource) != null){
//                                String stationCode = String.valueOf(params.get(stepResource));
//                                vehicleStepTaskReport.setStationCode(stationCode);
//                                vehicleTaskReport.addStations(stationCode);
//                            }
//                        }
//                    }


                    vehicleStepTaskReport.setYardCount(yardCount);
                    vehicleStepTaskReport.setDistanceCount(distanceCount);
                    vehicleStepTaskReport.setRunTime(runTime);
                    vehicleStepTaskReport.setActionCount(vehicleActionCount);
                    vehicleStepTaskReport.setActionConsumer(vehicleActionConsumer);
                    vehicleStepTaskReport.setLocationHot(locationHot);
                    vehicleStepTaskReport.setLocationStop(locationStop);
                    vehicleStepTaskReport.setLocationWait(locationWait);

                    vehicleTaskReport.addYardCount(yardCount);
                    vehicleTaskReport.addDistanceCount(distanceCount);
                    vehicleTaskReport.addRunTime(runTime);
                    vehicleTaskReport.addActionCount(vehicleActionCount);
                    vehicleTaskReport.addActionConsumer(vehicleActionConsumer);
                    vehicleTaskReport.addLocationHot(locationHot);
                    vehicleTaskReport.addLocationStop(locationStop);
                    vehicleTaskReport.addLocationWait(locationWait);
                }
                if(taskSpeed == null){
                    taskSpeed = 1;
                }
                timeConsumer += (taskEndTime-taskStartTime)*taskSpeed;
                vehicleStepTaskReport.setTimeConsumer(timeConsumer);
                vehicleTaskReport.addTimeConsumer(timeConsumer);
                Map<String, VehicleStepTaskReport> vehicleTaskReportMap = taskStepReportMap.get(pathActionTask.getStep());
                if(CollectionUtils.isEmpty(vehicleTaskReportMap)){
                    vehicleTaskReportMap = new HashMap<>();
                }
                vehicleTaskReportMap.put(pathActionTask.getCustomCode(), vehicleStepTaskReport);
                taskStepReportMap.put(pathActionTask.getStep(),vehicleTaskReportMap);
            }
        }
        vehicleTaskReport.setStepTaskReport(taskStepReportMap);
        String taskReport = CompressionUtil.compress(Util.GSON.toJson(vehicleTaskReport));
        Type type = new TypeToken<VehicleTaskReport>(){}.getType();
        try {
            String zip = CompressionUtil.decompress(taskReport);
            VehicleTaskReport vehicleTaskReport1 = Util.GSON.fromJson(zip,type);
            System.out.println(vehicleTaskReport);
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println(vehicleTaskReport);
    }

    public void taskStatistic(VehicleTask vehicleTask,PathActionTask pathActionTask){
        try {
            //任务报表统计
            Integer siteId = vehicleTask.getSiteId();
            String taskId = vehicleTask.getTaskId();
            VehicleTaskReport vehicleTaskReport = vehicleTask.getVehicleTaskReport();
            if(vehicleTaskReport == null){
                vehicleTaskReport = new VehicleTaskReport();
                vehicleTaskReport.setCustomCode(vehicleTask.getCustomCode());
                vehicleTaskReport.setCustomName(vehicleTask.getCustomName());
            }

            Map<String,Object> params = vehicleTask.getActualTarget();
            Map<Integer,Map<String, VehicleStepTaskReport>> taskStepReportMap = vehicleTaskReport.getStepTaskReport();
            if(taskStepReportMap == null){
                taskStepReportMap = new HashMap<>();
            }
            //List<PathActionTask> pathActionTasks = pathActionTaskRepository.findByTaskId(taskId);
            if(pathActionTask != null){
                List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
                long taskStartTime = pathActionTask.getStartTime();
                long taskEndTime = pathActionTask.getEndTime();
                double timeConsumer = 0;
                Integer taskSpeed = null;
                Map<String, VehicleStepTaskReport> vehicleTaskReportMap = taskStepReportMap.get(pathActionTask.getStep());
                if(CollectionUtils.isEmpty(vehicleTaskReportMap)){
                    vehicleTaskReportMap = new HashMap<>();
                }
                VehicleStepTaskReport vehicleStepTaskReport = vehicleTaskReportMap.get(pathActionTask.getCustomCode());
                if(vehicleStepTaskReport == null){
                    vehicleStepTaskReport = new VehicleStepTaskReport();
                    vehicleStepTaskReport.setTargetLocationId(pathActionTask.getTargetLocationId());
                    vehicleStepTaskReport.setCustomCode(pathActionTask.getCustomCode());
                    vehicleStepTaskReport.setCustomName(pathActionTask.getCustomName());
                }

                vehicleTaskReport.addTargetLocations(pathActionTask.getTargetLocationId());
                if(!CollectionUtils.isEmpty(orderNodes)){
                    long yardCount = orderNodes.size();
                    long distanceCount = 0;
                    double runTime = 0;

                    Map<String,Integer> vehicleActionCount = new HashMap<>();
                    Map<String,Double> vehicleActionConsumer = new HashMap<>();
                    Map<String,Double> locationStop = new HashMap<>();
                    Map<String,Double> locationHot = new HashMap<>();
                    Map<String,Double> locationWait = new HashMap<>();
                    for(int i = 0;i < orderNodes.size();i++){
                        OrderNode orderNode = orderNodes.get(i);
                        OrderEdge orderEdge = null;
                        if(orderEdges != null && i < orderEdges.size()){
                            orderEdge = orderEdges.get(i);
                        }
                        long lineStartTime = 0;
                        long nextReleaseTime = 0;
                        if(i+1 < orderNodes.size()){
                            OrderNode nextOrderNode = orderNodes.get(i+1);
                            nextReleaseTime = nextOrderNode.getReleaseTime();
                        }
                        if(!CollectionUtils.isEmpty(orderNode.getActions())){
                            for(VehicleAction vehicleAction : orderNode.getActions()){
                                Integer speed = vehicleAction.getMultiSpeed();
                                if(speed == null){
                                    speed = 1;
                                }

                                if(vehicleAction.getActionState() != null){
                                    if(taskSpeed == null || taskSpeed.intValue() != speed.intValue()){
                                        taskSpeed = speed;
                                    }
                                    if(ActionState.FINISHED.equals(vehicleAction.getActionState())){
                                        String actionType= vehicleAction.getActionType();
                                        if(actionType.contains(Constant.SYSTEM_ACTION_PREFIX)){
                                            if(actionType.contains("-")){
                                                int index = actionType.indexOf("-");
                                                actionType = actionType.substring(0,index);
                                            }
                                        }
                                        Integer count = vehicleActionCount.get(actionType);
                                        if(count == null){
                                            count = 0;
                                        }
                                        vehicleActionCount.put(actionType,count+1);
                                        if(vehicleAction.getStartTime() != 0 && vehicleAction.getFinishTime() != 0){
                                            long actionTime = vehicleAction.getFinishTime() - vehicleAction.getStartTime();
                                            actionTime = actionTime * speed;
                                            if(actionTime >= 0){
                                                Double times = vehicleActionConsumer.get(actionType);
                                                if(times == null){
                                                    times = 0.0;
                                                }
                                                vehicleActionConsumer.put(actionType,times+actionTime);
                                            }else{
                                                rmsLogService.debug(siteId,"任务[{}]统计点位[{}]动作[{}]执行时间出现负数,发送统计警告",taskId,orderNode.getNodePosition().getLocationId(),actionType);
                                            }
                                        }else{
                                            rmsLogService.debug(siteId,"任务[{}]统计点位[{}]动作[{}]执行时间失败,动作未记录开始或结束时间,发送统计警告",taskId,orderNode.getNodePosition().getLocationId(),actionType);
                                        }
                                    }
                                }
                            }
                        }
                        if(orderEdge != null && ActionState.FINISHED.equals(orderEdge.getActionState())){
                            if(orderEdge.getDistance() != null){
                                distanceCount += orderEdge.getDistance();
                            }
                            if(orderEdge.getStartTime() != null && orderEdge.getStartTime() != 0){
                                lineStartTime = orderEdge.getStartTime();
                            }
                            if(orderEdge.getStartTime() != null && orderEdge.getStartTime() != 0 && orderEdge.getFinishTime() != 0){
                                double time = orderEdge.getFinishTime()-orderEdge.getStartTime();
                                if(time >= 0){
                                    Integer speed = 1;
                                    if(!CollectionUtils.isEmpty(orderEdge.getActions())){
                                        VehicleAction vehicleAction = orderEdge.getActions().get(0);
                                        speed = vehicleAction.getMultiSpeed();
                                    }
                                    runTime += time*speed;
                                    if(taskSpeed == null){
                                        taskSpeed = speed;
                                    }
                                }else{
                                    rmsLogService.debug(siteId,"任务[{}]统计路线[{}]执行时间出现负数,发送统计警告",taskId,orderEdge.getStartNodeId()+"-"+orderEdge.getEndNodeId());
                                }
                            }else{
                                rmsLogService.debug(siteId,"任务[{}]统计路线[{}]执行时间失败,路线未记录开始或结束时间,发送统计警告",taskId,orderEdge.getStartNodeId()+"-"+orderEdge.getEndNodeId());
                            }
                        }

                        long nodeEndTime = orderNode.getFinishTime();
                        if(ActionState.FINISHED.equals(orderNode.getActionState())){
                            if(nodeEndTime > 0){
                                String locationId = orderNode.getNodePosition().getLocationId();
                                if(lineStartTime != 0 && nextReleaseTime != 0){
                                    if(nodeEndTime <= nextReleaseTime){
                                        long locationTime = nextReleaseTime-nodeEndTime;
                                        if(taskSpeed != null){
                                            locationTime = locationTime*taskSpeed;
                                        }
                                        if(orderNode.getCellEventAction() != null && orderNode.getCellEventAction().containsKey(ActionType.NoReExecute.toString())){
                                            Double time = locationWait.get(locationId);
                                            if(time == null){
                                                time = 0.0;
                                            }
                                            locationWait.put(locationId,time + locationTime);
                                        }
                                        Double time = locationHot.get(locationId);
                                        if(time == null){
                                            time = 0.0;
                                        }
                                        locationHot.put(locationId,time + locationTime);
                                    }else{
                                        if(nodeEndTime <= lineStartTime){
                                            if(lineStartTime - nodeEndTime >= 1000){
                                                Double time = locationStop.get(locationId);
                                                if(time == null){
                                                    time = 0.0;
                                                }
                                                long locationTime = lineStartTime-nodeEndTime;
                                                if(taskSpeed != null){
                                                    locationTime = locationTime*taskSpeed;
                                                }
                                                locationStop.put(locationId,time + locationTime);
                                            }
                                        }else{
                                            rmsLogService.debug(siteId,"任务[{}]统计点位[{}]停留时间出现负数,发送统计警告",taskId,orderNode.getNodePosition().getLocationId());
                                        }
                                    }
                                }
                            }
                        }
                    }

                    String paramKey = pathActionTask.getParamKey();
                    String stepLoad = Constant.stepLoad+"-"+paramKey;
                    if(params.get(stepLoad) != null){
                        Object o = params.get(stepLoad);
                        if (o != null) {
                            if (o instanceof List<?>) {
                                for (Object load : (List<?>) o) {
                                    if (load instanceof CustomLoadParam) {
                                        CustomLoadParam fetchLoad = (CustomLoadParam) load;
                                        if (fetchLoad.getLoadId() != null) {
                                            vehicleStepTaskReport.addLoads(fetchLoad.getLoadId());
                                            vehicleTaskReport.addLoads(fetchLoad.getLoadId());
                                        }
                                    }
                                }
                            }
                        }
                    }

                    String stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
                    if(params.get(stepResourceType) != null && ParamType.STATION.toString().equals(params.get(stepResourceType))){
                        String stepResource = Constant.stepTargetResource+"-"+paramKey;
                        if(params.get(stepResource) != null){
                            String stationCode = String.valueOf(params.get(stepResource));
                            vehicleStepTaskReport.setStationCode(stationCode);
                            vehicleTaskReport.addStations(stationCode);
                        }
                    }else{
                        stepResourceType = pathActionTask.getCustomCode()+"_type";
                        if(params.get(stepResourceType) != null && ParamType.STATION.toString().equals(params.get(stepResourceType))){
                            String stepResource = pathActionTask.getCustomCode()+"_id";
                            if(params.get(stepResource) != null){
                                String stationCode = String.valueOf(params.get(stepResource));
                                vehicleStepTaskReport.setStationCode(stationCode);
                                vehicleTaskReport.addStations(stationCode);
                            }
                        }
                    }


                    vehicleStepTaskReport.addYardCount(yardCount);
                    vehicleStepTaskReport.addDistanceCount(distanceCount);
                    vehicleStepTaskReport.addRunTime(runTime);
                    vehicleStepTaskReport.addActionCount(vehicleActionCount);
                    vehicleStepTaskReport.addActionConsumer(vehicleActionConsumer);
                    vehicleStepTaskReport.addLocationHot(locationHot);
                    vehicleStepTaskReport.addLocationStop(locationStop);
                    vehicleStepTaskReport.addLocationWait(locationWait);

                    vehicleTaskReport.addYardCount(yardCount);
                    vehicleTaskReport.addDistanceCount(distanceCount);
                    vehicleTaskReport.addRunTime(runTime);
                    vehicleTaskReport.addActionCount(vehicleActionCount);
                    vehicleTaskReport.addActionConsumer(vehicleActionConsumer);
                    vehicleTaskReport.addLocationHot(locationHot);
                    vehicleTaskReport.addLocationStop(locationStop);
                    vehicleTaskReport.addLocationWait(locationWait);
                }
                if(taskSpeed == null){
                    taskSpeed = 1;
                }
                timeConsumer += (taskEndTime-taskStartTime)*taskSpeed;
                vehicleStepTaskReport.addTimeConsumer(timeConsumer);
                vehicleTaskReport.addTimeConsumer(timeConsumer);

                vehicleTaskReportMap.put(pathActionTask.getCustomCode(), vehicleStepTaskReport);
                taskStepReportMap.put(pathActionTask.getStep(),vehicleTaskReportMap);
            }
            vehicleTaskReport.setStepTaskReport(taskStepReportMap);
            vehicleTask.setVehicleTaskReport(vehicleTaskReport);
            saveTask(vehicleTask);
        }catch (Exception e){
            rmsLogService.error(vehicleTask.getSiteId(),"统计任务[{}]报表异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
        }
    }

    /**
     * 保存任务
     *
     * @param vehicleTask
     */
    public VehicleTask saveTask(VehicleTask vehicleTask) {
        if(vehicleTask != null && vehicleTask.getTaskId() != null){
            try {
                return taskRepository.save(vehicleTask);
            }catch (Exception e){
                rmsLogService.error(vehicleTask.getSiteId(),"保存任务[{}]异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
            }
        }
        return vehicleTask;
    }

    /**
     * 删除任务
     * @param vehicleTask
     */
    public void deleteTask(VehicleTask vehicleTask){
        taskRepository.delete(vehicleTask);
    }

    /**
     * 分页查询任务记录
     * @param param
     * @return
     */
    public PageResponseData<VehicleTaskDataHistory> getVehicleTask(VehicleTaskSearchParam param) {

        Query query = param.buildQuery();

        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_PAGE_PAGESIZEPARAMERROR);
        }
        //每页条数
        pageable.setPageSize(param.getSize());
        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
        Sort sort = Sort.by(orders);
        pageable.setSort(sort);

        //查询出一共的条数
        Long total = mongoTemplate.count(query, VehicleTaskDataHistory.class);
        int totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        query.fields().include("taskId").include("customTaskCode").include("customName").include("customCode").include("vehicleType")
                .include("currentVehicleCode").include("taskStatus").include("targetCellIds").include("loadType").include("loads")
                .include("errorReason").include("createdByUser").include("createTime").include("updatedByUser").include("updateTime")
                .include("vehicleModel").include("customOrderCode").include("taskReport");
        //查询
        List<VehicleTaskDataHistory> list = mongoTemplate.find(query.with(pageable), VehicleTaskDataHistory.class);
        Collection<LoadType> allLoadType = loadService.getAllLoadType(param.getSiteId());
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        for (VehicleTaskDataHistory vehicleTaskHistory : list){
            String vehicleLoadType = vehicleTaskHistory.getLoadType();
            if (vehicleLoadType != null){
                LoadType loadType = allLoadType.stream().filter(load -> vehicleLoadType.equals(load.getCode())).findFirst().orElse(null);
                if(loadType != null){
                    String typeName = i18nService.getValueFromI18nByLanguage(loadType.getName(), userLanguage);
                    vehicleTaskHistory.setLoadTypeName(typeName);
                }
            }
            String translate = vehicleService.getVehicleTypeTranslate(vehicleTaskHistory.getSiteId(), vehicleTaskHistory.getVehicleType());
            vehicleTaskHistory.setVehicleTypeName(translate);
            vehicleTaskHistory.setVehicleTaskReport(vehicleTaskHistory.getTaskReport());
            if(vehicleTaskHistory.getCustomName() != null && vehicleTaskHistory.getCustomName().startsWith("@@")){
                String translation = i18nService.getValueFromI18n(vehicleTaskHistory.getCustomName());
                vehicleTaskHistory.setCustomName(translation);
            }
        }
        PageResponseData<VehicleTaskDataHistory> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    public VehicleTaskDetailDTO getTaskDetailDTO(Integer siteId,String taskId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = getTaskDetail(siteId,taskId);
        //翻译小车类型名称和载具类型名称
        vehicleTask.setVehicleTypeName(vehicleService.getVehicleTypeTranslate(siteId, vehicleTask.getVehicleType()));
        String vehicleLoadType = vehicleTask.getLoadType();
        if (vehicleLoadType != null){
            String translation = loadService.getLoadTypeNameTranslation(vehicleLoadType,commonSiteMemory);
            vehicleTask.setLoadTypeName(translation);
        }
        //翻译储位
        Map<String, List<String>> storeCellIds = vehicleTask.getStoreCellIds();
        Map<String, List<String>> storeCellIdMap = new HashMap<>();
        for (String key : storeCellIds.keySet()){
            List<String> cells = new ArrayList<>();
            List<String> strings = storeCellIds.get(key);
            for(String storageId : strings){
                Storage storageById = commonSiteMemory.getStorageById(storageId);
                if (storageById != null){
                    String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE + storageById.getStorageType().toString();
                    String value = i18nService.getValueFromI18n(storageKey);
                    cells.add(value);
                }
            }
            storeCellIdMap.put(key, cells);
        }
        vehicleTask.setStoreCellIdsName(storeCellIdMap);
        //将当前执行的路径index 添加到step详情里面
        VehicleTaskDetailDTO detailDTO = new VehicleTaskDetailDTO();

        PathActionTask nowPath = null;
        if(vehicleTask.getCurrentVehicleCode() != null && vehicleTask.getVehicleModel() != null){
            detailDTO.setCurrentVehicleCode(Util.createId(vehicleTask.getSiteId(),vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()));
            PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
            if(pathActionTask != null && pathActionTask.getTaskId().equals(vehicleTask.getTaskId())){
                nowPath = Util.GSON.fromJson(Util.GSON.toJson(pathActionTask),PathActionTask.class);
                List<OrderNode> orderNodes = nowPath.getOrderNodes();
                for(OrderNode orderNode : orderNodes){
                    List<VehicleAction> actions = orderNode.getActions();
                    if(!CollectionUtils.isEmpty(actions)){
                        for (VehicleAction vehicleAction : actions){
                            vehicleAction.setActionDescription(actionParamService.getVehicleActionDesc(vehicleAction));
                        }
                    }
                }
                List<OrderEdge> orderEdges = nowPath.getOrderEdges();
                for(OrderEdge orderEdge : orderEdges){
                    List<VehicleAction> actions = orderEdge.getActions();
                    if(!CollectionUtils.isEmpty(actions)){
                        for (VehicleAction vehicleAction : actions){
                            vehicleAction.setActionDescription(actionParamService.getVehicleActionDesc(vehicleAction));
                        }
                    }
                }
                detailDTO.setNowPath(nowPath);
            }
        }


        List<PathActionTask> pathActionTasks = getVehicleTaskPathHistory(taskId);
        Map<Integer,Map<String,PathActionTask>> vehicleStepTaskList = new HashMap<>();
        if(!CollectionUtils.isEmpty(pathActionTasks)){
            for(PathActionTask pathActionTask : pathActionTasks){
                Integer step = pathActionTask.getStep();
                String customCode = pathActionTask.getCustomCode();
                if(pathActionTask.getCustomName() != null && pathActionTask.getCustomName().startsWith("@@")){
                    String translation = i18nService.getValueFromI18n(pathActionTask.getCustomName());
                    pathActionTask.setCustomName(translation);
                }
                if((TaskStatus.Finished.equals(vehicleTask.getTaskStatus()) || TaskStatus.Cancelled.equals(vehicleTask.getTaskStatus()))){
                    if(!TaskStatus.Finished.equals(pathActionTask.getTaskStatus()) && !TaskStatus.Cancelled.equals(pathActionTask.getTaskStatus())){
                        pathActionTask.setTaskStatus(vehicleTask.getTaskStatus());
                    }
                }
                Map<String,PathActionTask> pathActionTaskMap = vehicleStepTaskList.get(step);
                if(CollectionUtils.isEmpty(pathActionTaskMap)){
                    pathActionTaskMap = new HashMap<>();
                }
                PathActionTask actionTask = pathActionTaskMap.get(customCode);
                actionTask = createPath(pathActionTask,actionTask);
                pathActionTaskMap.put(customCode,actionTask);
                vehicleStepTaskList.put(step,pathActionTaskMap);
            }
        }
        if(nowPath != null){
            Map<String,PathActionTask> pathActionTaskMap = vehicleStepTaskList.get(nowPath.getStep());
            if(CollectionUtils.isEmpty(pathActionTaskMap)){
                pathActionTaskMap = new HashMap<>();
            }
            PathActionTask actionTask = pathActionTaskMap.get(nowPath.getCustomCode());
            actionTask = createPath(nowPath,actionTask);
            pathActionTaskMap.put(nowPath.getCustomCode(),actionTask);
            vehicleStepTaskList.put(nowPath.getStep(),pathActionTaskMap);
        }

        if(!CollectionUtils.isEmpty(vehicleTask.getVehicleStepTasks())){
            for(Map.Entry<Integer,Map<String,PathTaskDTO>> entry : vehicleTask.getVehicleStepTasks().entrySet()){
                Integer step = entry.getKey();
                for(Map.Entry<String,PathTaskDTO> pathEntry : entry.getValue().entrySet()){
                    String code = pathEntry.getKey();
                    PathTaskDTO pathTaskDTO = pathEntry.getValue();
                    if(null == vehicleStepTaskList.get(step) || null == vehicleStepTaskList.get(step).get(code)){
                        PathActionTask pathActionTask = pathTaskDTO.covertPathActionTask();
                        Map<String,PathActionTask> pathActionTaskMap = vehicleStepTaskList.get(step);
                        if(pathActionTaskMap == null){
                            pathActionTaskMap = new HashMap<>();
                        }
                        pathActionTaskMap.put(code,pathActionTask);
                        vehicleStepTaskList.put(step,pathActionTaskMap);
                    }
                }
            }
        }


        for(Map.Entry<Integer,Map<String,PathActionTask>> entry : vehicleStepTaskList.entrySet()){
            for(Map.Entry<String,PathActionTask> pathEntry : entry.getValue().entrySet()){
                PathActionTask pathActionTask = pathEntry.getValue();
                List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                if(!CollectionUtils.isEmpty(orderNodes)){
                    for(OrderNode orderNode : orderNodes){
                        List<VehicleAction> actions = orderNode.getActions();
                        if(!CollectionUtils.isEmpty(actions)){
                            for (VehicleAction vehicleAction : actions){
                                vehicleAction.setActionDescription(actionParamService.getVehicleActionDesc(vehicleAction));
                            }
                        }
                    }
                }
                List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
                if(!CollectionUtils.isEmpty(orderEdges)){
                    for(OrderEdge orderEdge : orderEdges){
                        List<VehicleAction> actions = orderEdge.getActions();
                        if(!CollectionUtils.isEmpty(actions)){
                            for (VehicleAction vehicleAction : actions){
                                vehicleAction.setActionDescription(actionParamService.getVehicleActionDesc(vehicleAction));
                            }
                        }
                    }
                }
                if(pathActionTask.getCustomName() != null && pathActionTask.getCustomName().startsWith("@@")){
                    pathActionTask.setCustomName(i18nService.getValueFromI18n(pathActionTask.getCustomName()));
                }
            }
        }

        vehicleTask.setVehicleStepTaskList(vehicleStepTaskList);

        detailDTO.setVehicleTask(vehicleTask);

        ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,taskId);
        if (chargeRecord != null){
            if (chargeRecord.getChargingStrategyType() != null){
                chargeRecord.setChargingStrategyTypeName(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CHARGE_STRATEGY_TYPE + chargeRecord.getChargingStrategyType()));
            }
            chargeRecord.setFinishReason(i18nService.getValueFromI18n(chargeRecord.getFinishReason()));
            detailDTO.setChargeRecord(chargeRecord);
        }
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);
        detailDTO.setCustomTask(customTask);
        Map<String,VehicleTaskPrepare> vehicleTaskPrepareMap = taskFailedReasonService.getTaskFailedReasonById(commonSiteMemory,taskId);
        detailDTO.setTaskFailed(vehicleTaskPrepareMap);
        TaskLog taskLog = commonSiteMemory.getTaskLogs().get(taskId);
        if(taskLog != null){
            String userLanguage= UserThreadLocalManager.getUserLanguage();
            detailDTO.setCurrentTaskProcess(taskLogService.processTaskLog(Collections.singletonList(taskLog),userLanguage).get(0));
        }
        return detailDTO;
    }

    public VehicleTask getTaskDetail(Integer siteId,String taskId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
        if(vehicleTask == null){
            vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        }
        if(vehicleTask == null){
            vehicleTask = getTaskById(taskId);
        }else{
            vehicleTask = Util.GSON.fromJson(Util.GSON.toJson(vehicleTask),VehicleTask.class);
        }
        if (vehicleTask == null) {

            vehicleTask = getTaskHistoryById(taskId);
            if(vehicleTask == null){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.task.taskNotExist",taskId);
            }
        }
        //翻译动作名称
        if(vehicleTask.getCustomName() != null && vehicleTask.getCustomName().startsWith("@@")){
            String translation = i18nService.getValueFromI18n(vehicleTask.getCustomName());
            vehicleTask.setCustomName(translation);
        }
        return vehicleTask;
    }

    /**
     * 根据id删除历史任务
     * @param ids
     */
    public void deleteHistoryTaskByIds(List<String> ids) {
        pathActionTaskRepository.deleteByTaskIdIn(ids);
        taskDataHistoryRepository.deleteByTaskIdIn(ids);
    }

    public List<VehicleTask> getExecuteTasksList(Integer siteId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleTask> list = commonSiteMemory.getAllExecuteTaskList();
        Collection<LoadType> allLoadType = loadService.getAllLoadType(siteId);
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        for (VehicleTask vehicleTask : list){
            String vehicleLoadType = vehicleTask.getLoadType();
            if (vehicleLoadType != null){
                LoadType loadType = allLoadType.stream().filter(load -> vehicleLoadType.equals(load.getCode())).findFirst().orElse(null);
                if(loadType != null){
                    String typeName = i18nService.getValueFromI18nByLanguage(loadType.getName(), userLanguage);
                    vehicleTask.setLoadTypeName(typeName);
                }
            }
            String translate = vehicleService.getVehicleTypeTranslate(vehicleTask.getSiteId(), vehicleTask.getVehicleType());
            vehicleTask.setVehicleTypeName(translate);
        }
        return list;
    }

    /**
     * 获取任务池的任务
     * @param siteId
     * @return
     */
    public List<TaskPoolDTO> getTaskPool(Integer siteId) {
        //获取等待队列任务
        List<VehicleTask> taskPool = new ArrayList<>();
        long startTime = System.currentTimeMillis();
        List<VehicleTask> pipeLineTaskList = this.getPipeLineTaskList(siteId);
        long finishPipeLineTime = System.currentTimeMillis();
        long useTime = finishPipeLineTime - startTime;
        //rmsLogService.debug(siteId, "查询等待任务用时：" + String.valueOf(useTime));
        if (!CollectionUtils.isEmpty(pipeLineTaskList)){
            taskPool.addAll(pipeLineTaskList);
        }
        //rmsLogService.debug(siteId, "任务等待队列：" + Util.GSON.toJson(pipeLineTaskList));
        List<VehicleTask> executeTasksList = this.getExecuteTasksList(siteId);
        long finishExecuteTime = System.currentTimeMillis();
        long useExecuteTime = finishExecuteTime - finishPipeLineTime;
        //rmsLogService.debug(siteId, "查询执行任务用时：" + String.valueOf(useExecuteTime));
        if (!CollectionUtils.isEmpty(executeTasksList)){
            taskPool.addAll(executeTasksList);
        }
        //rmsLogService.debug(siteId, "执行任务队列：" + Util.GSON.toJson(executeTasksList));
        //深复制一个list对象
//        String taskPoolJson = Util.GSON.toJson(TaskPool);
//        List<VehicleTask> copyTaskPool = Util.GSON.fromJson(taskPoolJson, new TypeToken<ArrayList<VehicleTask>>() {
//        }.getType());
//        for (VehicleTask vehicleTask : copyTaskPool){
//            vehicleTask.setVehicleStepTasks(null);
//        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        List<TaskPoolDTO> taskPoolDTOS = new ArrayList<>();
//        List<VehicleTask> vehicleTaskList = taskRepository.findAllBySiteId(siteId);
//        if (!CollectionUtils.isEmpty(vehicleTaskList)){
//            Map<String, VehicleTask> vehicleTaskMap = new HashMap<>();
//            for(VehicleTask vehicleTask : vehicleTaskList){
//                boolean flag = true;
//                //看下历史记录里面有没有记录
//                Optional<VehicleTaskHistory> vehicleTaskHistory = taskHistoryRepository.findById(vehicleTask.getTaskId());
//                if(vehicleTaskHistory.isPresent()){
//                    taskRepository.deleteById(vehicleTask.getTaskId());
//                    flag = false;
//                }
//                if(flag){
//                    vehicleTaskMap.put(vehicleTask.getTaskId(),vehicleTask);
//                }
//            }
//            if (CollectionUtils.isEmpty(TaskPool)){
//                TaskPool.addAll(vehicleTaskList);
//            }else {
//                for (VehicleTask vehicleTask : TaskPool){
//                    String taskId = vehicleTask.getTaskId();
//                    vehicleTaskMap.remove(taskId);
//                }
//                if (!CollectionUtils.isEmpty(vehicleTaskMap)){
//                    TaskPool.addAll(vehicleTaskMap.values());
//                }
//            }
//        }
        if (!CollectionUtils.isEmpty(taskPool)){
            Map<String, VehicleTask> executeTaskMap = commonSiteMemory.getExecuteTaskMap();
            TaskPoolDTO taskPoolDTO;
            for (VehicleTask vehicleTask : taskPool){
                taskPoolDTO = new TaskPoolDTO();
                if(vehicleTask.getLoadType() != null){
                    String typeName = loadService.getLoadTypeNameTranslation(vehicleTask.getLoadType(),commonSiteMemory);
                    taskPoolDTO.setLoadTypeName(typeName);
                }
                taskPoolDTO.setTaskId(vehicleTask.getTaskId());
                if (!StringUtils.isEmpty(vehicleTask.getCustomOrderCode())){
                    taskPoolDTO.setCustomOrderCode(vehicleTask.getCustomOrderCode());
                }


                taskPoolDTO.setCustomTaskCode(vehicleTask.getOrderId());
                if(vehicleTask.getCustomName() != null && vehicleTask.getCustomName().startsWith("@@")){
                    String translation = i18nService.getValueFromI18n(vehicleTask.getCustomName());
                    taskPoolDTO.setCustomName(translation);
                }else{
                    taskPoolDTO.setCustomName(vehicleTask.getCustomName());
                }
                taskPoolDTO.setTaskStatus(vehicleTask.getTaskStatus());
                taskPoolDTO.setCreateTime(vehicleTask.getCreateTime());
                taskPoolDTO.setCreatedByUser(vehicleTask.getCreatedByUser());
                if(CollectionUtils.isEmpty(vehicleTask.getLoads())){
                    //检测任务是否有载具需要搬运，当前只检测传递了载具code且唯一的
                    MemoryNeedLockDTO memoryNeedLockDTO = commonSiteMemory.getPrepareTaskLoads(vehicleTask);
                    if(memoryNeedLockDTO != null && memoryNeedLockDTO.getLoadType() != null && !CollectionUtils.isEmpty(memoryNeedLockDTO.getLoads())){
                        taskPoolDTO.setLoads(memoryNeedLockDTO.getLoads());
                        taskPoolDTO.setLoadType(memoryNeedLockDTO.getLoadType());
                        String typeName = loadService.getLoadTypeNameTranslation(memoryNeedLockDTO.getLoadType(),commonSiteMemory);
                        taskPoolDTO.setLoadTypeName(typeName);
                    }
                }else{
                    taskPoolDTO.setLoads(vehicleTask.getLoads());
                    taskPoolDTO.setLoadType(vehicleTask.getLoadType());
                }
                taskPoolDTO.setJobPriority(vehicleTask.getJobPriority());
                taskPoolDTO.setUpdateTime(vehicleTask.getUpdateTime());
                taskPoolDTO.setVehicleType(vehicleTask.getVehicleType());
                taskPoolDTO.setVehicleModel(vehicleTask.getVehicleModel());
                try {
                    CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
                    List<String> actionCodes = customTask.getActionCodes();
                    Map<String,CustomAction> customActionMap = customTask.getCustomActions();
                    Map<String,CustomWaitAction> customWaitActionMap = customTask.getCustomWaits();
                    for(String actionCode : actionCodes){
                        String paramKey = null;
                        CustomAction customAction = null;
                        CustomWaitAction customWaitAction = null;
                        if(customActionMap != null){
                            customAction = customTask.getCustomActions().get(actionCode);
                            if(customAction != null){
                                paramKey = customAction.getStep();
                            }
                        }
                        if(paramKey == null && customWaitActionMap != null){
                            customWaitAction = customTask.getCustomWaits().get(actionCode);
                            if(customWaitAction != null){
                                paramKey = customWaitAction.getStep();
                            }
                        }
                        Object targetLocation = null;
                        if(vehicleTask.getActualTarget() != null){
                            targetLocation = vehicleTask.getActualTarget().get(Constant.stepTargetLocation+"-"+paramKey);
                        }
                        if(targetLocation == null){
                            Map<String,AppointResource> appointResourceMap = null;
                            if(customAction != null){
                                appointResourceMap = customAction.getTargetAction().getTarget();
                            }else if(customWaitAction != null){
                                appointResourceMap = customWaitAction.getWaitTaskCell();
                            }
                            if(appointResourceMap != null){
                                for(AppointResource appointResource : appointResourceMap.values()){
                                    if(appointResource != null && appointResource.getType() != null && !appointResource.getType().contains("FROM") && !appointResource.getType().contains("GROUP")){
                                        List<String> codes = appointResource.getCode();
                                        String result = null;
                                        if(codes != null && codes.size() == 1){
                                            String code = codes.get(0);
                                            if(code.startsWith("@")){
                                                List<String> results = ReplaceUtil.getParamValue(code,vehicleTask.getRequestParams());
                                                if(results != null && results.size() == 1){
                                                    result = results.get(0);
                                                }
                                            }else{
                                                result = code;
                                            }
                                        }
                                        if(result != null){
                                            if(appointResource.getType().contains(ParamType.LOAD.toString())){
                                                String loadId = result;
                                                if(appointResource.getParamType() != null && !result.contains(appointResource.getParamType())){
                                                    loadId = Util.createId(siteId,appointResource.getParamType(),result);
                                                }
                                                Load load = commonSiteMemory.getLoadById(loadId);
                                                if(load != null){
                                                    targetLocation = load.getLocationId();
                                                }
                                            }else if(appointResource.getType().contains(ParamType.STORE.toString())){
                                                String storageId = result;
                                                if(appointResource.getParamType() != null && !result.contains(appointResource.getParamType())){
                                                    storageId = Util.createId(siteId,appointResource.getParamType(),result);
                                                }
                                                Storage storage = commonSiteMemory.getStorageById(storageId);
                                                if(storage != null){
                                                    targetLocation = storage.getLocationId();
                                                    break;
                                                }else if(storageId.contains(ParamType.GROUND.toString())){
                                                    int index = storageId.indexOf(ParamType.GROUND.toString());
                                                    targetLocation = storageId.substring(1+index+ParamType.GROUND.toString().length());
                                                }
                                            }else if(appointResource.getType().contains(ParamType.STATION.toString())){
                                                //获取站点
                                                Station station = MatrixMapUtil.getStationByStationCode(layout,result);
                                                if(station != null){
                                                    targetLocation = station.getStopLocationId();
                                                }
                                            }else if(appointResource.getType().contains(ParamType.CHARGER.toString())){

                                            }else{
                                                targetLocation = result;
                                            }
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                        if(targetLocation != null){
                            taskPoolDTO.addTargetLocation(actionCode,String.valueOf(targetLocation),actionCode.equals(vehicleTask.getCurrentActionCode()));
                        }
                    }
                }catch (Exception e){
                    e.printStackTrace();
                }

                if(vehicleTask.getCanUseVehicles() != null && vehicleTask.getCurrentVehicleCode() == null){
                    taskPoolDTO.setCanUseVehicles(vehicleTask.getCanUseVehicles());
                }
                taskPoolDTO.setCurrentVehicleCode(vehicleTask.getCurrentVehicleCode());
                taskPoolDTO.setUpdatedByUser(vehicleTask.getUpdatedByUser());
                taskPoolDTO.setPrepareFailedReasonKey(vehicleTask.getPrepareFailedReasonKey());
                taskPoolDTO.setPrepareFailedReason(vehicleTask.getPrepareFailedReason());
                taskPoolDTO.setPrepareFailedReasonParam(vehicleTask.getPrepareFailedReasonParam());
                taskPoolDTO.setVehicleTypeName(vehicleTask.getVehicleTypeName());
                if (executeTaskMap.containsKey(vehicleTask.getTaskId())) {
                    taskPoolDTO.setHasError(false);
                } else {
                    taskPoolDTO.setHasError(true);
                }
//                VehicleTask failedTask = commonSiteMemory.getFailedTaskMap().get(vehicleTask.getTaskId());
//                if(failedTask != null && failedTask.getVehicleTaskPrepares() != null){
//                    Map<String,VehicleTaskPrepare> vehicleTaskPrepareMap = new HashMap<>();
//                    Iterator<String> prepareIterator = failedTask.getVehicleTaskPrepares().keySet().iterator();
//                    while (prepareIterator.hasNext()){
//                        String vehicleCode = prepareIterator.next();
//                        VehicleTaskPrepare vehicleTaskPrepare = failedTask.getVehicleTaskPrepares().get(vehicleCode);
//                        if(vehicleTaskPrepare == null){
//                            continue;
//                        }
//                        List<String> reason = new ArrayList<>();
//                        for(Map.Entry<String,String> entry:vehicleTaskPrepare.getFailedReasonKeys().entrySet()){
//                            String key = entry.getKey();
//                            String value = entry.getValue();
//                            List<String> params = vehicleTaskPrepare.getFailedReasonParams().get(key);
//                            String translateValue = i18nService.getValueFromI18nByLanguage(value, UserThreadLocalManager.getUserLanguage());
//                            if(translateValue != null){
//                                if(CollectionUtils.isEmpty(params)){
//                                    params = new ArrayList<>();
//                                }
//                                List<String> reasonParam = new ArrayList<>();
//                                for(String param: params){
//                                    String translateParam = i18nService.getValueFromI18nByLanguage(param, UserThreadLocalManager.getUserLanguage());
//                                    if(translateParam == null){
//                                        translateParam = "";
//                                    }
//                                    reasonParam.add(translateParam);
//                                }
//                                FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
//                                reason.add(ft.getMessage());
//                            }
//                        }
//                        vehicleTaskPrepare.setFailedReasons(reason);
//                        vehicleTaskPrepareMap.put(vehicleCode,vehicleTaskPrepare);
//                    }
//                    taskPoolDTO.setVehicleTaskPrepares(vehicleTaskPrepareMap);
//                }
                taskPoolDTOS.add(taskPoolDTO);
            }
        }
        long finishTime = System.currentTimeMillis();
        long useFinishTime = finishTime - finishExecuteTime;
        rmsLogService.debug(siteId, "转换任务用时：" + String.valueOf(useFinishTime));
        rmsLogService.debug(siteId, "查询用时：" + String.valueOf(finishTime-startTime));
        return taskPoolDTOS;
    }

    /**
     * 获取站点在途任务
     * @param siteId
     * @param stationCode
     * @return
     */
    public List<String> getInTransitStationTask(Integer siteId,String stationCode){
        if(siteId == null || StringUtils.isEmpty(stationCode)){
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<String> taskIds = new ArrayList<>();
        Iterator<VehicleTask> vehicleTaskIterator = commonSiteMemory.getAllExecuteTask();
        while (vehicleTaskIterator.hasNext()){
            VehicleTask vehicleTask = vehicleTaskIterator.next();
            if(vehicleTask != null && vehicleTask.getActualTarget() != null){
                try {
                    Iterator<String> k = vehicleTask.getActualTarget().keySet().iterator();
                    while (k.hasNext()){
                        String key = k.next();
                        if(key != null && key.contains(Constant.stepTargetResource)){
                            Object value = vehicleTask.getActualTarget().get(key);
                            if(value instanceof String && stationCode.equals(value)){
                                taskIds.add(vehicleTask.getTaskId());
                                break;
                            }
                        }
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"统计站点[{}]任务异常:{}",stationCode,Util.getExceptionInfo(e));
                }
            }
        }
        return taskIds;
    }

    /**
     *
     * @param siteId
     * @return
     */
    public Map<String,List<String>> getAllInTransitStationTask(Integer siteId){
        if(siteId == null){
            return null;
        }

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if(layout == null){
            return null;
        }
        Map<String, Station> stationMap = MatrixMapUtil.getAllStations(layout);
        Iterator<VehicleTask> vehicleTaskIterator = commonSiteMemory.getExecuteTaskMap().values().iterator();
        Map<String,List<String>> vehicleTaskMap = new HashMap<>();
        while (vehicleTaskIterator.hasNext()){
            VehicleTask vehicleTask = vehicleTaskIterator.next();
            if(vehicleTask.getActualTarget() != null){
                Iterator<String> k = vehicleTask.getActualTarget().keySet().iterator();
                while (k.hasNext()){
                    String key = k.next();
                    if(key.contains(Constant.stepTargetResource)){
                        Object value = vehicleTask.getActualTarget().get(key);
                        if(value instanceof String && stationMap.containsKey(value)){
                            List<String> vehicleTasks = vehicleTaskMap.get(value);
                            if(vehicleTasks == null){
                                vehicleTasks = new ArrayList<>();
                            }
                            if(!vehicleTasks.contains(vehicleTask.getTaskId())){
                                vehicleTasks.add(vehicleTask.getTaskId());
                            }
                            vehicleTaskMap.put((String) value,vehicleTasks);
                        }
                    }
                }
            }
        }
        return vehicleTaskMap;
    }

    /**
     *
     * @param siteId
     * @param taskId
     * @param params
     */
    public void changeTaskParams(Integer siteId,String taskId,Map<String,Object> params){
        if(siteId == null){
            return;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(!StringUtils.isEmpty(taskId) && params != null){
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
            if(vehicleTask == null){
                vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
            }
            if(vehicleTask != null){
                vehicleTask.getRequestParams().putAll(params);
            }
        }
    }

    public TaskResourceDTO getTaskCurrentUse(Integer siteId,String taskId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
        if(vehicleTask == null){
            vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        }
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);
        if(vehicleTask != null && customTask != null){
            List<String> canUseVehicles = null;
            //任务已经绑定了小车
            //任务指定了小车
            String vehicleUniqueId = commonSiteMemory.getTaskCurrentVehicle(vehicleTask.getTaskId());
            if(vehicleUniqueId != null){
                canUseVehicles = new ArrayList<>();
                canUseVehicles.add(vehicleUniqueId);
            }else if(vehicleTask.getAppointedVehicleUniqueId() != null){
                canUseVehicles = new ArrayList<>();
                canUseVehicles.add(vehicleTask.getAppointedVehicleUniqueId());
            }else{
                canUseVehicles = new ArrayList<>();
                Map<String,VehicleScore> vehicles = taskDispatcher.findCanUseVehicles(vehicleTask,customTask,commonSiteMemory);
                if(!CollectionUtils.isEmpty(vehicles)){
                    canUseVehicles.addAll(vehicles.keySet());
                }
            }
            TaskResourceDTO taskResourceDTO = new TaskResourceDTO();
            taskResourceDTO.setTaskId(taskId);
            taskResourceDTO.setCustomTaskCode(customTask.getCode());
            if(!CollectionUtils.isEmpty(canUseVehicles)){
                for(String canUseVehicle : canUseVehicles){
                    if(canUseVehicle == null || canUseVehicle.contains("null")){
                        continue;
                    }
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(canUseVehicle);
                    if(vehicleInfo != null){
                        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                        VehicleStatus vehicleStatus = null;
                        if(vehicleWorkStatusDTO != null && vehicleWorkStatusDTO.getVehicleStatus() != null){
                            vehicleStatus = vehicleWorkStatusDTO.getVehicleStatus();
                        }
                        taskResourceDTO.createVehicleDTO(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(),vehicleService.getVehicleTypeTranslate(vehicleInfo.getSiteId(), vehicleInfo.getVehicleType()),vehicleStatus,commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel()));
                    }
                }
            }

            Map<String, CustomAction> customActions = customTask.getCustomActions();
            Map<String, CustomWaitAction> customWaits = customTask.getCustomWaits();
            //目前已有资源
            Map<String, Object> customTarget = vehicleTask.getActualTarget();
            for(int i = 0;i < customTask.getActionCodes().size();i++){
                String actionCode = customTask.getActionCodes().get(i);
                CustomAction customAction = customActions.get(actionCode);
                CustomWaitAction customWaitAction = null;
                if(customWaits != null){
                    customWaitAction = customWaits.get(actionCode);
                }

                String actionName = null;
                String paramKey = null;
                Map<String,Object> replaceParams = null;
                Map<String, AppointResource> appointResource = null;
                LockTime resourceTime = null;
                Map<String,LockTime> lockTimes = null;
                List<VehicleAction> lastActions = null;
                if(customAction != null && customAction.getTargetAction() != null){
                    actionName = customAction.getName();
                    replaceParams = customAction.getReplaceParams();
                    appointResource = customAction.getTargetAction().getTarget();
                    resourceTime = customAction.getResourceTime(customTask.getCustomExecuteSequenceMap());
                    lockTimes = customAction.getLockTimes();
                    lastActions = customAction.getTargetAction().getLastActions();
                    paramKey = customAction.getStep();
                }else if(customWaitAction != null){
                    actionName = customWaitAction.getName();
                    replaceParams = customWaitAction.getReplaceParams();
                    appointResource = customWaitAction.getWaitTaskCell();
                    paramKey = customWaitAction.getStep();
                }

                if(appointResource == null){
                    continue;
                }
                //判断是否是执行到当前目标才需要锁资源
                LockTime needLockStoreTime = null;
                LockTime needLockTargetTime = null;
                LockTime needLockLoadTime = null;
                if(lockTimes != null && lockTimes.get(Constant.STORE) != null){
                    needLockStoreTime = lockTimes.get(Constant.STORE);
                }
                if(lockTimes != null && lockTimes.get(Constant.TARGET) != null){
                    needLockTargetTime = lockTimes.get(Constant.TARGET);
                }
                if(lockTimes != null && lockTimes.get(ParamType.LOAD.toString()) != null){
                    needLockLoadTime = lockTimes.get(ParamType.LOAD.toString());
                }

                AppointResource targetResource = appointResource.get(ParamType.TARGET.toString());
                AppointResource storageResource = appointResource.get(ParamType.STORE.toString());
                AppointResource loadResource = appointResource.get(ParamType.LOAD.toString());
                //可能会重复进入prepare
                String stepResource = Constant.stepTargetResource+"-"+paramKey;
                String stepResourceType= Constant.stepTargetResourceType+"-"+paramKey;
                Object appointTarget = customTarget.get(stepResource);
                Object resourceType = customTarget.get(stepResourceType);
                if(appointTarget != null && resourceType != null){
                    String stepTargetLocation = Constant.stepTargetLocation+"-"+paramKey;
                    String stepLoad = Constant.stepLoad+"-"+paramKey;
                    String stepStorage = Constant.stepStorage+"-"+paramKey;
                    String locationId = String.valueOf(customTarget.get(stepTargetLocation));
                    LockTargetCellValue lockTarget = getCurrentTargetLock(commonSiteMemory,locationId);
                    taskResourceDTO.addLocation(actionCode,actionName,lockTarget,resourceTime,needLockTargetTime,String.valueOf(resourceType),String.valueOf(appointTarget));

                    if(loadResource != null){
                        Object o = customTarget.get(stepLoad);
                        if(o != null){
                            if(o instanceof List<?>){
                                for(Object load : (List<?>)o){
                                    if(load instanceof CustomLoadParam){
                                        CustomLoadParam fetchLoad = (CustomLoadParam)load;
                                        if(!CollectionUtils.isEmpty(fetchLoad.getTo_vehicle_storages())){
                                            addLoad(commonSiteMemory, fetchLoad.getLoadId(), taskResourceDTO,actionCode,actionName,resourceTime,needLockLoadTime);
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if(storageResource != null){
                        Object o = customTarget.get(stepStorage);
                        if(o != null){
                            if(o instanceof List<?>){
                                for(Object load : (List<?>)o){
                                    if(load instanceof CustomLoadParam){
                                        CustomLoadParam putLoad = (CustomLoadParam)load;
                                        if(!CollectionUtils.isEmpty(putLoad.getTo_storages())){
                                            String storageUniqueId = putLoad.getTo_storages().get(0);

                                            addStorage(commonSiteMemory,storageUniqueId,actionCode,actionName,taskResourceDTO,resourceTime,needLockStoreTime);

                                        }
                                    }
                                }
                            }
                        }
                    }
                }else{
                    VehicleTaskPrepare vehicleTaskPrepare = new VehicleTaskPrepare();
                    List<String> sorts = taskDispatcher.sortFindResource(appointResource,vehicleTask,actionName,actionCode,replaceParams,customTarget,vehicleTaskPrepare);
                    if(CollectionUtils.isEmpty(sorts)){
                        for(Map.Entry<String,String> entry:vehicleTaskPrepare.getFailedReasonKeys().entrySet()){
                            String key = entry.getKey();
                            String value = entry.getValue();
                            Map<String,List<String>> failedReason = vehicleTaskPrepare.getFailedReasonParams();
                            List<String> failedReasonParams = failedReason.get(key);
                            Object[] reason = null;
                            if(!CollectionUtils.isEmpty(failedReasonParams)){
                                reason = failedReasonParams.toArray();
                            }
                            throw new RMSException(ResultCode.FAILED.getCode(), value,reason);
                        }
                    }else{
                        findResource(siteId,paramKey,commonSiteMemory,vehicleTask,lastActions,appointResource,actionCode,actionName,replaceParams,customTarget,resourceTime,lockTimes,matrixMapService.getCachedActiveMapBySiteId(siteId),taskResourceDTO);
                    }
                }
            }
            return taskResourceDTO;
        }
        return null;
    }


    private void findResource(Integer siteId, String paramKey, CommonSiteMemory commonSiteMemory,
                                 VehicleTask vehicleTask,
                                 List<VehicleAction> lastActions, Map<String,AppointResource> appointResourceMap,
                                 String actionCode,String actionName,
                                 Map<String,Object> replaceParams, Map<String,Object> actualTarget,LockTime resourceTime,Map<String,LockTime> lockTime,
                                 Layout layout, TaskResourceDTO taskResourceDTO){


        List<CustomLoadParam> checkUpAndDownSort = taskBuildService.checkUpAndDownSort(siteId,Constant.NORMAL,lastActions);
        List<String> executeResource = new ArrayList<>();
        String taskId = vehicleTask.getTaskId();
        //先根据动作处理需要的资源，主要是load和storage
        for(CustomLoadParam customLoadParam : checkUpAndDownSort){
            //如果是取，就找load；如果是放，就找storage
            ParamType paramType = null;
            CustomLoadParam putLoad = null;
            CustomLoadParam fetchLoad = null;
            if(!CollectionUtils.isEmpty(customLoadParam.getTo_vehicle_storages())){
                //取载具
                paramType = ParamType.LOAD;
                fetchLoad = customLoadParam;
            }else if(!CollectionUtils.isEmpty(customLoadParam.getFrom_vehicle_storages())){
                //放载具
                paramType = ParamType.STORE;
                putLoad = customLoadParam;
            }
            AppointResource resource = appointResourceMap.get(paramType.toString());

            if(resource == null){
                String key = null;
                List<String> reason = new ArrayList<>();
                reason.add(actionCode);
                if(ParamType.LOAD.equals(paramType)){
                    key = MessageConstant.platform_task_failed_noLoadResource;
                }else{
                    key = MessageConstant.platform_task_failed_noStorageResource;
                }
                throw new RMSException(ResultCode.FAILED.getCode(), key,reason);
            }

            String type = ReplaceUtil.getResourceType(resource, null, null, replaceParams, vehicleTask.getRequestParams(), actualTarget);

            if(resource != null && type != null){
                if(type.contains(paramType.toString())){
                    getCanUseResource(actionCode,actionName,paramKey,replaceParams,actualTarget,resourceTime,lockTime,resource,fetchLoad,putLoad,vehicleTask,layout,commonSiteMemory,paramType.toString(),taskResourceDTO);
                    executeResource.add(paramType.toString());
                }else{
                    String relyType = type.split("_")[1];
                    AppointResource relyResource = appointResourceMap.get(relyType);
                    String relyResourceType = ReplaceUtil.getResourceType(relyResource, null, null, replaceParams, vehicleTask.getRequestParams(), actualTarget);
                    boolean needFind = false;
                    if(relyType.equals(ParamType.TARGET.toString())){
                        if(!relyResourceType.contains(ParamType.LOAD.toString()) && !relyResourceType.contains(ParamType.STORE.toString())){
                            needFind = true;
                        }
                    }else if(relyResourceType.contains(relyType)){
                        needFind = true;
                    }
                    if(needFind){
                        getCanUseResource(actionCode,actionName,paramKey,replaceParams,actualTarget,resourceTime,lockTime,relyResource,fetchLoad,putLoad,vehicleTask,layout,commonSiteMemory,relyType,taskResourceDTO);
                        executeResource.add(relyType);
                    }else{
                        String finalType = relyResourceType.split("_")[1];
                        AppointResource finalResource = appointResourceMap.get(finalType);
                        getCanUseResource(actionCode,actionName,paramKey,replaceParams,actualTarget,resourceTime,lockTime,finalResource,fetchLoad,putLoad,vehicleTask,layout,commonSiteMemory,finalType,taskResourceDTO);
                        executeResource.add(finalType);
                    }
                }
            }
        }

        //最后再看下还有哪个资源没处理
        if(!executeResource.contains(ParamType.LOAD.toString())){
            //没有处理载具
            AppointResource targetResource = appointResourceMap.get(ParamType.LOAD.toString());
            if(targetResource != null){
                String type = ReplaceUtil.getResourceType(targetResource, null, null, replaceParams, vehicleTask.getRequestParams(), actualTarget);
                if(type != null && type.contains(ParamType.LOAD.toString())){
                    getCanUseResource(actionCode,actionName,paramKey,replaceParams,actualTarget,resourceTime,lockTime,targetResource,null,null,vehicleTask,layout,commonSiteMemory,ParamType.LOAD.toString(),taskResourceDTO);
                }
            }
        }
        if(!executeResource.contains(ParamType.STORE.toString())){
            //没有处理储位
            AppointResource targetResource = appointResourceMap.get(ParamType.STORE.toString());
            if(targetResource != null){
                String type = ReplaceUtil.getResourceType(targetResource, null, null, replaceParams, vehicleTask.getRequestParams(), actualTarget);
                if(type != null && type.contains(ParamType.STORE.toString())){
                    getCanUseResource(actionCode,actionName,paramKey,replaceParams,actualTarget,resourceTime,lockTime,targetResource,null,null,vehicleTask,layout,commonSiteMemory,ParamType.STORE.toString(),taskResourceDTO);
                }
            }
        }
        if(!executeResource.contains(ParamType.TARGET.toString())){
            //没有处理目标资源
            AppointResource targetResource = appointResourceMap.get(ParamType.TARGET.toString());
            if(targetResource != null){
                String type = ReplaceUtil.getResourceType(targetResource, null, null, replaceParams, vehicleTask.getRequestParams(), actualTarget);
                if(type != null && !type.contains(ParamType.LOAD.toString()) && !type.contains(ParamType.STORE.toString())){
                    getCanUseResource(actionCode,actionName,paramKey,replaceParams,actualTarget,resourceTime,lockTime,targetResource,null,null,vehicleTask,layout,commonSiteMemory,ParamType.TARGET.toString(),taskResourceDTO);
                }
            }
        }
    }


    private void getCanUseResource(String code,String actionName,String paramKey,Map<String,Object> replaceParam,Map<String,Object> appointTargetMap,LockTime resourceTime,Map<String,LockTime> lockTime,
                                     AppointResource targetResource,CustomLoadParam fetchLoad,CustomLoadParam putLoad,VehicleTask vehicleTask, Layout layout,CommonSiteMemory commonSiteMemory,
                                     String resourceType,TaskResourceDTO taskResourceDTO){

        String stepResource = null;
        String stepResourceType = null;
        if(paramKey != null){
            stepResource = Constant.stepTargetResource+"-"+paramKey;
            stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
        }

        //查看当前节点所要锁的资源锁
        LockTime storeLock = null;
        LockTime targetLock = null;
        LockTime loadLock = null;
        if(lockTime != null){
            storeLock = lockTime.get(ParamType.STORE.toString());
            targetLock = lockTime.get(ParamType.TARGET.toString());
            loadLock = lockTime.get(ParamType.LOAD.toString());
        }

        //查看是否需要寻找load或载具


        //先找target的资源
        //查找当前节点使用的资源类型
        String type = ReplaceUtil.getResourceType(targetResource, stepResourceType, paramKey, replaceParam, vehicleTask.getRequestParams(), appointTargetMap);
        String modelType = targetResource.getType();

        //查找当前节点使用的资源范围
        List<String> resourceCodes = new ArrayList<>();
        List<String> codes = targetResource.getCode();
        if(CollectionUtils.isEmpty(codes) && paramKey != null){
            String replaceStepResource = "@"+stepResource;
            resourceCodes = ReplaceUtil.getActionCodes(replaceParam, vehicleTask.getRequestParams(), appointTargetMap,replaceStepResource);
        }else{
            for(String paramCode : codes){
                if(paramCode.startsWith("@")){
                    List<String> paramCodes = ReplaceUtil.getActionCodes(replaceParam, vehicleTask.getRequestParams(), appointTargetMap,paramCode);
                    if(!CollectionUtils.isEmpty(paramCodes)){
                        resourceCodes.addAll(paramCodes);
                    }
                }else{
                    resourceCodes.add(paramCode);
                }
            }
        }

        //查看当前节点是否有放载具动作
        Map<ParamType,Object> params = null;
        if(resourceType.equals(ParamType.TARGET.toString())){
            if(type.contains(ParamType.STATION.toString())){
                //获取站点
                getStations(code,actionName,resourceTime,targetLock,loadLock,storeLock,fetchLoad,putLoad,resourceCodes,commonSiteMemory,layout,modelType,taskResourceDTO);
            }else if(type.contains(ParamType.CHARGER.toString())){
                getCharger(resourceCodes,type,resourceTime,targetLock,code,actionName,layout,commonSiteMemory,taskResourceDTO);
            }else{
                getParamCellId(resourceTime,targetLock,loadLock,storeLock,fetchLoad,putLoad,resourceCodes,type,code,actionName,layout,commonSiteMemory,taskResourceDTO);
            }
        }else if(resourceType.contains(ParamType.LOAD.toString())){
            //获取pod
            getCanUseLoad(resourceTime,targetLock,loadLock,storeLock,resourceCodes,taskResourceDTO,code,actionName,type, targetResource.getParamType(), commonSiteMemory,layout);
        }else if(resourceType.contains(ParamType.STORE.toString())){
            getCanUseStorage(resourceCodes,type,code,actionName,commonSiteMemory,layout,taskResourceDTO,resourceTime,targetLock,loadLock,storeLock);
        }
    }

    public void getStations(String actionCode,String actionName,LockTime resourceTime,LockTime lockTarget,LockTime lockLoad,LockTime lockStorage,CustomLoadParam fetchLoad,CustomLoadParam putLoad,
                            List<String> codes, CommonSiteMemory commonSiteMemory,Layout layout,String modelType,TaskResourceDTO taskResourceDTO){
        List<String> stations = new ArrayList<>();
        //获取实际的货架id
        //通过优先级排序进行打分
        if(!CollectionUtils.isEmpty(codes)){
            if(modelType.contains("GROUP")){
                List<ResourceGroup> resourceGroups = new ArrayList<>();
                List<ResourceGroup> customGroups = commonSiteMemory.getCustomGroups(codes);
                if(!CollectionUtils.isEmpty(customGroups)){
                    resourceGroups.addAll(customGroups);
                }
                if(!CollectionUtils.isEmpty(resourceGroups)){
                    for(ResourceGroup resourceGroup : resourceGroups){
                        if(resourceGroup.getMembers() != null){
                            stations.addAll(resourceGroup.getMembers());
                        }

                    }
                }
            }else{
                stations.addAll(codes);
            }
        }else{
            List<Station> s = MatrixMapUtil.getAllStation(layout);
            if(!CollectionUtils.isEmpty(s)){
                List<String> stationCodes = s.stream().map(Station::getCode).collect(Collectors.toList());
                stations.addAll(stationCodes);
            }
        }
        if(!CollectionUtils.isEmpty(stations)){
            for(String stationCode : stations){
                Station station = MatrixMapUtil.getStationByStationCode(layout,stationCode);
                if(station != null){
                    String locationId = station.getStopLocationId();
                    if(locationId != null){
                        LockTargetCellValue lockTargetCellValue = getCurrentTargetLock(commonSiteMemory,locationId);
                        taskResourceDTO.addLocation(actionCode,actionName,lockTargetCellValue,resourceTime,lockTarget,ParamType.STATION.toString(),stationCode);

                        if(fetchLoad != null){
                            List<Load> loads = commonSiteMemory.getAllLoadByLocationId(locationId);
                            if(!CollectionUtils.isEmpty(loads)){
                                for(Load load :loads){
                                    addLoad(commonSiteMemory,load.getId(),taskResourceDTO,actionCode,actionName,resourceTime,lockLoad);
                                }
                            }
                        }
                        if(putLoad != null){
                            List<Storage> storages = commonSiteMemory.getStorageByLocationId(locationId);
                            if(!CollectionUtils.isEmpty(storages)){
                                for(Storage storage : storages){
                                    addStorage(commonSiteMemory,storage.getId(),actionCode,actionName,taskResourceDTO,resourceTime,lockStorage);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void getCharger(List<String> codes,String type,LockTime resourceTime,LockTime needLockTarget,String actionCode,String actionName,Layout layout,CommonSiteMemory commonSiteMemory,TaskResourceDTO taskResourceDTO) {

        List<MapCharger> mapChargers = MatrixMapUtil.getAllChargerList(layout);
        List<ChargerAvailableDTO> chargers = null;
        if(!CollectionUtils.isEmpty(codes)){
            List<String> chargerCodes = new ArrayList<>();
            if(type.contains("GROUP")){
                for(String code : codes){
                    ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(code);
                    if(resourceGroup != null && resourceGroup.getMembers() != null){
                        chargerCodes.addAll(resourceGroup.getMembers());
                    }
                }
            }else{
                chargerCodes = codes;
            }
            List<String> finalChargerCodes = chargerCodes;
            mapChargers = mapChargers.stream().filter(mapCharger -> finalChargerCodes.contains(mapCharger.getCode())).collect(Collectors.toList());
        }
        //将已有的进行距离排序
        if(!CollectionUtils.isEmpty(mapChargers)){
            for (MapCharger mapCharger : mapChargers) {
                if(mapCharger == null){
                    continue;
                }
                for(ChargerCell chargerCell : mapCharger.getChargingCells()){
                    String locationId = chargerCell.getLocationId();
                    LockTargetCellValue lockTarget = getCurrentTargetLock(commonSiteMemory,locationId);
                    taskResourceDTO.addLocation(actionCode,actionName,lockTarget,resourceTime,needLockTarget,ParamType.CHARGER.toString(), mapCharger.getCode());
                }
            }
        }
    }

    public void getParamCellId(LockTime resourceTime,LockTime targetLock,LockTime loadLock,LockTime storageLock,CustomLoadParam fetchLoad, CustomLoadParam putLoad,
                               List<String> codes, String type, String actionCode, String actionName, Layout layout,
                               CommonSiteMemory commonSiteMemory,TaskResourceDTO taskResourceDTO) {

        List<String> restCells = new ArrayList<>();
        if(!CollectionUtils.isEmpty(codes)){
            if(type.contains("GROUP")){
                for(String code : codes){
                    ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(code);
                    if(resourceGroup == null || resourceGroup.getMembers() == null){
                        continue;
                    }
                    restCells.addAll(resourceGroup.getMembers());
                }
            }else{
                //传入了指定的系统点位
                restCells.addAll(codes);
            }
        }
        if(!CollectionUtils.isEmpty(restCells)){
            for(String locationId:restCells){
                LockTargetCellValue lockTargetCellValue = getCurrentTargetLock(commonSiteMemory,locationId);
                taskResourceDTO.addLocation(actionCode,actionName,lockTargetCellValue,resourceTime,targetLock,ParamType.CELL.toString(),locationId);
                List<Load> loads = commonSiteMemory.getAllLoadByLocationId(locationId);
                if(!CollectionUtils.isEmpty(loads)){
                    for(Load load : loads){
                        addLoad(commonSiteMemory,load.getId(),taskResourceDTO,actionCode,actionName,resourceTime,loadLock);
                    }
                }
                List<Storage> storages = commonSiteMemory.getStorageByLocationId(locationId);
                if (!CollectionUtils.isEmpty(storages)) {
                    for(Storage storage : storages){
                        addStorage(commonSiteMemory,storage.getId(),actionCode,actionName,taskResourceDTO,resourceTime,storageLock);
                    }
                }else{
                    String storageId = Util.createId(commonSiteMemory.getSiteId(), ParamType.GROUND,locationId);
                    addStorage(commonSiteMemory,storageId,actionCode,actionName,taskResourceDTO,resourceTime,storageLock);
                }
            }
        }
    }

    public void getCanUseLoad(LockTime resourceTime,LockTime targetLock,LockTime loadLock,LockTime storageLock,List<String> codes,TaskResourceDTO taskResourceDTO,
                                  String actionCode,String actionName,String type,String paramType,CommonSiteMemory commonSiteMemory,Layout layout) {
        //查看是否已经拿过资源
        List<String> loads = new ArrayList<>();

        //获取实际的货架id
        //通过优先级排序进行打分
        if(!CollectionUtils.isEmpty(codes)){
            if(type.contains("GROUP")){
                List<ResourceGroup> customGroups = commonSiteMemory.getCustomGroups(codes);
                if(!CollectionUtils.isEmpty(customGroups)){
                    for(ResourceGroup resourceGroup : customGroups){
                        if(resourceGroup == null || resourceGroup.getMembers() == null){
                            continue;
                        }
                        loads.addAll(resourceGroup.getMembers());
                    }
                }
            }else {
                if(paramType != null){
                    for(String code : codes){
                        if(code.contains(paramType)){
                            loads.add(code);
                        }else{
                            loads.add(Util.createId(commonSiteMemory.getSiteId(),paramType,code));
                        }
                    }
                }else{
                    loads.addAll(codes);
                }

            }
        }
        else{
            if(paramType == null){
                loads = commonSiteMemory.getLoadMap().values().stream().map(Load::getId).collect(Collectors.toList());
            }else{
                loads = commonSiteMemory.getLoadMap().values().stream().filter(load -> paramType.equals(load.getType())).map(Load::getId).collect(Collectors.toList());
            }
        }

        if(!CollectionUtils.isEmpty(loads)){
            for(String loadId : loads){
                Load load = commonSiteMemory.getLoadById(loadId);
                if(load != null){
                    addLoad(commonSiteMemory,loadId,taskResourceDTO,actionCode,actionName,resourceTime,loadLock);
                    addStorage(commonSiteMemory,load.getStorageUniqueId(),actionCode,actionName,taskResourceDTO,resourceTime,storageLock);
                    LockTargetCellValue lockTarget = getCurrentTargetLock(commonSiteMemory,load.getLocationId());
                    taskResourceDTO.addLocation(actionCode,actionName,lockTarget,resourceTime,targetLock,ParamType.LOAD.toString(),load.getId());
                }
            }
        }

    }

    public void getCanUseStorage(List<String> codes, String modelType, String actionCode, String actionName, CommonSiteMemory commonSiteMemory,
                                 Layout layout, TaskResourceDTO taskResourceDTO,LockTime resourceTime,LockTime targetLock,LockTime loadLock,LockTime storageLock){
        //判断小车是否有容器空间


        List<String> storages = new ArrayList<>();
        //查看是否已经获取过资源


        if(!CollectionUtils.isEmpty(codes)){

            if(modelType.contains("GROUP")){
                List<ResourceGroup> customGroups = commonSiteMemory.getCustomGroups(codes);
                if(!CollectionUtils.isEmpty(customGroups)){
                    for(ResourceGroup resourceGroup : customGroups){
                        if(resourceGroup == null || resourceGroup.getMembers() == null){
                            continue;
                        }
                        storages.addAll(resourceGroup.getMembers());
                    }
                }

            }else{
                storages.addAll(codes);
            }
        }else{
            storages = commonSiteMemory.getStorageMap().values().stream().map(Storage::getId).collect(Collectors.toList());
        }
        if(!CollectionUtils.isEmpty(storages)){
            for(String storageId : storages){
                Storage storage = commonSiteMemory.getStorageById(storageId);
                if(storage != null){
                    addStorage(commonSiteMemory,storageId,actionCode,actionName,taskResourceDTO,resourceTime,storageLock);
                    LockTargetCellValue lockTarget = getCurrentTargetLock(commonSiteMemory,storage.getLocationId());
                    taskResourceDTO.addLocation(actionCode,actionName,lockTarget,resourceTime,targetLock,ParamType.STORE.toString(),storageId);
                    SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                    if(sysCell != null){
                        LockStoreCellValue lockStoreCellValue = storageLockService.getLoadsInStorage(commonSiteMemory.getSiteId(),storageId,storage.getLocationId(),sysCell.getAreaCode());
                        if(lockStoreCellValue != null){
                            addLoad(commonSiteMemory,Util.createId(commonSiteMemory.getSiteId(),lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode()),taskResourceDTO,actionCode,actionName,resourceTime,loadLock);
                        }
                    }
                }
            }
        }
    }


    public LockTargetCellValue getCurrentTargetLock(CommonSiteMemory commonSiteMemory,String locationId){
        LockTargetCellValue lockTarget = new LockTargetCellValue();
        if (locationId == null) {
            return lockTarget;
        } else {
            lockTarget.setLocationId(locationId);
            LockCell lockTargetCellValue = commonSiteMemory.getTargetCellValueMap().get(locationId);
            if (lockTargetCellValue != null) {
                lockTarget.setTaskId(lockTargetCellValue.getTaskId());
                lockTarget.setVehicleUniqueId(lockTargetCellValue.getVehicleUniqueId());
            }

            LockCell vehicleTarget = commonSiteMemory.getVehicleTargetCellMap().get(locationId);
            if (vehicleTarget != null && vehicleTarget.getVehicleUniqueId() != null) {
                String vehicleUniqueId = vehicleTarget.getVehicleUniqueId();
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                if (vehicleInfo != null) {
                    lockTarget.setVehicleCode(vehicleInfo.getVehicleCode());
                    lockTarget.setVehicleType(vehicleInfo.getVehicleType());
                    lockTarget.setVehicleModel(vehicleInfo.getVehicleModel());
                    lockTarget.setVehicleUniqueId(vehicleUniqueId);
                }
            }

            return lockTarget;
        }
    }

    public void addLoad(CommonSiteMemory commonSiteMemory,String loadId,TaskResourceDTO taskResourceDTO,String actionCode,String actionName,LockTime resourceTime,LockTime needLockLoadTime){
        Load load = commonSiteMemory.getLoadById(loadId);
        if(load == null){
            return;
        }
        String loadTask = commonSiteMemory.getLoadLockMap().get(loadId);
        List<VehicleInfo> infos = commonSiteMemory.getVehicleInfoMap().values().stream().filter(vehicle-> {
            if(load.getLocationId().equals(vehicle.getCurrentLocationId())){
                List<Container> containers = vehicle.getContainers();
                if(containers != null){
                    for(Container container : containers){
                        if(loadId.equals(container.getLoadUniqueId())){
                            return true;
                        }
                    }
                }
            }
            return false;
        }).collect(Collectors.toList());
        String vehicleUniqueId = null;
        if(infos.size() > 0){
            vehicleUniqueId = infos.get(0).getId();
        }
        String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE;
        String storageId = load.getStorageUniqueId();
        String storageCode = null;
        String storageType = null;
        if(!StringUtils.isEmpty(storageId)){
            Storage storage = commonSiteMemory.getStorageById(storageId);
            if(storage != null){
                storageCode = storage.getCode();
                storageType = i18nService.getValueFromI18n(storageKey+storage.getStorageType().toString());
            }else if(storageId.contains(ParamType.GROUND.toString())){
                int index = storageId.indexOf(ParamType.GROUND.toString());
                storageCode = storageId.substring(1+index+ParamType.GROUND.toString().length());
                storageType = i18nService.getValueFromI18n(storageKey+ParamType.GROUND.toString());
            }
        }
        LoadType loadType = commonSiteMemory.getLoadType(load.getType());
        taskResourceDTO.addLoad(actionCode,actionName,load.getLocationId(),vehicleUniqueId,storageId,storageCode,storageType,loadId,load.getLoadCode(),i18nService.getValueFromI18n(loadType.getName()),loadTask,resourceTime,needLockLoadTime);
    }

    public void addStorage(CommonSiteMemory commonSiteMemory,String storageId,String actionCode,String actionName,TaskResourceDTO taskResourceDTO,LockTime resourceTime,LockTime needLockStoreTime){
        Storage storage = commonSiteMemory.getStorageById(storageId);
        String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE;
        String locationId = null;
        String storageCode = null;
        String storageType = null;
        if(storage != null){
            locationId = storage.getLocationId();
            storageCode = storage.getCode();
            storageType = storage.getStorageType();
        }else if(storageId != null && storageId.contains(ParamType.GROUND.toString())){
            int index = storageId.indexOf(ParamType.GROUND.toString());
            locationId = storageId.substring(1+index+ParamType.GROUND.toString().length());
            storageCode = locationId;
            storageType = ParamType.GROUND.toString();
        }
        if(locationId != null){
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
            SysCell sysCell = layout.getSysCellMap().get(locationId);
            if(sysCell != null){
                String loads = storageLockService.getLoadIdsInStorage(commonSiteMemory.getSiteId(),storageId,locationId,sysCell.getAreaCode());
                taskResourceDTO.addStorage(actionCode,actionName,Arrays.asList(loads),storageId,storageCode,i18nService.getValueFromI18n(storageKey+storageType),storageLockService.getTaskByStorage(commonSiteMemory.getSiteId(),storageId,locationId,sysCell.getAreaCode()),resourceTime,needLockStoreTime);
            }
        }
    }

    /**
     * 推送任务状态改变
     *
     * @param vehicleTask
     */
    public void sendTaskStatusChange(VehicleTask vehicleTask, TaskStatus taskStatus) {
        Integer siteId = null;
        String vehicleCode;
        String vehicleType;
        String taskId = null;
        String taskType;
        List<String> loads;
        Integer loadAngle;
        String targetLocationId;
        Integer currentStepId = null;
        Boolean isReleased = null;
        String vehicleModel = null;
        try {
            if (vehicleTask == null) {
                rmsLogService.error(siteId, "vehicleTask均为空,taskStatus{}", taskStatus);
                return;
            }



            siteId = vehicleTask.getSiteId();
            vehicleCode = vehicleTask.getCurrentVehicleCode();
            vehicleType = vehicleTask.getVehicleType();
            taskId = vehicleTask.getTaskId();
            taskType = vehicleTask.getVehicleTaskType();
            loads = vehicleTask.getLoads();
            loadAngle = vehicleTask.getLoadAngle();
            targetLocationId = vehicleTask.getTargetLocationId();
            isReleased = vehicleTask.getIsReleased();
            currentStepId = vehicleTask.getCurrentStepId();

            VehicleInfo vehicleInfo = null;
            if (vehicleCode != null) {
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId,vehicleTask.getVehicleModel(),vehicleCode));
            }

            TaskProcess taskProcess = null;
            List<Object> arguments = null;
            switch (taskStatus){
                case New:
                    taskProcess = TaskProcess.SUBMIT;
                    break;
                case Cancelled:
                    taskProcess = TaskProcess.CANCELLED;
                    break;
                case Finished:
                    taskProcess = TaskProcess.FINISH;
                    arguments = new ArrayList<>();
                    arguments.add(vehicleTask.getCurrentStepId());
                    arguments.add(vehicleTask.getCurrentActionCode());
                    break;
                case Wait:
                    taskProcess = TaskProcess.WAIT;
                    break;
                default:
                    break;
            }
            if(taskProcess != null){
                formatTaskLog(vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType(),vehicleTask.getVehicleModel(),vehicleTask.getSiteId(),taskProcess.toString(),taskProcess.getName(),taskProcess.getDesc(),arguments);
            }


            TaskStatusChangeDTO taskStatusChangeDTO = new TaskStatusChangeDTO();
            taskStatusChangeDTO.setSiteId(siteId);
            taskStatusChangeDTO.setVehicleCode(vehicleCode);
            taskStatusChangeDTO.setVehicleType(vehicleType);
            taskStatusChangeDTO.setVehicleModel(vehicleTask.getVehicleModel());
            taskStatusChangeDTO.setTaskId(taskId);
            taskStatusChangeDTO.setTaskType(taskType);
            taskStatusChangeDTO.setTaskStatus(taskStatus.toString());
            taskStatusChangeDTO.setLoads(loads);
            taskStatusChangeDTO.setLoadAngle(loadAngle);
            taskStatusChangeDTO.setTargetLocationId(targetLocationId);
            taskStatusChangeDTO.setCurrentStepId(currentStepId);
            taskStatusChangeDTO.setIsReleased(isReleased);
            if (vehicleInfo == null) {
                rmsLogService.info(siteId, "推送状态改变时未查询到小车信息,robotId[{}],taskId:[{}]", vehicleCode, taskId);
            } else {
                vehicleModel = vehicleInfo.getVehicleModel();
                taskStatusChangeDTO.setCurrentLocationId(vehicleInfo.getCurrentLocationId());
                taskStatusChangeDTO.setBattery(vehicleInfo.getBattery());
            }
            rmsLogService.debug(siteId, "发送了任务状态改变通知{}", Util.GSON.toJson(taskStatusChangeDTO));
            //转换为json 格式发送
            messagePub.sendString(Util.GSON.toJson(taskStatusChangeDTO), MQConstant.TASK_STATUS_CHANGE);

            //推送webhook
            TaskDetailPushDTO taskDetailPushDTO = new TaskDetailPushDTO();
            taskDetailPushDTO.setTaskId(taskId);
            taskDetailPushDTO.setCustomName(vehicleTask.getCustomName());
            taskDetailPushDTO.setCustomCode(vehicleTask.getCustomCode());
            taskDetailPushDTO.setLoads(vehicleTask.getLoads());
            taskDetailPushDTO.setTaskStatus(vehicleTask.getTaskStatus());
            taskDetailPushDTO.setCustomOrderCode(vehicleTask.getCustomOrderCode());
            taskDetailPushDTO.setCreatedByUser(vehicleTask.getCreatedByUser());
            taskDetailPushDTO.setCreateTime(vehicleTask.getCreateTime());
            taskDetailPushDTO.setLoadType(vehicleTask.getLoadType());
            taskDetailPushDTO.setCurrentVehicleCode(vehicleTask.getCurrentVehicleCode());
            taskDetailPushDTO.setVehicleType(vehicleTask.getVehicleType());
            taskDetailPushDTO.setVehicleModel(vehicleTask.getVehicleModel());
            taskDetailPushDTO.setUpdatedByUser(vehicleTask.getUpdatedByUser());
            taskDetailPushDTO.setUpdateTime(vehicleTask.getUpdateTime());
            List<SubTaskPushDTO> subTaskPushDTOList = new ArrayList<>();
            Map<Integer, Map<String, PathTaskDTO>> vehicleStepTaskList = vehicleTask.getVehicleStepTasks();
            Map<String, Object> actualTarget = vehicleTask.getActualTarget();
            if (!CollectionUtils.isEmpty(vehicleStepTaskList)){
                for (Integer stepIndex : vehicleStepTaskList.keySet()){
                    Map<String, PathTaskDTO> pathActionTaskMap = vehicleStepTaskList.get(stepIndex);
                    for(String taskCode : pathActionTaskMap.keySet()){
                        PathTaskDTO pathActionTask = pathActionTaskMap.get(taskCode);
                        String paramKey = pathActionTask.getParamKey();
                        SubTaskPushDTO subTaskPushDTO = new SubTaskPushDTO();
                        subTaskPushDTO.setSubTaskStatus(pathActionTask.getTaskStatus());
                        subTaskPushDTO.setSubTaskName(pathActionTask.getCustomName());
                        subTaskPushDTO.setSubTaskUpdateTime(pathActionTask.getUpdateTime());
                        subTaskPushDTO.setTargetCell(pathActionTask.getTargetLocationId());
                        Object loadResource = actualTarget.get(Constant.stepLoad + "-" + paramKey);
                        if(loadResource != null){
                            List<String> loadIds = new ArrayList<>();
                            if (loadResource instanceof ArrayList<?>){
                                for (Object obj : (List<?>)loadResource){
                                    CustomLoadParam customLoadParam = CustomLoadParam.class.cast(obj);
                                    loadIds.add(customLoadParam.getLoadId());
                                }
                                subTaskPushDTO.setLoad(loadIds);
                            }
                        }
                        Object storageResource = actualTarget.get(Constant.stepStorage + "-" + paramKey);
                        if (storageResource != null){
                            if (storageResource instanceof ArrayList<?>){
                                List<String> storageIds = new ArrayList<>();
                                for (Object storageInfoObj : (List<?>)storageResource){
                                    CustomLoadParam customLoadParam = CustomLoadParam.class.cast(storageInfoObj);
                                    String storageId = customLoadParam.getStorageId();
                                    storageIds.add(storageId.substring(storageId.lastIndexOf("_") + 1));
                                }
                                subTaskPushDTO.setStorage(storageIds);
                            }
                        }
                        subTaskPushDTOList.add(subTaskPushDTO);
                    }
                }
            }

            taskDetailPushDTO.setSubTaskList(subTaskPushDTOList);
            //发送webHook
            rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_TASK_DETAIL.toString(), new WebHookMessage(taskDetailPushDTO), taskId,
                    vehicleCode, vehicleType, vehicleModel);
            //通过webHook推送别人信息
            webHookPushService.pushTaskStatusChange(vehicleTask, taskStatus);
        } catch (Exception e) {
            rmsLogService.warn(siteId, "任务状态消息推送发生异常,taskId:{},异常信息:{}", taskId, Util.getExceptionInfo(e));
        }
    }

    /**
     * 小车任务是否可以被打断
     * @param useRestVehicle
     * @param vehicleInfo
     * @param commonSiteMemory
     * @return
     */
    public boolean checkVehicleCanInterrupter(boolean useRestVehicle,VehicleInfo vehicleInfo,CommonSiteMemory commonSiteMemory){
        if(vehicleInfo != null){
            String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
            if(!StringUtils.isEmpty(taskId)){
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                if(vehicleTask != null){
                    String currentActionCode = vehicleTask.getCurrentActionCode();
                    if(currentActionCode != null) {
                        CustomTask restTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
                        if (restTask != null && restTask.getCustomActions() != null) {
                            CustomInterrupter canInterrupter = null;
                            if(restTask.getCustomActions() != null){
                                CustomAction customAction = restTask.getCustomActions().get(currentActionCode);
                                if(customAction != null){
                                    canInterrupter = customAction.getCanInterrupter();
                                }
                            }
                            if(canInterrupter == null && restTask.getCustomWaits() != null){
                                CustomWaitAction customWaitAction = restTask.getCustomWaits().get(currentActionCode);
                                if(customWaitAction != null){
                                    canInterrupter = customWaitAction.getCanInterrupter();
                                }
                            }
                            if(canInterrupter == null && restTask.getCustomPreActions() != null){
                                CustomAction customAction = restTask.getCustomPreActions().get(currentActionCode);
                                if(customAction != null){
                                    canInterrupter = customAction.getCanInterrupter();
                                }
                            }

                            if (canInterrupter != null && !CustomInterrupter.Not.equals(canInterrupter)) {
                                if(CustomInterrupter.NoLoad.equals(canInterrupter)){
                                    List<Container> containers = vehicleInfo.getContainers();
                                    boolean flag = true;
                                    for(Container container : containers){
                                        if (container.getLoadCode()!=null && !"0".equals(container.getLoadCode())){
                                            flag = false;
                                            break;
                                        }
//                                        if(Util.checkLoadIsTrue(container.getLoadUniqueId())){
//                                            flag = false;
//                                            break;
//                                        }
                                    }
                                    if(flag){
                                        return true;
                                    }
                                }else{
                                    return true;
                                }
                            }
                        }
                    }
                    if(useRestVehicle && VehicleTaskType.RUN_TO_REST.toString().equals(vehicleTask.getVehicleTaskType())){
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 恢复暂停任务
     * @param siteId
     * @param taskId
     */
    public void resumePauseTask(Integer siteId,String taskId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask pauseTask = commonSiteMemory.getTaskFromExecute(taskId);
        if(pauseTask != null){
            String vehicleUniqueId = Util.createId(siteId, pauseTask.getVehicleModel(), pauseTask.getCurrentVehicleCode());
            PauseActionDTO vehiclePauseAction = commonSiteMemory.getPauseActionByVehicleUniqueId(vehicleUniqueId);
            if(vehiclePauseAction != null){
                vehiclePauseAction.setIsPauseEnd(true);
            }
            commonSiteMemory.getPauseTaskMap().remove(taskId);
            PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(pauseTask.getCurrentVehicleCode(), pauseTask.getVehicleModel());
            if(pathActionTask != null && TaskStatus.Pause.equals(pathActionTask.getTaskStatus())){
                pathActionTask.setTaskStatus(TaskStatus.Executing);
            }
        }
    }


    /**
     * 指定小车所有可以休息的点位，如果小车当前点位已经是可休息的，也会一起返回
     *
     * @param vehicleTask
     * @return
     */
    public List<String> getRestStoreCells(VehicleInfo vehicleInfo, VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, Layout layout, String scopeCode, SysCell currentCell) {
        List<String> restTargets = new ArrayList<>();
        Object restTargetObject = formTemplateService.getParamValue(commonSiteMemory.getSiteId(), "all", "restTarget");
        if (null != restTargetObject) {
            if (restTargetObject instanceof ArrayList<?>) {
                for (Object o : (List<?>) restTargetObject) {
                    String restTarget = String.class.cast(o);
                    if(!restTargets.contains(restTarget)){
                        restTargets.add(restTarget);
                    }
                }
            }
        }
        if(!CollectionUtils.isEmpty(restTargets)){
            //1-有载具的深层储位；2-有载具的通用储位；3-无载具的深层储位；4-无载具的通用储位
            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
            if(!CollectionUtils.isEmpty(vehicleInfo.getContainers())){
                long count = vehicleInfo.getContainers().stream().filter(container -> container.getLoadUniqueId() != null).count();
                if(count <= 0){
                    //将存储点拉出来
                    //todo
                    Map<String, StoreCellDTO> storeCellDTOMap = null;
                    if(!CollectionUtils.isEmpty(storeCellDTOMap)){
                        List<StoreCellDTO> storeCellDTOList = new ArrayList<>(storeCellDTOMap.values());
                        List<String> tempLockCellId = commonSiteMemory.getTemporaryLockCellsWhichNotLockedByVehicle(vehicleInfo);

                        List<String> loadLocations = commonSiteMemory.getLoadStorageLockMap().values().stream().filter(lockStoreCellValue -> lockStoreCellValue.getLocationId() != null && ParamType.GROUND.toString().equals(lockStoreCellValue.getStorageType())).map(LockStoreCellValue::getLocationId).collect(Collectors.toList());

                        List<String> restStorage = storeCellDTOList.stream().filter(item -> {
                            boolean existPod = loadLocations.contains(item.getLocationId());
                            if(StoreCellType.DEEP.equals(item.getStoreCellType())){
                                if ((!restTargets.contains("1") || !existPod) && (!restTargets.contains("3") || existPod)) {
                                    return false;
                                }
                            }else{
                                if ((!restTargets.contains("2") || !existPod) && (!restTargets.contains("4") || existPod)) {
                                    return false;
                                }
                            }
                            return !tempLockCellId.contains(item.getLocationId());
                        }).sorted((p2, p1) -> {
                            SysCell cell1 = layout.getSysCellMap().get(p1.getLocationId());
                            SysCell cell2 = layout.getSysCellMap().get(p2.getLocationId());
                            boolean p1ExistPod = loadLocations.contains(cell1.getLocationId());
                            boolean p2ExistPod = loadLocations.contains(cell2.getLocationId());
                            Integer distance1 = MatrixMapUtil.getCellDistance(currentCell, cell1);
                            Integer distance2 = MatrixMapUtil.getCellDistance(currentCell, cell2);
                            if(p1ExistPod){
                                if(p2ExistPod){
                                    if (ObjectUtils.nullSafeEquals(p1.getStoreCellType(), p2.getStoreCellType())) {
                                        return distance2 -distance1;
                                    } else if (StoreCellType.NORMAL.equals(p1.getStoreCellType())) {
                                        return -1;
                                    } else if (StoreCellType.DEEP_OUT.equals(p1.getStoreCellType())) {
                                        if (StoreCellType.NORMAL.equals(p2.getStoreCellType())) {
                                            return 1;
                                        } else {
                                            return -1;
                                        }
                                    } else {
                                        return 1;
                                    }
                                }else{
                                    return 1;
                                }
                            }else{
                                if(p2ExistPod){
                                    return -1;
                                }else{
                                    if (ObjectUtils.nullSafeEquals(p1.getStoreCellType(), p2.getStoreCellType())) {
                                        return distance2 - distance1;
                                    } else if (StoreCellType.NORMAL.equals(p1.getStoreCellType())) {
                                        return -1;
                                    } else if (StoreCellType.DEEP_OUT.equals(p1.getStoreCellType())) {
                                        if (StoreCellType.NORMAL.equals(p2.getStoreCellType())) {
                                            return 1;
                                        } else {
                                            return -1;
                                        }
                                    } else {
                                        return 1;
                                    }
                                }
                            }
                        }).map(StoreCellDTO::getLocationId).collect(Collectors.toList());
                        return restStorage;
                    }
                }
            }
        }
        return null;
    }


    public boolean checkVehicleIsEmpty(List<CustomLoadParam> loadParams){
        if(!CollectionUtils.isEmpty(loadParams)){
            for(CustomLoadParam customLoadParam : loadParams){
                if(customLoadParam != null && !StringUtils.isEmpty(customLoadParam.getLoadCode()) && !"0".equals(customLoadParam.getLoadCode())){
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * 任务失败记录任务日志
     * @param actionCode
     * @param vehicleTask
     * @param vehicleInfo
     */
    public void buildPathFailed(String actionCode,VehicleTask vehicleTask,VehicleInfo vehicleInfo,String targetLocationId,String scopeCode,String targetScopeCode,boolean build){
        boolean recoverTaskFailedLog = formTemplateService.getParamValue(vehicleTask.getSiteId(), "All", "recoverTaskFailedLog", false);
        if(recoverTaskFailedLog){
            String logName = null;
            String logDesc = null;
            if(build){
                logName = "buildPathFailed";
                logDesc = "wcs.taskException.task.buildPathFailed";
            }else{
                logName = "findPathFailed";
                logDesc = "wcs.taskException.task.taskPathError";
            }
            Integer siteId = vehicleTask.getSiteId();
            String taskId = vehicleTask.getTaskId();
            String vehicleCode = vehicleTask.getCurrentVehicleCode();
            String locationId = vehicleInfo.getCurrentLocationId();
            String logId = vehicleInfo.getId()+"-"+logName;
            Integer step = vehicleTask.getCurrentStepId();
            if(step == null){
                step = 0;
            }

            List<TaskLog> taskLogs = taskLogRepository.findAllBySiteIdAndTaskIdAndLocationIdAndLogIdAndVehicleCode(siteId,taskId,locationId,logId,vehicleCode);
            TaskLog taskLog = new TaskLog();
            if(!CollectionUtils.isEmpty(taskLogs)){
                for(TaskLog log : taskLogs){
                    List<AdditionalInfo> detail = log.getDetail();
                    if(!CollectionUtils.isEmpty(detail)){
                        Integer finalStep = step;
                        long count = detail.stream().filter(additionalInfo -> {
                            if("step".equals(additionalInfo.getKey())
                                    && String.valueOf(finalStep).equals(additionalInfo.getValue())){
                                return true;
                            }
                            return "actionCode".equals(additionalInfo.getKey()) && actionCode.equals(additionalInfo.getValue());
                        }).count();
                        if(count >= 2){
                            taskLog = log;
                            break;
                        }
                    }
                }
            }
            if(StringUtils.isEmpty(taskLog.getId())){
                //当前是新增
                taskLog.setSiteId(siteId);
                taskLog.setTaskId(taskId);
                taskLog.setVehicleCode(vehicleCode);
                taskLog.setVehicleType(vehicleInfo.getVehicleType());
                taskLog.setVehicleModel(vehicleInfo.getVehicleModel());
                taskLog.setLocationId(locationId);
                taskLog.setLogType(LogType.SYSTEM);
                taskLog.setLogLevel(LogLevel.INFO);
                taskLog.setLogId(logId);
                taskLog.setLogName(logName);
                List<AdditionalInfo> additionalInfos = new ArrayList<>();
                AdditionalInfo additionalInfo = new AdditionalInfo();
                additionalInfo.setKey("step");
                additionalInfo.setValue(String.valueOf(step));
                additionalInfos.add(additionalInfo);
                AdditionalInfo count = new AdditionalInfo();
                count.setKey("count");
                additionalInfos.add(count);
                AdditionalInfo action = new AdditionalInfo();
                action.setKey("actionCode");
                action.setValue(actionCode);
                additionalInfos.add(action);
                taskLog.setDetail(additionalInfos);
                taskLog.setDescription(logDesc);
                taskLog.setOperator("system");
                taskLog.setArguments(Arrays.asList(vehicleCode, taskId, step, scopeCode, targetScopeCode,locationId,targetLocationId).toArray());
            }
            List<AdditionalInfo> additionalInfos = taskLog.getDetail();
            for(AdditionalInfo additionalInfo : additionalInfos){
                if("count".equals(additionalInfo.getKey())){
                    String count = additionalInfo.getValue();
                    if(StringUtils.isEmpty(count)){
                        count = "0";
                    }
                    additionalInfo.setValue(String.valueOf(Integer.parseInt(count)+1));
                    break;
                }
            }
            taskLog.setUpdateTime(LocalDateTime.now());
            taskLogRepository.save(taskLog);
        }
    }

    public void formatTaskLog(String taskId,String vehicleCode,String vehicleType,String vehicleModel,
                              Integer siteId,String logId,String logName,String description,List<Object> arguments){
        try{
            TaskLog taskLog = new TaskLog(taskId,siteId,vehicleCode,vehicleModel,vehicleType,LogType.SYSTEM,logId,logName,description,LogLevel.INFO,"system",arguments);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if(TaskProcess.FINISH.toString().equals(logId) || TaskProcess.CANCELLED.toString().equals(logId)){
                //任务完成
                TaskLog result = commonSiteMemory.getTaskLogs().remove(taskId);
                if(result != null && !logId.equals(result.getLogId())){
                    taskLogRepository.save(result);
                }
                taskLogRepository.save(taskLog);
            }else{
                TaskLog result = commonSiteMemory.getTaskLogs().putIfAbsent(taskId,taskLog);
                if(result != null && !logId.equals(result.getLogId())){
                    taskLogRepository.save(result);
                }
                commonSiteMemory.getTaskLogs().put(taskId,taskLog);
            }
        }catch (Exception e){
            rmsLogService.error(siteId,e,e.getMessage());
        }
    }

    public boolean checkParser(String parser,CommonSiteMemory commonSiteMemory,String taskId,Map<String,Object> params){
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
        if(vehicleTask == null){
            vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        }
        VehicleInfo vehicleInfo = null;
        Map<String,Object> requestParams = null;
        if(vehicleTask != null){
            vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
            requestParams = vehicleTask.getRequestParams();
        }

        boolean flag = false;
        SimpleBindings simpleBindings = new SimpleBindings();
        simpleBindings.put("requestParams",requestParams);
        simpleBindings.put("vehicle",vehicleInfo);
        simpleBindings.put("log",rmsLogService);
        simpleBindings.put("vehicleTask",vehicleTask);
        simpleBindings.put("commonSiteMemory",commonSiteMemory);
        if (parser.startsWith("@")){
            List<String> results = ReplaceUtil.getActionCodes(null, requestParams, params, parser);
            if(!CollectionUtils.isEmpty(results)){
                for(String result : results){
                    String expression = Util.getExpression(result,requestParams);
                    try {
                        Object o = nashornService.runScript(expression,simpleBindings);
                        if(o instanceof Boolean){
                            flag = (Boolean)o;
                            if(flag){
                                break;
                            }
                        }
                    } catch (ScriptException e) {
                        rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]执行js\n{}\n\n 绑定参数:\n requestParams: {}\n vehicle: {}\n vehicleTask: {}\n commonSiteMemory: {}\n 发生异常:{}",vehicleTask.getTaskId(),
                                expression,
                                toJsonSafe(requestParams),
                                toJsonSafe(vehicleInfo),
                                toJsonSafe(vehicleTask),
                                toJsonSafe(commonSiteMemory),
                                Util.getExceptionInfo(e));
                    }
                }
            }
        } else {
            String expression = Util.getExpression(parser,vehicleTask.getRequestParams());
            try {
                Object o = nashornService.runScript(expression,simpleBindings);
                if(o instanceof Boolean){
                    flag = (Boolean)o;
                }
                return flag;
            } catch (ScriptException e) {
                rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]执行js\n{}\n\n 绑定参数:\n requestParams: {}\n vehicle: {}\n vehicleTask: {}\n commonSiteMemory: {}\n 发生异常:{}",vehicleTask.getTaskId(),
                        expression,
                        toJsonSafe(requestParams),
                        toJsonSafe(vehicleInfo),
                        toJsonSafe(vehicleTask),
                        toJsonSafe(commonSiteMemory),
                        Util.getExceptionInfo(e));
            }
        }
        return false;
    }

//    private static String toJsonSafe(Object obj) {
//        try {
//            return new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(obj);
//        } catch (Exception e) {
//            return "无法序列化对象: " + obj.getClass().getName();
//        }
//    }

    private static final ObjectMapper SAFE_MAPPER = new ObjectMapper()
            .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .setSerializationInclusion(JsonInclude.Include.NON_NULL)
            .addHandler(new DeserializationProblemHandler() {})
            .enable(SerializationFeature.INDENT_OUTPUT);

    public static String toJsonSafe(Object obj) {
        try {
            return SAFE_MAPPER.writeValueAsString(obj);
        } catch (Exception e1) {
            try {
                return ReflectionToStringBuilder.toString(obj);
            } catch (Exception e2) {
                return "[无法解析对象: " + obj.getClass().getName() + "]";
            }
        }
    }

    public String getStepResource(CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,String actionCode,Map<String,Object> appointTarget,ParamType paramType){
        String stepResource = null;
        String stepResourceType = null;
        String paramKey = null;
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
        CustomAction customAction = customTask.getCustomActions().get(actionCode);
        if(customAction != null){
            paramKey = customAction.getStep();
        }else if(customTask.getCustomWaits() != null && customTask.getCustomWaits().containsKey(actionCode)){
            paramKey = customTask.getCustomWaits().get(actionCode).getStep();
        }
        if(paramKey != null){
            stepResource = Constant.stepTargetResource+"-"+paramKey;
            stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
        }else{
            stepResource = actionCode+"_id";
            stepResourceType = actionCode+"_type";
        }
        Object resourceType = appointTarget.get(stepResourceType);
        if(resourceType != null && paramType.toString().equals(String.valueOf(resourceType)) && appointTarget.get(stepResource) != null){
            return String.valueOf(appointTarget.get(stepResource));
        }
        return null;
    }

    private PathActionTask createPath(PathActionTask pathActionTask,PathActionTask actionTask){
        if(actionTask == null){
            actionTask = pathActionTask;
        }else{
            if(!CollectionUtils.isEmpty(pathActionTask.getOrderNodes())){
                List<OrderNode> oldNodes = actionTask.getOrderNodes();
                List<OrderEdge> oldEdges = actionTask.getOrderEdges();

                List<OrderNode> orderNodes = new ArrayList<>();
                if(!CollectionUtils.isEmpty(oldNodes)){
                    orderNodes.addAll(oldNodes);
                }
                if(orderNodes.size()>1){
                    OrderNode orderNode = orderNodes.get(orderNodes.size()-1);
                    OrderNode nextNode = null;
                    if(pathActionTask.getOrderNodes() != null){
                        nextNode = pathActionTask.getOrderNodes().get(0);
                    }
                    if(nextNode != null && orderNode.getNodeId().equals(nextNode.getNodeId())){
                        //历史最后一个和当前的开始是同一个点
                        if(orderNode.getActions() != null){
                            List<VehicleAction> vehicleActions = nextNode.getActions();
                            if(CollectionUtils.isEmpty(vehicleActions)){
                                nextNode.setActions(orderNode.getActions());
                            }else{
                                vehicleActions.addAll(0,orderNode.getActions());
                                nextNode.setActions(vehicleActions);
                            }
                        }
                        orderNodes.remove(orderNodes.size()-1);
                    }
                }
                if(pathActionTask.getOrderNodes() != null){
                    orderNodes.addAll(pathActionTask.getOrderNodes());
                }
                for(OrderNode orderNode : orderNodes){
                    List<VehicleAction> actions = orderNode.getActions();
                    for (VehicleAction vehicleAction : actions){
                        vehicleAction.setActionDescription(actionParamService.getVehicleActionDesc(vehicleAction));
                    }
                }
                pathActionTask.setOrderNodes(orderNodes);

                List<OrderEdge> orderEdges = new ArrayList<>();
                if(!CollectionUtils.isEmpty(oldEdges)){
                    orderEdges.addAll(oldEdges);
                }
                if(!CollectionUtils.isEmpty(pathActionTask.getOrderEdges())){
                    orderEdges.addAll(pathActionTask.getOrderEdges());
                }
                for(OrderEdge orderEdge : orderEdges){
                    List<VehicleAction> actions = orderEdge.getActions();
                    if(!CollectionUtils.isEmpty(actions)){
                        for (VehicleAction vehicleAction : actions){
                            vehicleAction.setActionDescription(actionParamService.getVehicleActionDesc(vehicleAction));
                        }
                    }
                }
                pathActionTask.setOrderEdges(orderEdges);
                actionTask = pathActionTask;
            }
        }
        return actionTask;
    }
}
