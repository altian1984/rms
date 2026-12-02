package com.dao.task;


import com.dao.charger.entity.ChargeRecord;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.entity.ChargingStrategyType;
import com.dao.charger.entity.ChargingStrategyValue;
import com.dao.charger.service.ChargeRecordService;
import com.dao.charger.service.ChargerService;
import com.dao.charger.service.ChargingStrategyService;
import com.dao.charger.service.IdleHoursStrategyService;
import com.dao.common.SortType;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.memory.GlobalMemory;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.charger.ChargerMessage;
import com.dao.scene.charger.VehicleChargeService;
import com.dao.scene.custom.CustomTaskDispatcher;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.custom.entity.*;
import com.dao.simulator.service.SimulatorConfigService;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.dto.PrepareResourceDTO;
import com.dao.task.dto.PrepareTaskDTO;
import com.dao.task.dto.TaskTimeDTO;
import com.dao.task.entity.*;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.PathActionTaskRepository;
import com.dao.traffic.TrafficService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleService;
import com.dao.vehicle.service.VehicleStatusService;
import com.dao.vertx.VerticleService;
import com.google.gson.reflect.TypeToken;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

@Slf4j
@Component
public class AbstractTaskPoolHandler implements TaskPoolHandler {

    private RMSLogService rmsLogService;

    @Autowired
    private void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected TaskFailedReasonService taskFailedReasonService;

    @Autowired
    protected MatrixMapService mapService;

    @Autowired
    protected TaskService taskService;

    @Autowired
    protected CustomTaskDispatcher customTaskDispatcher;

    @Autowired
    protected TaskLimiterService taskLimiterService;

    @Autowired
    protected TaskStrategyService taskStrategyService;

    @Autowired
    protected IdleHoursStrategyService idleHoursStrategyService;

    @Autowired
    protected ChargingStrategyService chargingStrategyService;

    @Autowired
    protected FormTemplateService formTemplateService;

    @Autowired
    protected ChargerService chargerService;

    @Autowired
    protected AdapterVehicleService adapterVehicleService;

    @LazyInjectOnce
    protected CustomTaskService customTaskService;

    @Autowired
    protected VehicleService vehicleService;

    @Autowired
    protected TrafficService trafficService;

    @Autowired
    protected ChargeRecordService chargeRecordService;

    @Autowired
    protected PathActionTaskRepository pathActionTaskRepository;

    @Autowired
    protected CommonSiteMemoryService commonSiteMemoryService;

    @Autowired
    protected VerticleService verticleService;

    protected TaskHandlerBase taskHandlerBase(VehicleTask vehicleTask) {
        String item = vehicleTask.getItem();
        TaskHandlerBase taskHandlerBase = null;
        if(item != null){
            taskHandlerBase = SpringUtil.getBeanByName(Constant.VEHICLE_TASK+item,TaskHandlerBase.class);
        }
        if(taskHandlerBase == null){
            taskHandlerBase = (TaskHandlerBase) SpringUtil.getBean(Constant.VEHICLE_TASK+VehicleTaskType.CUSTOM.toString());
        }
        return taskHandlerBase;
    }

    @Override
    public void doPrepare(CommonSiteMemory commonSiteMemory) {
        Integer siteId = commonSiteMemory.getSiteId();
        String currentTaskId = null;
        VehicleTask vehicleTask;

        long prePareStart = System.currentTimeMillis();
        try {
            //刷新pipeline队列
            //1, 遍历 等待队列任务，按优先级排序
            List<VehicleTask> pipelineTasks = commonSiteMemory.getTaskFromPipelineBySorted();
            taskFailedReasonService.startPrepare(commonSiteMemory);
            commonSiteMemory.getVehicleCanNotUse().clear();
            commonSiteMemory.getTaskCanNotPrepare().clear();
            commonSiteMemory.refreshTaskFailedResource();
            rmsLogService.trace(siteId,"pipeline刷新资源数据耗时:{}",System.currentTimeMillis()-prePareStart);
            prePareStart = System.currentTimeMillis();
            //先整理可用的小车资源
            List<String> appointVehicles = pipelineTasks.stream().filter(task->task.getAppointedVehicleUniqueId() != null).map(VehicleTask::getAppointedVehicleUniqueId).collect(Collectors.toList());
            TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
            if(taskHoursStrategy == null){
                taskStrategyService.refreshTaskStrategyType(siteId);
            }
            TaskBaseStrategyValue taskBaseStrategyValue = taskHoursStrategy.getTaskBaseStrategyValue();
            boolean useWorkVehicle = taskBaseStrategyValue.isUseWorkingVehicle();
            boolean useRestVehicle = taskBaseStrategyValue.isUseRestVehicle();
            List<String> canUseVehicleUniqueIds = new ArrayList<>();
            List<String> workingVehicleUniqueIds = new ArrayList<>();

            Map<String, VehicleWorkStatusDTO> vehicleStatuses = new NullSafeConcurrentMap<>();
            for(VehicleInfo vehicleInfo : commonSiteMemory.getVehicleInfoMap().values()){
                if(siteId.equals(vehicleInfo.getSiteId())){
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                    if(vehicleModel == null){
                        vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_useVehicleTypeNotExist,vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleCode());
                        continue;
                    }
                    VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                    if(vehicleWorkStatusDTO != null && vehicleWorkStatusDTO.getVehicleStatus() != null){
                        vehicleStatuses.put(vehicleInfo.getId(),vehicleWorkStatusDTO.copyVehicleWorkStatusDTO(vehicleWorkStatusDTO));
                        VehicleStatus vehicleStatus = vehicleWorkStatusDTO.getVehicleStatus();
                        if(VehicleStatus.Connecting.equals(vehicleStatus) || VehicleStatus.Error.equals(vehicleStatus)){
                            vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_vehicleStatusCanNotUse,vehicleInfo.getVehicleCode(),vehicleStatus.toString());
                            continue;
                        }
                        if(VehicleStatus.Working.equals(vehicleStatus)){
                            if(!useWorkVehicle){
                                if(taskService.checkVehicleCanInterrupter(useRestVehicle,vehicleInfo,commonSiteMemory)){
                                    workingVehicleUniqueIds.add(vehicleInfo.getId());
                                }else{
                                    vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_canNotUseWorkVehicle,"all",vehicleInfo.getVehicleCode());
                                }
                            }else{
                                workingVehicleUniqueIds.add(vehicleInfo.getId());
                            }
                            continue;
                        }
                        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                        boolean isAutoCharge = (vehicle.getAutoCharge() != null && vehicle.getAutoCharge());
                        //当前充电小车未满足可以打断充电接受任务
                        if(isAutoCharge){
                            if(VehicleStatus.Charging.equals(vehicleStatus)){
                                String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicle.getVehicleCode(),vehicle.getVehicleModel());
                                VehicleTask chargeTask = commonSiteMemory.getTaskFromExecute(taskId);
                                if(chargeTask == null){
                                    chargeTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                                }
                                String chargingStrategyId = null;
                                if(chargeTask != null){
                                    chargingStrategyId = chargeTask.getChargingStrategyId();
                                }
                                if(chargingStrategyId == null){
                                    chargingStrategyId = Util.createId(siteId, "GLOBAL");
                                }
                                ChargingStrategy chargingStrategy = commonSiteMemory.getChargingStrategyById(chargingStrategyId);
                                if(chargingStrategy != null){
                                    ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategyId);
                                    ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(chargingStrategyType);
                                    ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,taskId);
                                    boolean chargeTimeIsArrived = true;
                                    if(chargeRecord == null){
                                        chargeTimeIsArrived = false;
                                    }else{
                                        chargeTimeIsArrived = chargeRecord.getStartChargingTime() != null && Duration.between(chargeRecord.getStartChargingTime(), LocalDateTime.now()).getSeconds() > chargingStrategyValue.getVehicleMinChargingTime();
                                    }
                                    if(!chargeTimeIsArrived){
                                        rmsLogService.trace(siteId,"小车[{}]充电未达到[{}]s，不能使用小车!", vehicle.getVehicleCode(), chargingStrategyValue.getVehicleMinChargingTime());
                                        vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_canNotUseChargerVehicle_limitChargeTime,vehicleInfo.getVehicleCode(),String.valueOf(chargingStrategyValue.getVehicleMinChargingTime()));
                                        continue;
                                    }
                                    if (vehicleInfo.getBattery() < chargingStrategyValue.getVehicleCancelChargerAndReceiveTaskBattery()){
                                        rmsLogService.trace(siteId,"小车[{}]当前电量[{}]未达到打断充电任务的电量[{}]，不能使用小车!",vehicleInfo.getVehicleCode(),vehicleInfo.getBattery(),chargingStrategyValue.getVehicleCancelChargerAndReceiveTaskBattery());
                                        vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_canNotUseChargerVehicle_receiveTaskBattery,vehicleInfo.getVehicleCode(),String.valueOf(vehicleInfo.getBattery()),String.valueOf(chargingStrategyValue.getVehicleCancelChargerAndReceiveTaskBattery()));
                                        continue;
                                    }
                                }
                                //小车达到可接任务电量了
                                //看下小车当前有没有跑完
                                String chargingTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                                VehicleTask chargingTask = null;
                                if (chargingTaskId != null) {
                                    chargingTask = commonSiteMemory.getTaskFromExecute(chargingTaskId);
                                    if(chargingTask == null){
                                        chargingTask = taskService.getTaskById(chargingTaskId);
                                    }
                                }
                                if (chargingTask == null || !VehicleTaskType.CHARGE_RUN.toString().equals(chargingTask.getVehicleTaskType())) {
                                    rmsLogService.trace(siteId,"小车[{}]充电状态不正常，不能使用小车!",vehicleInfo.getVehicleCode());
                                    vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_canNotUseChargerVehicle_notChargingTask,vehicleInfo.getVehicleCode(),chargingTaskId);
                                    continue;
                                }
                                if(org.springframework.util.CollectionUtils.isEmpty(chargingTask.getVehicleStepTasks()) || org.springframework.util.CollectionUtils.isEmpty(chargingTask.getVehicleStepTasks().get(chargingTask.getCurrentStepId()))){
                                    rmsLogService.trace(siteId,"小车[{}]充电任务未跑完，不能使用小车!",vehicleInfo.getVehicleCode());
                                    vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_canNotUseChargerVehicle_isRunning,vehicleInfo.getVehicleCode());
                                    continue;
                                }
                                if (chargingTask.getIsFullCharge() != null && chargingTask.getIsFullCharge()){
                                    if(chargingStrategy != null){
                                        ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategyId);
                                        ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(chargingStrategyType);
                                        if(chargingStrategyValue.getCanInteruptFullCharing() != null && !chargingStrategyValue.getCanInteruptFullCharing()){
                                            rmsLogService.trace(siteId,"小车[{}]正在满充，无法打断充电!",vehicleInfo.getVehicleCode());
                                            vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_canNotUseChargerVehicle_fullChargingCanNotInterrupt,vehicleInfo.getVehicleCode());
                                            continue;
                                        }
                                    }
                                }
                            }

                            //小车电量无法满足接受任务的电量,指定了小车的任务除外
                            // 小于可以接任务电量，或者小于可以接任务电压，才不能接任务。等于还是可以做任务
                            if(!VehicleStatus.StandBy.equals(vehicleStatus) && vehicleModel.needCheckCharge()){
                                List<ChargingStrategy> chargingStrategyList = chargingStrategyService.getChargingStrategysByVehicleUniqueId(vehicleInfo.getId(), siteId, vehicleInfo.getVehicleType());
                                if (!org.springframework.util.CollectionUtils.isEmpty(chargingStrategyList)){
                                    boolean flag = false;
                                    for (ChargingStrategy vehicleChargingStrategy : chargingStrategyList){
                                        //电量不足且当前vehicle没有货架
                                        //wcsLogService.debug(siteId,"任务[{}]指定小车[{}],使用小车[{}]货架[{}]执行任务!当前小车电量[{}]电压[{}],可接任务电量[{}]电压[{}]", currentTaskId, vehicleTask.getAppointedVehicleUniqueId(), canUseVehicle, rcsTaskStatusDTO.getPodId(), rcsTaskStatusDTO.getBattery(), rcsTaskStatusDTO.getBatteryVoltage(), acceptTaskBattery, acceptTaskVoltage);
                                        //rmsLogService.trace(siteId,"任务[{}]选车时使用充电策略[{}]准备判断小车[{}]的电量是否不满足继续使用，当前电量[{}]电压[{}]", currentTaskId, vehicleChargingStrategy.getCode(),canUseVehicle, vehicleInfo.getBattery(), vehicleInfo.getBatteryVoltage());
                                        ChargingStrategyValue chargingStrategyValue = vehicleChargingStrategy.getStrategyValue().get(ChargingStrategyType.Normal);
                                        Integer acceptTaskBattery = chargingStrategyValue.getVehicleTaskAcceptableBatteryMinValue();
                                        Float acceptTaskVoltage = chargingStrategyValue.getVehicleTaskAcceptableVoltageMinValue();
                                        boolean notReceiveTask = (vehicleInfo.getBatteryVoltage() == null || vehicleInfo.getBattery() == null || vehicleInfo.getBatteryVoltage() < acceptTaskVoltage || vehicleInfo.getBattery() < acceptTaskBattery);
                                        if (VehicleStatus.Charging.equals(vehicleWorkStatusDTO.getVehicleStatus())){
                                            ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,commonSiteMemory.getVehicleCurrentTaskId(vehicle.getVehicleCode(),vehicle.getVehicleModel()));
                                            notReceiveTask = chargeRecord == null || (notReceiveTask && (chargeRecord.getStartChargingTime() != null && Duration.between(chargeRecord.getStartChargingTime(), LocalDateTime.now()).getSeconds() > chargingStrategyValue.getVehicleMinChargingTime()));
                                        }
                                        //查看
                                        if (notReceiveTask && !appointVehicles.contains(vehicleInfo.getId())) {
                                            rmsLogService.trace(siteId,"小车[{}]当前电量或电压未达到可接任务电量或电压并且无指定小车任务!",vehicleInfo.getVehicleCode());
                                            vehicleCanNotUse(vehicleInfo,commonSiteMemory,MessageConstant.platform_task_failed_vehicleBatteryCanNotExecute,vehicleInfo.getVehicleCode(),String.valueOf(acceptTaskBattery),String.valueOf(acceptTaskVoltage),String.valueOf(vehicleInfo.getBattery()),String.valueOf(vehicleInfo.getBatteryVoltage()));
                                            flag = true;
                                            break;
                                        }
                                    }
                                    if(flag){
                                        continue;
                                    }
                                }
                            }
                        }
                        canUseVehicleUniqueIds.add(vehicleInfo.getId());
                    }
                }
            }
            if(org.apache.commons.collections.CollectionUtils.isEmpty(canUseVehicleUniqueIds) && (!useWorkVehicle || org.apache.commons.collections.CollectionUtils.isEmpty(workingVehicleUniqueIds))){
                rmsLogService.trace(siteId,"prepare当前无可用小车，跳过当前轮次!");
            }
            PrepareResourceDTO prepareResourceDTO = commonSiteMemory.getPrepareResourceDTO();
            if(prepareResourceDTO == null){
                prepareResourceDTO = new PrepareResourceDTO();
                commonSiteMemory.setPrepareResourceDTO(prepareResourceDTO);
            }
            prepareResourceDTO.setCanUseVehicles(canUseVehicleUniqueIds);
            prepareResourceDTO.setWorkingVehicles(workingVehicleUniqueIds);
            prepareResourceDTO.setVehicleStatuses(vehicleStatuses);

            Map<String,List<String>> storageLoads = new NullSafeConcurrentMap<>();
            Map<String,List<String>> locationLoads = new NullSafeConcurrentMap<>();
            for(Load load : commonSiteMemory.getLoadMap().values()){
                String locationId = load.getLocationId();
                String storageUniqueId = load.getStorageUniqueId();
                if(storageUniqueId != null){
                    List<String> loads = storageLoads.get(storageUniqueId);
                    if(loads == null){
                        loads = new ArrayList<>();
                    }
                    loads.add(load.getId());
                    storageLoads.put(storageUniqueId,loads);
                }
                if(locationId != null){
                    List<String> loads = locationLoads.get(locationId);
                    if(loads == null){
                        loads = new ArrayList<>();
                    }
                    loads.add(load.getId());
                    locationLoads.put(locationId,loads);
                }
            }
            prepareResourceDTO.setStorageLoads(storageLoads);
            prepareResourceDTO.setLocationLoads(locationLoads);
            //rmsLogService.trace(siteId,"开始分配可用资源信息[{}]",Util.GSON.toJson(prepareResourceDTO));
            //刷新任务笛卡尔积和失败数据
            rmsLogService.trace(siteId,"pipeline快照耗时:{}",System.currentTimeMillis()-prePareStart);
            prePareStart = System.currentTimeMillis();
            refreshWaitingVehicle(commonSiteMemory);

            //查看载具是否需要回储位
            this.loadNeedLeave(siteId, commonSiteMemory);
            //当前无任务,查看是否有小车需要生成回休息区任务
            if (org.apache.commons.collections.CollectionUtils.isEmpty(pipelineTasks)) {
                this.vehicleNeedLeave(siteId, commonSiteMemory, pipelineTasks,prepareResourceDTO);
                this.vehicleNeedCharger(siteId, commonSiteMemory,prepareResourceDTO);
                return;
            }
            rmsLogService.trace(siteId,"pipeline尝试创建任务耗时:{}",System.currentTimeMillis()-prePareStart);

            List<TaskLimiter> taskLimiters = commonSiteMemory.getNotBeforePrepareTaskLimit();
            long time = System.currentTimeMillis();


            List<PrepareTaskDTO> prepareTaskList = new ArrayList<>();


            Iterator<VehicleTask> vehicleTaskIterator = pipelineTasks.iterator();
            boolean skipTask;

            boolean checkTaskCanPrepare = formTemplateService.getParamValue(siteId, "All", "checkTaskCanPrepare", false);

            while (vehicleTaskIterator.hasNext()) {
                vehicleTask = vehicleTaskIterator.next();
                if (vehicleTask != null) {
                    currentTaskId = vehicleTask.getTaskId();
                    skipTask = taskHandlerBase(vehicleTask).skipTask(currentTaskId, commonSiteMemory);
                    if (skipTask) {
                        continue;
                    }

                    //rmsLogService.trace(siteId, "Pipeline开始预分配任务[{}]", currentTaskId);
                    try {
                        //check任务有没有限流
                        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
                        if(customTask == null){
                            VehicleTaskPrepare vehicleTaskPrepare = new VehicleTaskPrepare();
                            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_customTaskNotFound,MessageConstant.platform_task_failed_customTaskNotFound,vehicleTask.getCustomName());
                            Map<String,VehicleTaskPrepare> taskPrepares = new NullSafeConcurrentMap<>();
                            taskPrepares.put("NONE",vehicleTaskPrepare);
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),taskPrepares);
                            continue;
                        }
                        if(!CollectionUtils.isEmpty(taskLimiters)){
                            TaskLimiter taskLimiter = taskHandlerBase(vehicleTask).taskPrepareLimit(vehicleTask,vehicleTask.getCustomCode(),ParamType.TASK.toString(),taskLimiters,commonSiteMemory);
                            if(taskLimiter != null){
                                VehicleTaskPrepare vehicleTaskPrepare = new VehicleTaskPrepare();
                                vehicleTaskPrepare.setFailedReasons(MessageConstant.PLATFORM_TASK_FAILED_TASKISLIMIT,MessageConstant.PLATFORM_TASK_FAILED_TASKISLIMIT,vehicleTask.getCustomName(),Util.GSON.toJson(taskLimiter.getResourceCodes()),taskLimiter.getLimitType(),String.valueOf(taskLimiter.getLimitNum()));
                                Map<String,VehicleTaskPrepare> taskPrepares = new NullSafeConcurrentMap<>();
                                taskPrepares.put("NONE",vehicleTaskPrepare);
                                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),taskPrepares);
                                continue;
                            }
                        }

                        List<PrepareTaskDTO> currentTaskPrepare = createPrePareTask(vehicleTask,commonSiteMemory,prepareResourceDTO);
                        if(!org.apache.commons.collections.CollectionUtils.isEmpty(currentTaskPrepare)){
                            prepareTaskList.addAll(currentTaskPrepare);
                        }
                    } catch (Exception e) {
                        rmsLogService.error(siteId, e, "任务[{}]预分配阶段,发生错误[{}]", currentTaskId, Util.getExceptionInfo(e));
                        vehicleTask.setPrepareFailedReason("任务[" + currentTaskId + "]预分配阶段阶段出现错误,请联系管理员!");
                    }
                }
            }
            this.precessPrePareTaskList(siteId, commonSiteMemory, prepareTaskList, taskLimiters, prepareResourceDTO);
            this.vehicleNeedLeave(siteId, commonSiteMemory, pipelineTasks,prepareResourceDTO);
            this.vehicleNeedCharger(siteId, commonSiteMemory,prepareResourceDTO);
            rmsLogService.trace(siteId,"pipeline全部耗时:{}",System.currentTimeMillis()-time);
        } catch (Throwable e) {
            rmsLogService.error(siteId, e, "任务[{}]pipeline发生错误[{}]", currentTaskId, Util.getExceptionInfo(e));
        }
    }

    @Override
    public List<PrepareTaskDTO> createPrePareTask(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, PrepareResourceDTO prepareResourceDTO) {
        Integer siteId = vehicleTask.getSiteId();
        List<PrepareTaskDTO> prepareTaskList = new ArrayList<>();

        long time = System.currentTimeMillis();

        long startTime = System.currentTimeMillis();
        TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
        TaskBaseStrategyValue taskBaseStrategyValue = taskHoursStrategy.getTaskBaseStrategyValue();

        boolean useWorkVehicle = taskBaseStrategyValue.isUseWorkingVehicle();
        Long taskPriorityCoefficient = taskBaseStrategyValue.getPriorityCoefficient();
        Long taskCreateTimeCoefficient = taskBaseStrategyValue.getCreateTimeCoefficient();
        Long distanceCoefficient = taskBaseStrategyValue.getDistanceCoefficient();
        Long waitVehicleTimeCoefficient = taskBaseStrategyValue.getWaitVehicleTimeCoefficient();
        Long batteryCoefficient = taskBaseStrategyValue.getBatteryCoefficient();
        boolean useBatteryCoefficient = taskBaseStrategyValue.isNeedComputeVehicleBattery();
        Long waitVehicleOutTime = taskBaseStrategyValue.getWaitVehicleOutTime();
        waitVehicleOutTime = waitVehicleOutTime * 1000;
        boolean useRestVehicle = taskBaseStrategyValue.isUseRestVehicle();

        if(!useBatteryCoefficient){
            batteryCoefficient = 0L;
        }

        //加入无组小车
        //List<String> noGroupVehicle = vehicleService.getNoGroupVehicle(siteId);
        Map<String, VehicleWorkStatusDTO> vehicleStatuses = prepareResourceDTO.getVehicleStatuses();
        List<String> workingVehicles = prepareResourceDTO.getWorkingVehicles();
        List<String> canUseVehicleUniqueIds = prepareResourceDTO.getCanUseVehicles();


        boolean skipTask;
        String currentTaskId = null;
        if (vehicleTask != null) {
            currentTaskId = vehicleTask.getTaskId();
                /*skipTask = this.skipTask(vehicleTask, currentTaskId, latentSiteMemory, pipelineMaxTryTime);
                if (skipTask) {
                    continue;
                }*/

            //rmsLogService.trace(siteId, "Pipeline开始预分配任务[{}]", currentTaskId);
            try {
                CustomTask customTask = commonSiteMemory.getVehicleCustomTask(currentTaskId);
                if(customTask == null){
                    vehicleTask.setPrepareFailedReason("自定义任务已丢失!");
                    return prepareTaskList;
                }
                //Map<String, CustomAction> customActions = customTask.getCustomActions();
                //Map<String, CustomWaitAction> customWaits = customTask.getCustomWaits();
                List<String> actionCodes = customTask.getActionCodes();



                Integer currentStep = vehicleTask.getCurrentStepId();
                if(currentStep == null){
                    currentStep = 0;
                }
                //将任务当前节点后锁中资源返回到lockDTO


                Map<String,List<String>> storeCellIds = vehicleTask.getStoreCellIds();
                Map<String,List<String>> targetLocationIds = vehicleTask.getTargetLocationIds();
                Map<String,List<String>> relyStorages = vehicleTask.getRelyStorages();


                //通过笛卡尔积排序
                Map<String, VehicleScore> canUseVehicles = null;
                //任务已经绑定了小车
                //任务指定了小车
                long findVehicleTime = System.currentTimeMillis();
                String vehicleUniqueId = commonSiteMemory.getTaskCurrentVehicle(vehicleTask.getTaskId());
                if(vehicleUniqueId != null){
                    canUseVehicles = new NullSafeConcurrentMap<>();
                    VehicleScore vehicleScore = new VehicleScore(vehicleUniqueId);
                    canUseVehicles.put(vehicleUniqueId,vehicleScore);
                }else if(vehicleTask.getAppointedVehicleUniqueId() != null){
                    canUseVehicles = new NullSafeConcurrentMap<>();
                    VehicleScore vehicleScore = new VehicleScore(vehicleTask.getAppointedVehicleUniqueId());
                    canUseVehicles.put(vehicleTask.getAppointedVehicleUniqueId(),vehicleScore);
                }else{
                    canUseVehicles = taskHandlerBase(vehicleTask).findCustomTaskCanUseVehicle(vehicleTask, customTask,commonSiteMemory);
                }


                if(CollectionUtils.isEmpty(canUseVehicles)){
                    VehicleTaskPrepare vehicleTaskPrepare = new VehicleTaskPrepare();
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseVehicles,MessageConstant.platform_task_failed_noCanUseVehicles,vehicleTask.getCustomName());
                    Map<String,VehicleTaskPrepare> taskPrepares = new NullSafeConcurrentMap<>();
                    taskPrepares.put("NONE",vehicleTaskPrepare);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),taskPrepares);
                    return prepareTaskList;
                }
                vehicleTask.setCanUseVehicles(new ArrayList<>(canUseVehicles.keySet()));
                //rmsLogService.trace(siteId,"任务[{}]可使用小车范围{}!", currentTaskId, Util.GSON.toJson(canUseVehicles));
                for(Map.Entry<String,VehicleScore> vehicleEntry : canUseVehicles.entrySet()){
                    String canUseVehicle = vehicleEntry.getKey();
                    VehicleScore score = vehicleEntry.getValue();
                    if(canUseVehicle == null || (!canUseVehicle.equals(vehicleUniqueId) && !canUseVehicleUniqueIds.contains(canUseVehicle) && !canUseVehicle.equals(vehicleTask.getAppointedVehicleUniqueId()) && !workingVehicles.contains(canUseVehicle))){
                        continue;
                    }
                    try {
                        VehicleWorkStatusDTO vehicleWorkStatusDTO = vehicleStatuses.get(canUseVehicle);
                        ResultDTO<VehicleTaskPrepare> resultDTO = taskHandlerBase(vehicleTask).checkCanUseVehicle(siteId,vehicleTask,canUseVehicle,vehicleTask.getAppointedVehicleUniqueId(),commonSiteMemory,useWorkVehicle,useRestVehicle,waitVehicleOutTime,workingVehicles.contains(canUseVehicle),vehicleWorkStatusDTO);
                        long failedTime = System.currentTimeMillis();
                        VehicleTaskPrepare vehicleTaskPrepare = resultDTO.getData();
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        //rmsLogService.trace(siteId,"任务[{}]小车[{}]记录prepare耗时:{}",vehicleTask.getTaskId(),canUseVehicle,System.currentTimeMillis()-failedTime);
                        if(!"-1".equals(resultDTO.getCode())){
                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(canUseVehicle);
                            TaskTimeDTO taskTimeDTO = new TaskTimeDTO();
                            PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                            if(pathActionTask != null){
                                taskTimeDTO.setTargetLocationId(pathActionTask.getTargetLocationId());
                                taskTimeDTO.setTaskNeedTime(vehicleInfo.getTaskRemainTime());
                                taskTimeDTO.setTaskType(pathActionTask.getTaskType());
                            }
                        /*List<TaskTimeDTO> taskTimeDTOS = taskTimeList.stream().filter(taskTimeDTO -> canUseVehicle.equals(taskTimeDTO.getVehicleCode())).collect(Collectors.toList());
                        TaskTimeDTO taskTimeDTO = null;
                        if(workVehicle && !CollectionUtils.isEmpty(taskTimeDTOS)){
                            taskTimeDTO = taskTimeDTOS.get(0);
                        }*/
                            VehicleStatus vehicleStatus = null;
                            if(workingVehicles.contains(canUseVehicle)){
                                vehicleStatus = VehicleStatus.Working;
                            }else{
                                vehicleStatus = vehicleWorkStatusDTO.getVehicleStatus();
                            }
                            MemoryNeedLockDTO memoryNeedLockDTO = new MemoryNeedLockDTO();
                            if(vehicleTask.getLoads() != null){
                                memoryNeedLockDTO.setLoads(new ArrayList<>(vehicleTask.getLoads()));
                            }
                            if(vehicleTask.getLoadType() != null){
                                memoryNeedLockDTO.setLoadType(vehicleTask.getLoadType());
                            }
                            if(vehicleTask.getStation() != null){
                                memoryNeedLockDTO.setStation(vehicleTask.getStation());
                            }
                            for(int i = currentStep;i < actionCodes.size();i++){
                                String actionCode = actionCodes.get(i);
                                if(storeCellIds.get(actionCode) != null){
                                    for(String storage : storeCellIds.get(actionCode)){
                                        memoryNeedLockDTO.addStoreCellId(actionCode,storage);
                                    }
                                }
                                if(targetLocationIds.get(actionCode) != null){
                                    for(String targetLocation : targetLocationIds.get(actionCode)){
                                        memoryNeedLockDTO.addTargetCellId(actionCode,targetLocation);
                                    }
                                }
                                if(relyStorages.get(actionCode) != null){
                                    for(String storage : relyStorages.get(actionCode)){
                                        memoryNeedLockDTO.addRelyStorage(actionCode,storage);
                                    }
                                }
                            }
                            this.computeTaskScore(vehicleInfo,commonSiteMemory, vehicleTask, vehicleTaskPrepare, prepareTaskList, workingVehicles.contains(canUseVehicle), taskTimeDTO ,time, taskPriorityCoefficient, taskCreateTimeCoefficient, distanceCoefficient, batteryCoefficient, waitVehicleTimeCoefficient, score, vehicleStatus, memoryNeedLockDTO, prepareResourceDTO);
                            //rmsLogService.trace(siteId,"任务[{}]可用小车[{}]执行任务",vehicleTask.getTaskId(),canUseVehicle);
                        }else{
                            //rmsLogService.trace(siteId,"任务[{}]无法使用小车[{}]执行任务:[{}]",vehicleTask.getTaskId(),canUseVehicle,Util.GSON.toJson(vehicleTaskPrepare));
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId, e, "任务[{}]分配小车[{}]阶段,发生错误[{}]", currentTaskId, canUseVehicle, Util.getExceptionInfo(e));
                    }
                }
            } catch (Exception e) {
                rmsLogService.error(siteId, e, "任务[{}]预分配阶段,发生错误[{}]", currentTaskId, Util.getExceptionInfo(e));
                vehicleTask.setPrepareFailedReason("任务[" + currentTaskId + "]预分配阶段阶段出现错误,请联系管理员!");
            }
        }
        long prepareCost = System.currentTimeMillis()-startTime;
        if(prepareCost >= 5){
            rmsLogService.trace(siteId, "pipeline预分配耗时:" + (System.currentTimeMillis() - startTime));
        }
        return prepareTaskList;
    }

    public static void main(String[] args) {
        try {
            StringBuilder stringBuilder = new StringBuilder();
            ClassPathResource classPathResource = new ClassPathResource("test.json");
            InputStreamReader inputStreamReader = new InputStreamReader(classPathResource.getInputStream(), "UTF-8");
            BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
            String tmp = null;
            while ((tmp = bufferedReader.readLine()) != null) {
                stringBuilder.append(tmp);
            }
            bufferedReader.close();
            Type type = new TypeToken<List<PrepareTaskDTO>>(){}.getType();
            List<PrepareTaskDTO> prepareTaskDTOS = Util.GSON.fromJson(stringBuilder.toString(),type);
            prepareTaskDTOS = prepareTaskDTOS.stream().sorted((p1,p2)->{
                //同任务看分数
                //不同任务看优先级
                Integer j1 = p1.getJobPriority();
                if(j1 == null){
                    j1 = 5;
                }
                Integer j2 = p2.getJobPriority();
                if(j2 == null){
                    j2 = 5;
                }
                if(j1 > j2){
                    return -1;
                }else if(j1 < j2){
                    return 1;
                }else{
                    long value = p1.getCreateTime() - p2.getCreateTime();
                    if(value > 0){
                        return 1;
                    }else if(value < 0){
                        return -1;
                    }else{
                        double score = p2.getScore() - p1.getScore();

                        if(score > 0){
                            return 1;
                        }else if(score < 0){
                            return -1;
                        }else{
                            return 0;
                        }
                    }
                }
            }).collect(Collectors.toList());
            System.out.println(Util.GSON.toJson(prepareTaskDTOS));
        }catch (Exception e){

        }
    }

    @Override
    public List<PrepareTaskDTO> sortTask(List<PrepareTaskDTO> prepareTaskDTOS, CommonSiteMemory commonSiteMemory) {
        TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
        TaskBaseStrategyValue taskStrategyValue = taskHoursStrategy.getTaskBaseStrategyValue();
        String sortType = taskStrategyValue.getSortType();
        if(sortType == null || Constant.SCORE.equalsIgnoreCase(sortType)){
            prepareTaskDTOS = prepareTaskDTOS.stream().sorted((p1,p2)->{
                //默认使用优先级-任务创建时间-分数的排序方式
                return sortVehicleGroup(commonSiteMemory,p1,p2);
            }).collect(Collectors.toList());
        }else{
            //自定义脚本
            //todo
        }
        return prepareTaskDTOS;
    }

    private int sortTaskPriority(PrepareTaskDTO p1,PrepareTaskDTO p2){
        Integer j1 = p1.getJobPriority();
        if(j1 == null){
            j1 = 5;
        }
        Integer j2 = p2.getJobPriority();
        if(j2 == null){
            j2 = 5;
        }
        return j2.compareTo(j1);
    }

    private int sortTaskCreateTime(PrepareTaskDTO p1,PrepareTaskDTO p2){
        long value = p1.getCreateTime() - p2.getCreateTime();
        if(value > 0){
            return 1;
        }else if(value < 0){
            return -1;
        }else{
            return 0;
        }
    }

    @Override
    public void doExecute(Integer siteId, String taskId, CommonSiteMemory commonSiteMemory) {
        if (taskId == null) {
            return;
        }
//        VerticleAbstractHandler verticleAbstractHandler = null;
//        if(!verticleService.hasVerticle(siteId,taskId)){
//            verticleAbstractHandler = new VerticleAbstractHandler(siteId,false,100,()->executeTask(siteId,taskId,commonSiteMemory));
//            verticleService.addVerticle(siteId,taskId,verticleAbstractHandler);
//        }else{
//            verticleAbstractHandler = verticleService.getVerticle(siteId,taskId);
//        }
//        if(verticleAbstractHandler != null){
//            GlobalMemory.vertx.eventBus().send(verticleAbstractHandler.getKey(), "");
//        }
        GlobalMemory.vertx.executeBlocking(f->executeTask(siteId,taskId,commonSiteMemory),false);
    }

    /**
     * 对任务进行打分,并创建任务
     *
     * @param vehicleTask
     * @param prepareTaskList
     * @param uswWorkingVehicle
     * @param taskTimeDTO
     * @param taskPriorityCoefficient
     * @param taskCreateTimeCoefficient
     * @param distanceCoefficient
     * @param waitVehicleTimeCoefficient
     */
    protected void computeTaskScore(VehicleInfo vehicleInfo, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask,VehicleTaskPrepare vehicleTaskPrepare,
                                  List<PrepareTaskDTO> prepareTaskList, boolean uswWorkingVehicle, TaskTimeDTO taskTimeDTO,Long currentMillis,
                                    Long taskPriorityCoefficient, Long taskCreateTimeCoefficient, Long distanceCoefficient, Long batteryCoefficient, Long waitVehicleTimeCoefficient, VehicleScore vehicleScore,
                                  VehicleStatus vehicleStatus, MemoryNeedLockDTO memoryNeedLockDTO,PrepareResourceDTO prepareResourceDTO) {
        //wcsLogService.debug(vehicleTask.getSiteId(), "任务[{}]pod[{}]vehicle[{}]跳过并计算笛卡尔积!", vehicleTask.getTaskId(), podId, vehicleCode);
        if(vehicleInfo == null || vehicleInfo.getBattery() == null){
            return;
        }
        long time = System.currentTimeMillis();
        TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
        Long fetchCoefficient = taskHoursStrategy.getTaskBaseStrategyValue().getFetchCoefficient();
        if(vehicleTask.getJobPriority() == null){
            vehicleTask.setJobPriority(5);
        }

        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
        Float battery = 0f;
        if(vehicleInfo.getBattery() != null){
            battery = vehicleInfo.getBattery();
        }
        double taskScore = taskPriorityCoefficient*vehicleTask.getJobPriority()+taskCreateTimeCoefficient*(currentMillis - vehicleTask.getCreateTimeMilliseconds());
        double batterScore = batteryCoefficient*battery;
        double score = taskScore + batterScore + vehicleScore.getScore();

        Integer distance = null;
        Long waitTime = null;
        String vehicleTargetCell = null;
        String vehicleCell = vehicleInfo.getCurrentLocationId();
        if (taskTimeDTO != null && taskTimeDTO.getTargetLocationId() != null && !VehicleTaskType.RUN_TO_REST.toString().equals(taskTimeDTO.getTaskType())) {
            vehicleCell = taskTimeDTO.getTargetLocationId();
            vehicleTargetCell = taskTimeDTO.getTargetLocationId();
        }



        if(vehicleScore.isNeedComputeDistance()){
            //记录下当前这个车到资源点距离分数
            //如果点位出现变动或距离系数出现变动则需要重新计算
            PrepareTaskDTO prepareTaskDTO = vehicleTask.getPrepareTaskDTOMap().get(vehicleInfo.getId());
            if(prepareTaskDTO == null){
                prepareTaskDTO = new PrepareTaskDTO();
                prepareTaskDTO.setVehicleCode(vehicleInfo.getVehicleCode());
            }
            //rmsLogService.trace(vehicleTask.getSiteId(),"小车[{}]开始准备资源打分,基础分数[{}],小车当前点[{}],已有的打分内容[{}]",vehicleInfo.getVehicleCode(),score.longValue(),vehicleCell,Util.GSON.toJson(prepareTaskDTO));
            if(prepareTaskDTO.getCurrentLocaionId() == null || !prepareTaskDTO.getCurrentLocaionId().equals(vehicleCell) || prepareTaskDTO.getScore() == 0 || prepareTaskDTO.getDistanceCoefficient() == null || !prepareTaskDTO.getDistanceCoefficient().equals(distanceCoefficient)){
                prepareTaskDTO.setCurrentLocaionId(vehicleCell);
                prepareTaskDTO.setDistanceCoefficient(distanceCoefficient);
                CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
                if(customTask != null){
                    List<CustomLoadParam> customLoadParams = CustomLoadParam.vehicleContainerCoverts(vehicleInfo.getContainers());
                    Integer step = 0;
                    if(vehicleTask.getCurrentStepId() != null){
                        step = vehicleTask.getCurrentStepId();
                    }
                    CustomAction firstAction = customTask.getCustomActions().get(customTask.getActionCodes().get(step));
                    if(firstAction != null){
                        Map<String,Object> appointTargetMap = new NullSafeConcurrentMap<>();
                        List<CustomLoadParam> vehicleContainers = new ArrayList<>();
                        List<CustomLoadParam> vehicleStorages = new ArrayList<>();
                        for(Container container : vehicleInfo.getContainers()){
                            CustomLoadParam customLoadParam = new CustomLoadParam();
                            customLoadParam.setStorageId(String.valueOf(container.getIndex()));
                            customLoadParam.setLoadId(container.getLoadUniqueId());
                            customLoadParam.setLoadCode(container.getLoadCode());
                            customLoadParam.setAngle(container.getLoadAngle());
                            if(container.getLoadCode() != null && !"0".equals(container.getLoadCode()) && container.getLoadUniqueId() == null){
                                continue;
                            }
                            if(Util.checkLoadIsTrue(container.getLoadUniqueId())){
                                continue;
                            }
                            vehicleContainers.add(customLoadParam);
                            vehicleStorages.add(customLoadParam);
                        }
                        appointTargetMap.put(ParamType.VEHICLE.toString(),vehicleInfo.getVehicleCode());
                        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN+ParamType.TYPE,vehicleInfo.getVehicleType());
                        if(vehicleCell != null){
                            appointTargetMap.put(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL,vehicleCell);
                            appointTargetMap.put(ParamType.TARGET +Constant.HYPHEN+ParamType.CELL,vehicleCell);
                        }
                        appointTargetMap.put(ParamType.VEHICLE +Constant.HYPHEN+ParamType.ANGLE,String.valueOf(vehicleInfo.getDirection()));
                        appointTargetMap.put(ParamType.VEHICLE +Constant.HYPHEN+ParamType.NAVI +Constant.HYPHEN+ParamType.ANGLE,String.valueOf(vehicleInfo.getNaviDirection()));
                        appointTargetMap.put(ParamType.VEHICLE +Constant.HYPHEN+ParamType.STORE,vehicleStorages);
                        appointTargetMap.put(Constant.vehicleLogic,vehicleInfo.getAreaCode());
                        if(!CollectionUtils.isEmpty(vehicleContainers)){
                            appointTargetMap.put(Constant.vehicleContainers,vehicleContainers);
                        }
                        double distanceScore = 0;
                        if(firstAction.getCheckParams() != null){
                            Map<String,CustomAction> customPreActions = customTask.getCustomPreActions();
                            for(CustomCheckParam customCheckParam : firstAction.getCheckParams()){
                                if(customCheckParam.getActionCode() != null
                                        && customPreActions != null
                                        && customPreActions.containsKey(customCheckParam.getActionCode())){
                                    if(taskHandlerBase(vehicleTask).needRunPreAction(customCheckParam,null,vehicleTask.getRequestParams(),appointTargetMap)){
                                        CustomAction preAction = customPreActions.get(customCheckParam.getActionCode());
                                        String currentLocationId = vehicleCell;
                                        if(appointTargetMap.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL) != null){
                                            currentLocationId = String.valueOf(appointTargetMap.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL));
                                        }
                                        distanceScore = distanceScore+computeVehicleScore(preAction,vehicleTask,vehicleTaskPrepare,commonSiteMemory,vehicleType,vehicleInfo,prepareResourceDTO,fetchCoefficient,prepareTaskDTO,currentLocationId,customLoadParams,appointTargetMap);
                                    }
                                }
                            }
                        }
                        String currentLocationId = vehicleCell;
                        if(appointTargetMap.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL) != null){
                            currentLocationId = String.valueOf(appointTargetMap.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL));
                        }
                        distanceScore = distanceScore+computeVehicleScore(firstAction,vehicleTask,vehicleTaskPrepare,commonSiteMemory,vehicleType,vehicleInfo,prepareResourceDTO,fetchCoefficient,prepareTaskDTO,currentLocationId,customLoadParams,appointTargetMap);
                        prepareTaskDTO.setScore(distanceScore);
                        long t = System.currentTimeMillis();
                        score = score+distanceScore;
                        rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]计算小车[{}]分数完毕,任务分数[{}],小车分数[{}],电量分数[{}],路径分数[{}],总分数[{}],累计耗时:{}!",vehicleTask.getTaskId(),vehicleInfo.getId(),taskScore,vehicleScore.getScore(),batterScore,distanceScore,score,System.currentTimeMillis()-t);
                    }

                }
                vehicleTask.getPrepareTaskDTOMap().put(vehicleInfo.getId(),prepareTaskDTO);
            }else{
                long t = System.currentTimeMillis();
                score = score + prepareTaskDTO.getScore();
                rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]计算小车[{}]分数完毕,任务分数[{}],小车分数[{}],电量分数[{}],内存路径分数[{}],总分数[{}],累计耗时:{}!",vehicleTask.getTaskId(),vehicleInfo.getId(),taskScore,vehicleScore.getScore(),batterScore,prepareTaskDTO.getScore(),score,System.currentTimeMillis()-t);
            }
        }else{
            rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]不计算路径小车[{}]分数完毕,任务分数[{}],小车分数[{}],电量分数[{}],总分数[{}]!",vehicleTask.getTaskId(),vehicleInfo.getId(),taskScore,vehicleScore.getScore(),batterScore,score);
        }

        if (taskTimeDTO != null && taskTimeDTO.getTaskNeedTime() != null && !VehicleTaskType.RUN_TO_REST.toString().equals(taskTimeDTO.getTaskType())) {
            long t = System.currentTimeMillis();
            waitTime = taskTimeDTO.getTaskNeedTime();
            score = score-waitVehicleTimeCoefficient*waitTime;
            rmsLogService.trace(vehicleTask.getSiteId(),"当前任务[{}]小车[{}]最中分数耗时:{}",vehicleTask.getTaskId(),vehicleInfo.getId(),System.currentTimeMillis()-t);
        }
        //rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]设置分数!",vehicleTask.getTaskId());
        vehicleTaskPrepare.setScore(score);
        //rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]设置分数完成!",vehicleTask.getTaskId());
        //rmsLogService.trace(vehicleTask.getSiteId(),"当前任务[{}]准备使用小车[{}]执行任务，当前任务分数[{}],耗时:{}",vehicleTask.getTaskId(),vehicleInfo.getId(),score,System.currentTimeMillis()-time);
//		String clone = Util.GSON.toJson(memoryNeedLockDTO);
//		MemoryNeedLockDTO lockDTO = Util.GSON.fromJson(clone,MemoryNeedLockDTO.class);
        PrepareTaskDTO prepareTask = new PrepareTaskDTO(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(), vehicleInfo.getVehicleModel(), uswWorkingVehicle, null, vehicleTask.getTaskId(), score,vehicleTask.getJobPriority(), distance, waitTime, vehicleCell, vehicleTargetCell, vehicleStatus, memoryNeedLockDTO,vehicleTask.getCreateTimeMilliseconds(),distanceCoefficient,null,currentMillis);
        prepareTaskList.add(prepareTask);
    }

    /**
     * 小车组排序
     * @param commonSiteMemory
     * @param p1
     * @param p2
     * @return
     */
    private int sortVehicleGroup(CommonSiteMemory commonSiteMemory,PrepareTaskDTO p1,PrepareTaskDTO p2){
        Integer siteId = commonSiteMemory.getSiteId();
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(p1.getVehicleTask());
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(p1.getVehicleTask());
        double score = 0.0;
        if(customTask != null && vehicleTask != null){
            AppointResource appointResource = customTask.getCustomStart().getVehicle();
            String type = ReplaceUtil.getResourceType(appointResource,null,null,null,vehicleTask.getRequestParams(),null);
            if(type != null && type.contains(ParamType.GROUP.toString())){
                String v1 = Util.createId(siteId,p1.getVehicleModel(),p1.getVehicleCode());
                String v2 = Util.createId(siteId,p2.getVehicleModel(),p2.getVehicleCode());
                if(!org.apache.commons.collections.CollectionUtils.isEmpty(appointResource.getCode())){
                    int size1 = 0;
                    int size2 = 0;
                    Integer pr1 = 5;
                    Integer pr2 = 5;
                    boolean vf1 = false;
                    boolean vf2 = false;
                    for(int i = 0;i < appointResource.getCode().size();i++){
                        size1 += i;
                        size2 += i;
                        String code = appointResource.getCode().get(i);
                        if(code.startsWith("@")){
                            List<String> codes = ReplaceUtil.getParamValue(code,vehicleTask.getRequestParams());
                            if(!org.springframework.util.CollectionUtils.isEmpty(codes)){
                                for(int j = 0;j < codes.size();j++){
                                    size1 += j;
                                    size2 += j;
                                    String group = codes.get(j);
                                    ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(group);
                                    if(resourceGroup != null && resourceGroup.getMembers() != null && (resourceGroup.getSortType() == null || SortType.Priority.equals(resourceGroup.getSortType()))){
                                        if(resourceGroup.getMembers().contains(v1)){
                                            vf1 = true;
                                            pr1 = resourceGroup.getMembers().indexOf(v1);
                                        }
                                        if(resourceGroup.getMembers().contains(v2)){
                                            vf2 = true;
                                            pr2 = resourceGroup.getMembers().indexOf(v2);
                                        }
                                    }
                                }
                            }
                        }else{
                            ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(code);
                            if(resourceGroup != null && resourceGroup.getMembers() != null && (resourceGroup.getSortType() == null || SortType.Priority.equals(resourceGroup.getSortType()))){
                                if(resourceGroup.getMembers().contains(v1)){
                                    vf1 = true;
                                    pr1 = resourceGroup.getMembers().indexOf(v1);
                                }
                                if(resourceGroup.getMembers().contains(v2)){
                                    vf2 = true;
                                    pr2 = resourceGroup.getMembers().indexOf(v2);
                                }
                            }
                        }
                        if(vf1 && vf2){
                            break;
                        }
                    }
                    score = (double) size1 - (double) size2;
                    if(score == 0){
                        score = new Double(pr2) - new Double(pr1);
                    }
                }
            }
        }
        if(score == 0){
            score = p2.getScore() - p1.getScore();
            //rmsLogService.trace(siteId,"p2任务[{}][{}],p1任务[{}][{}],score[{}]",p2.getVehicleTask(),p2.getScore(),p1.getVehicleTask(),p1.getScore(),score);
        }
        //rmsLogService.trace(siteId,"p2任务[{}][{}],p1任务[{}][{}],score[{}]",p2.getVehicleTask(),p2.getScore(),p1.getVehicleTask(),p1.getScore(),score);
        if(score > 0){
            return 1;
        }else if(score < 0){
            return -1;
        }else{
            return 0;
        }
    }

    /**
     * 计算小车到目标的分数
     * @param customAction
     * @param vehicleTask
     * @param vehicleTaskPrepare
     * @param commonSiteMemory
     * @param vehicleType
     * @param vehicleInfo
     * @param prepareResourceDTO
     * @param fetchCoefficient
     * @param prepareTaskDTO
     * @param vehicleCell
     * @param customLoadParams
     */
    private double computeVehicleScore(CustomAction customAction,VehicleTask vehicleTask,VehicleTaskPrepare vehicleTaskPrepare,
                                       CommonSiteMemory commonSiteMemory,VehicleType vehicleType,VehicleInfo vehicleInfo,
                                       PrepareResourceDTO prepareResourceDTO,Long fetchCoefficient,
                                       PrepareTaskDTO prepareTaskDTO,String vehicleCell,List<CustomLoadParam> customLoadParams,Map<String,Object> appointMap){
        long time = System.currentTimeMillis();
        double score = 0.0;
        double noResourceScore = 999999999;
        Layout layout = mapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
        if(customAction != null && customAction.getTargetAction() != null){
            boolean fetch = false;
            boolean put = false;
            if(!CollectionUtils.isEmpty(customAction.getTargetAction().getLastActions())){
                for(VehicleAction vehicleAction : customAction.getTargetAction().getLastActions()){
                    if(ActionType.Fetch.toString().equals(vehicleAction.getActionType())){
                        fetch = true;
                    }
                    if(ActionType.Put.toString().equals(vehicleAction.getActionType())){
                        put = true;
                    }
                }
            }
            Map<String,AppointResource> appointResourceMap = customAction.getTargetAction().getTarget();
            List<String> sort = taskHandlerBase(vehicleTask).sortFindResource(appointResourceMap,vehicleTask,customAction.getName(),customAction.getCode(),customAction.getReplaceParams(),vehicleTask.getActualTarget(),vehicleTaskPrepare);
            if(sort == null){
                return score-noResourceScore;
            }
            String paramType = null;
            String type = null;
            List<String> codes = null;
            AppointResource appointResource = appointResourceMap.get(ParamType.TARGET.toString());
            String appointResourceType = ReplaceUtil.getResourceType(appointResource,null,null,null,vehicleTask.getRequestParams(),vehicleTask.getActualTarget());
            if(appointResourceType.contains(ParamType.LOAD.toString()) || appointResourceType.contains(ParamType.STORE.toString())){
                String relyType = appointResourceType.split("_")[1];
                AppointResource relyAppoint = appointResourceMap.get(relyType);
                if(relyAppoint != null){
                    String relyAppointType = ReplaceUtil.getResourceType(relyAppoint,null,null,null,vehicleTask.getRequestParams(),vehicleTask.getActualTarget());
                    if(relyAppointType.contains(relyType)){
                        paramType = relyAppoint.getParamType();
                        type = relyAppointType;
                        codes = relyAppoint.getCode();
                    }else{
                        String finalType = relyAppointType.split("_")[1];
                        AppointResource finalAppoint = appointResourceMap.get(finalType);
                        if(finalAppoint != null){
                            paramType = finalAppoint.getParamType();
                            type = ReplaceUtil.getResourceType(finalAppoint,null,null,null,vehicleTask.getRequestParams(),vehicleTask.getActualTarget());
                            codes = finalAppoint.getCode();
                        }
                    }
                }

            }else{
                paramType = appointResource.getParamType();
                type = appointResourceType;
                codes = appointResource.getCode();
            }
            List<String> resourceCodes = new ArrayList<>();
            if(!CollectionUtils.isEmpty(codes)){
                for(String paramCode : codes){
                    if(paramCode.startsWith("@")){
                        List<String> paramCodes = ReplaceUtil.getActionCodes(customAction.getReplaceParams(),vehicleTask.getRequestParams(),vehicleTask.getActualTarget(),paramCode);
                        if(!CollectionUtils.isEmpty(paramCodes)){
                            resourceCodes.addAll(paramCodes);
                        }
                    }else{
                        resourceCodes.add(paramCode);
                    }
                }
            }
            ParamType resourceType = ParamType.valueOf(type.replace("_GROUP",""));
            List<ResourceScore> scores = new ArrayList<>();
            String mapScopeCode = null;
            if(customAction.getPathCode() != null){
                mapScopeCode = customAction.getPathCode().get(vehicleInfo.getCurrentMapId());
            }
            mapScopeCode = mapService.getScopeCode(commonSiteMemory.getSiteId(),mapScopeCode,vehicleInfo,vehicleInfo.getCurrentMapId());
            if(type.contains(ParamType.GROUP.toString())){
                List<ResourceGroup> resourceGroups = null;
                if(CollectionUtils.isEmpty(resourceCodes)){
                    resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleInfo.getId(),resourceType.toString());
                }else{
                    List<ResourceGroup> groupMap = commonSiteMemory.getCustomGroups(resourceCodes);
                    if(!CollectionUtils.isEmpty(groupMap)){
                        resourceGroups = new ArrayList<>(groupMap);
                    }
                }

                if(!CollectionUtils.isEmpty(resourceGroups)){
                    for(ResourceGroup resourceGroup : resourceGroups){
                        scores.addAll(customTaskDispatcher.computeScore(paramType,resourceGroup.getMembers(),resourceType,vehicleType,commonSiteMemory,layout.getSysCellMap().get(vehicleCell),customLoadParams,vehicleInfo,mapScopeCode,vehicleTask,new VehicleTaskPrepare(vehicleInfo.getId(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(),vehicleInfo.getVehicleModel()),customAction.getCode(),true, resourceGroup.getSortType()));
                    }
                    if(CollectionUtils.isEmpty(scores)){
                        vehicleTaskPrepare.setFailedReasons(vehicleInfo.getId(),MessageConstant.platform_task_failed_noPath);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        return score-noResourceScore;
                    }
                }
            }else if(!CollectionUtils.isEmpty(resourceCodes)){
                scores.addAll(customTaskDispatcher.computeScore(paramType,resourceCodes,resourceType,vehicleType,commonSiteMemory,layout.getSysCellMap().get(vehicleCell),customLoadParams,vehicleInfo,mapScopeCode,vehicleTask,new VehicleTaskPrepare(vehicleInfo.getId(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(),vehicleInfo.getVehicleModel()),customAction.getCode(),true, SortType.Distance));
                if(CollectionUtils.isEmpty(scores)){
                    vehicleTaskPrepare.setFailedReasons(vehicleInfo.getId(),MessageConstant.platform_task_failed_noPath);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    return score-noResourceScore;
                }
            }

            if(!CollectionUtils.isEmpty(scores)){
                double distanceScore = 0;
                for(ResourceScore resourceScore : scores){
                    //检测当前点和小车当前点是否一致并且是否需要取载具
                    boolean flag = true;
                    if(fetch && resourceScore.getItemCell() != null){
                        if(ParamType.STORE.equals(resourceType)){
                            if(CollectionUtils.isEmpty(prepareResourceDTO.getStorageLoads().get(resourceScore.getItem()))){
                                flag = false;
                            }
                        }else if(ParamType.STATION.equals(resourceType)){
                            Station station = MatrixMapUtil.getStationByStationCode(layout,resourceScore.getItem());
                            if(station != null){
                                if(CollectionUtils.isEmpty(prepareResourceDTO.getLocationLoads().get(station.getStopLocationId()))){
                                    flag = false;
                                }
                            }else{
                                flag = false;
                            }
                        }else{
                            if(CollectionUtils.isEmpty(prepareResourceDTO.getLocationLoads().get(resourceScore.getItemCell().getLocationId()))){
                                flag = false;
                            }
                        }
                    }
                    if(flag){
                        if(fetch && resourceScore.getItemCell() != null && resourceScore.getItemCell().getLocationId().equals(vehicleCell)){
                            distanceScore = fetchCoefficient;
                            break;
                        }
                    }
                    distanceScore = distanceScore+resourceScore.getScore();
                    if(resourceScore.getItemCell() != null){
                        appointMap.put(ParamType.VEHICLE +Constant.HYPHEN+ParamType.CELL,resourceScore.getItemCell().getLocationId());
                    }
                }
                score = score+distanceScore;
            }else{
                score = score-noResourceScore;
            }
        }
        rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]小车[{}]计算资源任务分数[{}]耗时:{}",vehicleTask.getTaskId(),vehicleInfo.getVehicleCode(),score,System.currentTimeMillis()-time);
        return score;
    }

    protected void vehicleCanNotUse(VehicleInfo vehicleInfo,CommonSiteMemory commonSiteMemory,String messageCode,String... args){
        VehicleTaskPrepare vehicleTaskPrepare = new VehicleTaskPrepare();
        vehicleTaskPrepare.setVehicleCode(vehicleInfo.getVehicleCode());
        vehicleTaskPrepare.setVehicleType(vehicleInfo.getVehicleType());
        vehicleTaskPrepare.setVehicleModel(vehicleInfo.getVehicleModel());
        vehicleTaskPrepare.setVehicleUniqueId(vehicleInfo.getId());
        vehicleTaskPrepare.setFailedReasons(messageCode,messageCode,args);
        commonSiteMemory.getVehicleCanNotUse().putIfAbsent(vehicleInfo.getId(),vehicleTaskPrepare);
        //rmsLogService.trace(vehicleInfo.getSiteId(),"小车[{}]无法使用:{}",vehicleInfo.getVehicleCode(),Util.GSON.toJson(vehicleTaskPrepare));
    }

    private void checkNeedRestVehicle(Integer siteId, CommonSiteMemory commonSiteMemory, List<VehicleTask> pipelineTasks){
        try {
            String goToRest = formTemplateService.getParamValue(siteId, "All", "goToRest", true);
            if(!"NotGoBack".equals(goToRest)){
                List<String> appointVehicleIds = new ArrayList<>();
                String type = "NoPrepareTask";
                if(!goToRest.equals(type)){
                    appointVehicleIds = pipelineTasks.stream().filter(vehicleTask -> vehicleTask.getAppointedVehicleUniqueId() != null).map(VehicleTask::getAppointedVehicleUniqueId).collect(Collectors.toList());
                }
                Iterator<VehicleWorkStatusDTO> iterator = commonSiteMemory.getVehicleWorkStatusMap().values().iterator();
                while (iterator.hasNext()){
                    try {
                        VehicleWorkStatusDTO vehicleWorkStatusDTO = iterator.next();
                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleWorkStatusDTO.getVehicleCode(), vehicleWorkStatusDTO.getVehicleModel());
                        if(vehicleInfo == null){
                            continue;
                        }
                        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                        if(vehicle == null){
                            continue;
                        }
                        if(vehicle.getMaintain() == null || vehicle.getMaintain()){
                            continue;
                        }
                        //判断小车是否已经在休息点
                        String currentLocationId = vehicleInfo.getCurrentLocationId();
                        if(currentLocationId == null){
                            continue;
                        }
                        if(goToRest.equals(type) && !org.apache.commons.collections.CollectionUtils.isEmpty(pipelineTasks)){
                            continue;
                        }
                        if(!goToRest.equals(type) && !org.apache.commons.collections.CollectionUtils.isEmpty(appointVehicleIds) && appointVehicleIds.contains(vehicleInfo.getId())){
                            continue;
                        }
                        //这个车有任务了，从回休息区的列表移除
                        String currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleWorkStatusDTO.getVehicleCode(), vehicleWorkStatusDTO.getVehicleModel());
                        if (!StringUtils.isEmpty(currentTaskId)){
                            commonSiteMemory.removeLeaveVehicle(vehicleWorkStatusDTO.getVehicleCode(), vehicleWorkStatusDTO.getVehicleModel());
                            continue;
                        }
                        if (VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) && !commonSiteMemory.getNeedLeaveVehicle().containsKey(vehicleInfo.getId())){
                            rmsLogService.debug(siteId, "小车[{}],状态[{}]加入等待回休息区内存",vehicleWorkStatusDTO.getId(),vehicleWorkStatusDTO.getVehicleStatus());
                            commonSiteMemoryService.addLeaveVehicle(vehicleWorkStatusDTO.getVehicleCode(), vehicleWorkStatusDTO.getVehicleModel(), null, null, commonSiteMemory);
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"小车自动回休息点异常[{}]",Util.getExceptionInfo(e));
                    }
                }
            }
        }catch (Exception exception){
            rmsLogService.error(siteId,"小车自动回休息点异常[{}]",Util.getExceptionInfo(exception));
        }
    }

    /**
     * 处理生成的任务的笛卡尔积
     *
     * @param siteId
     * @param commonSiteMemory
     * @param prepareTaskList
     */
    protected void precessPrePareTaskList(Integer siteId, CommonSiteMemory commonSiteMemory, List<PrepareTaskDTO> prepareTaskList, List<TaskLimiter> taskLimiters, PrepareResourceDTO prepareResourceDTO) {
        if (org.apache.commons.collections.CollectionUtils.isEmpty(prepareTaskList)) {
            return;
        }
        TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
        TaskBaseStrategyValue taskBaseStrategyValue = taskHoursStrategy.getTaskBaseStrategyValue();
        boolean useRestVehicle = taskBaseStrategyValue.isUseRestVehicle();
        boolean useLastVehicle = taskBaseStrategyValue.isUseLastVehicle();
        prepareTaskList = sortTask(prepareTaskList,commonSiteMemory);



//        wcsLogService.info(siteId, "生成的笛卡尔积大小为:{}", prepareTaskList.size());
//        wcsLogService.info(siteId, "生成的笛卡尔积为:{}", prepareTaskList.toString());
        String vehicleCode;
        String vehicleType;
        String vehicleModel;
        List<String> loadIds;
        String currentTaskId;
        ResultDTO<VehicleTaskPrepare> resultDTO = null;
        Set<String> preLockPodIdSet = new HashSet<>();
        Set<String> preLockVehicleUniqueIdSet = new HashSet<>();
        Set<String> preLockTaskIdSet = new HashSet<>();

        Map<String,String> useBestVehicle = new NullSafeConcurrentMap<>();

        PrepareTaskDTO prepareTaskDTO;
        for (int i = 0; i < prepareTaskList.size(); i++) {
            prepareTaskDTO = prepareTaskList.get(i);
            currentTaskId = prepareTaskDTO.getVehicleTask();
            vehicleCode = prepareTaskDTO.getVehicleCode();
            vehicleType = prepareTaskDTO.getVehicleType();
            vehicleModel = prepareTaskDTO.getVehicleModel();
            String vehicleUniqueId = Util.createId(siteId,vehicleModel,vehicleCode);
            loadIds = prepareTaskDTO.getLoadIds();
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(currentTaskId);
            if(vehicleTask == null){
                prepareTaskDTO.setFailedReason("noTask");
                continue;
            }
            if (preLockTaskIdSet.contains(currentTaskId)) {
                //wcsLogService.debug(siteId, "任务[{}]已设置，跳过当前pipeline!", currentTaskId);
                prepareTaskDTO.setFailedReason("taskSkip");
                continue;
            }
            if(taskHandlerBase(vehicleTask).skipTask(currentTaskId,commonSiteMemory)){
                preLockTaskIdSet.add(currentTaskId);
                prepareTaskDTO.setFailedReason("taskSkip");
                continue;
            }
            VehicleTaskPrepare vehicleTaskPrepare = new VehicleTaskPrepare();
            vehicleTaskPrepare.setVehicleUniqueId(vehicleUniqueId);
            vehicleTaskPrepare.setScore(prepareTaskDTO.getScore());
            vehicleTaskPrepare.setVehicleCode(vehicleCode);
            vehicleTaskPrepare.setVehicleType(vehicleType);
            vehicleTaskPrepare.setVehicleModel(vehicleModel);


            if (preLockVehicleUniqueIdSet.contains(vehicleUniqueId)) {
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useWorkingVehicle,MessageConstant.platform_task_failed_useWorkingVehicle,vehicleUniqueId);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,currentTaskId,vehicleUniqueId,vehicleTaskPrepare);
                prepareTaskDTO.setFailedReason("vehicleIsUse");
                continue;
            }
            if(useBestVehicle.containsKey(currentTaskId)){
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useBestVehicle,MessageConstant.platform_task_failed_useBestVehicle,currentTaskId,useBestVehicle.get(currentTaskId));
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,currentTaskId,vehicleUniqueId,vehicleTaskPrepare);
                prepareTaskDTO.setFailedReason("useBestVehicle");
                continue;
            }
            //查询是否被限流
            if(!VehicleStatus.StandBy.equals(prepareTaskDTO.getVehicleStatus())){
                String vehicleTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
                if(!currentTaskId.equals(vehicleTaskId)){
                    CustomTask customTask = commonSiteMemory.getVehicleCustomTask(currentTaskId);
                    CustomStart customStart = customTask.getCustomStart();
                    String type = ReplaceUtil.getResourceType(customStart.getVehicle(),null,null,null, vehicleTask.getRequestParams(), vehicleTask.getActualTarget());
                    boolean canUse = false;
                    List<String> codes = customStart.getVehicle().getCode();
                    if(type != null && type.contains(ParamType.GROUP.toString())){
                        for(String code : codes){
                            if(canUse){
                                break;
                            }
                            if(code.startsWith("@")){
                                List<String> result = ReplaceUtil.getParamValue(code,vehicleTask.getRequestParams());
                                if(result != null){
                                    for(String group : result){
                                        ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(group);
                                        if(resourceGroup != null && resourceGroup.getMembers() != null && resourceGroup.getMembers().contains(vehicleUniqueId)){
                                            TaskLimiter taskLimiter = taskHandlerBase(vehicleTask).taskPrepareLimit(vehicleTask,resourceGroup.getCode(),ParamType.VEHICLE+"_"+ParamType.GROUP,taskLimiters,commonSiteMemory);
                                            if(taskLimiter == null){
                                                canUse = true;
                                                break;
                                            }
                                        }
                                    }
                                }else{
                                    canUse = true;
                                }
                            }else{
                                ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(code);
                                if(resourceGroup != null && resourceGroup.getMembers() != null && resourceGroup.getMembers().contains(vehicleUniqueId)){
                                    TaskLimiter taskLimiter = taskHandlerBase(vehicleTask).taskPrepareLimit(vehicleTask,resourceGroup.getCode(),ParamType.VEHICLE+"_"+ParamType.GROUP,taskLimiters,commonSiteMemory);
                                    if(taskLimiter == null){
                                        canUse = true;
                                        break;
                                    }
                                }
                            }
                        }
                    }else{
                        canUse = true;
                    }
                    if(!canUse){
                        if(vehicleTaskPrepare != null){
                            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleGroupIsLimit,MessageConstant.platform_task_failed_vehicleGroupIsLimit,vehicleUniqueId);
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,currentTaskId,vehicleUniqueId,vehicleTaskPrepare);
                        }
                        prepareTaskDTO.setFailedReason("vehicleGroupIsLimit");
                        continue;
                    }
                    String lockVehicleUniqueId = commonSiteMemory.getTaskCurrentVehicle(vehicleTask.getTaskId());
                    if(lockVehicleUniqueId != null && lockVehicleUniqueId.equals(vehicleUniqueId)){

                    }else{
                        TaskLimiter vehicleTypeLimit = taskHandlerBase(vehicleTask).taskPrepareLimit(vehicleTask,vehicleType,ParamType.VEHICLE+"_"+ParamType.TYPE,taskLimiters,commonSiteMemory);

                        if(vehicleTypeLimit != null){
                            if(vehicleTaskPrepare != null){
                                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleTypeIsLimit,MessageConstant.platform_task_failed_vehicleTypeIsLimit,vehicleType);
                                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,currentTaskId,vehicleUniqueId,vehicleTaskPrepare);
                            }
                            prepareTaskDTO.setFailedReason("vehicleTypeIsLimit");
                            continue;
                        }
                        String limitId = Util.createId(siteId,vehicleModel,vehicleCode);
                        TaskLimiter taskLimiter = taskHandlerBase(vehicleTask).taskPrepareLimit(vehicleTask,limitId,ParamType.VEHICLE.toString(),taskLimiters,commonSiteMemory);
                        if(taskLimiter != null){
                            if(vehicleTaskPrepare != null){
                                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleIsLimit,MessageConstant.platform_task_failed_vehicleIsLimit,vehicleTask.getCustomName(),Util.GSON.toJson(taskLimiter.getResourceCodes()),taskLimiter.getLimitType(),String.valueOf(taskLimiter.getLimitNum()));
                                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,currentTaskId,vehicleUniqueId,vehicleTaskPrepare);
                            }
                            prepareTaskDTO.setFailedReason("vehicleIsLimit");
                            continue;
                            //throw new LatentWcsException(ResultCode.FAILED.getCode(), "wcs.wcsException.task.taskIsLimit",customTaskLimiter.getGroupName(),customTaskLimiter.getGroupTypeName(),customTaskLimiter.getLimitNum());
                        }
                    }
                }
            }

            //使用工作中的vehicle则只看货架
            String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
            boolean useRest = false;
            if(!StringUtils.isEmpty(taskId)){
                VehicleTask rest = commonSiteMemory.getTaskFromExecute(taskId);
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                if(rest != null && taskService.checkVehicleCanInterrupter(useRestVehicle,vehicleInfo,commonSiteMemory)){
                    useRest = true;
                }
            }
            if (prepareTaskDTO.getVehicleWorking() && taskId != null && !taskId.equals(currentTaskId) && !useRest) {
                preLockVehicleUniqueIdSet.add(vehicleUniqueId);
                preLockTaskIdSet.add(currentTaskId);

                if (vehicleTask.getStartWaitVehicleTimeStamp() == null) {
                    vehicleTask.setStartWaitVehicleTimeStamp(System.currentTimeMillis());
                }
                //wcsLogService.debug(siteId, "任务[{}]绑定working状态的小车[{}]成功!等待小车完成任务!", currentTaskId, vehicleCode);
//                    vehicleTask.setPrepareFailedReasonKey("等待working状态的vehicleCode:" + vehicleCode + ",预计空闲时间" + prepareTaskDTO.getWaitTime() + ",距离:" + prepareTaskDTO.getDistance() + ",vehicle目标点:" + prepareTaskDTO.getVehicleTarget() + ",首次绑定时间:" + vehicleTask.getStartWaitVehicleTime() + ",本次排名:" + i);
                if(vehicleTaskPrepare != null){
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_waitWorkingVehicle,MessageConstant.platform_task_failed_waitWorkingVehicle,vehicleCode, String.valueOf(prepareTaskDTO.getWaitTime()), String.valueOf(prepareTaskDTO.getDistance()), String.valueOf(prepareTaskDTO.getVehicleTarget()), String.valueOf(vehicleTask.getStartWaitVehicleTimeStamp()), String.valueOf(i));
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,currentTaskId,vehicleUniqueId,vehicleTaskPrepare);
                }
                prepareTaskDTO.setFailedReason("waitWorkingVehicle");
            } else {
                try {
                    long time = System.currentTimeMillis();
                    vehicleTask.setCurrentVehicleCode(vehicleCode);
                    vehicleTask.setVehicleType(vehicleType);
                    vehicleTask.setVehicleModel(vehicleModel);
                    resultDTO = taskHandlerBase(vehicleTask).prepare(vehicleTask, commonSiteMemory, prepareTaskDTO.getMemoryNeedLockDTO());
                    if (resultDTO != null && "0".equals(resultDTO.getCode())) {
                        //preLockPodIdSet.add(podId);
                        preLockVehicleUniqueIdSet.add(vehicleUniqueId);
                        preLockTaskIdSet.add(currentTaskId);
                        taskService.sendTaskStatusChange(vehicleTask, TaskStatus.Executing);
                        transferToExecute(vehicleTask, commonSiteMemory);
                        prepareTaskDTO.setFailedReason("success");
                        rmsLogService.debug(siteId, "Pipeline任务[{}]锁定小车[{}]成功,花费时间[{}]!", currentTaskId,vehicleUniqueId, System.currentTimeMillis()-time);
                    }else{
                        prepareTaskDTO.setFailedReason("failed");
                        if(resultDTO != null){
                            VehicleTaskPrepare taskPrepare = resultDTO.getData();
                            if(useLastVehicle){
                                boolean currentVehicleUse = true;
                                //跨楼层的车不用
                                //车身上有载具的不用
                                if(taskPrepare != null && taskPrepare.getFailedReasonKeys() != null && taskPrepare.getFailedReasonKeys().containsValue(MessageConstant.platform_task_failed_logicIsNotSame)){
                                    currentVehicleUse = false;
                                }else{
                                    if(VehicleStatus.StandBy.equals(prepareTaskDTO.getVehicleStatus())){
                                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                                        if(vehicleInfo != null && !org.apache.commons.collections.CollectionUtils.isEmpty(vehicleInfo.getContainers())){
                                            for(Container container : vehicleInfo.getContainers()){
                                                if(!StringUtils.isEmpty(container.getLoadCode()) && !container.getLoadCode().equals("0")){
                                                    currentVehicleUse = false;
                                                    break;
                                                }
                                            }
                                        }
                                    }
                                }
                                if(currentVehicleUse){
                                    useBestVehicle.put(currentTaskId,vehicleUniqueId);
                                    rmsLogService.debug(siteId, "任务[{}]准备资源失败，记录最近小车[{}]!", currentTaskId, vehicleUniqueId);
                                }
                            }

                        }
                    }
                } catch (Throwable e) {
                    boolean flag = false;
                    String message = Util.getExceptionInfo(e);
                    if(message == null && vehicleTask.getPrepareFailedReasonKey() != null && vehicleTask.getPrepareFailedReasonParam() != null){
                        flag = true;
                    }else if(message != null && !message.equals(vehicleTask.getPrepareFailedReasonKey())){
                        flag = true;
                    }else if(message != null && message.contains("com.dao")){
                        flag = true;
                    }
                    if(flag){
                        rmsLogService.error(siteId, e, "任务[{}]prepare阶段,发生错误[{}]", currentTaskId, Util.getExceptionInfo(e));
                    }
                }
            }
        }
        commonSiteMemory.setPrepareTaskList(prepareTaskList);
    }

    //刷新waiting小车
    public void refreshWaitingVehicle(CommonSiteMemory commonSiteMemory) {
        long time = System.currentTimeMillis();
        List<VehicleWorkStatusDTO> vehicleWorkStatusDTOS = commonSiteMemory.getAllVehicleWorkStatus();
        for(VehicleWorkStatusDTO vehicleWorkStatusDTO : vehicleWorkStatusDTOS){
            if(!VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus()) || vehicleWorkStatusDTO.getVehicleWaitTask() == null || vehicleWorkStatusDTO.getVehicleWaitTask().getWaitTime() == null){
                continue;
            }
            //检测有没有任务，有任务就得等任务进入wait状态后在计时
            //没有任务就从当前状态开始计时
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecuteByVehicleCode(vehicleWorkStatusDTO.getVehicleCode(),vehicleWorkStatusDTO.getVehicleModel());
            boolean flag = false;
            if(vehicleTask == null || TaskStatus.Wait.equals(vehicleTask.getTaskStatus())){
                flag = true;
            }
            if(!flag){
                continue;
            }
            double waitTime = vehicleWorkStatusDTO.getVehicleWaitTask().getWaitTime();
            if(vehicleWorkStatusDTO.getVehicleWaitTask().getCurrentTime() == null){
                vehicleWorkStatusDTO.getVehicleWaitTask().setCurrentTime(System.currentTimeMillis());
            }

            Long currentTime = vehicleWorkStatusDTO.getVehicleWaitTask().getCurrentTime();
            if(waitTime > 0){
                Integer            speedValue;
                Object simulatorConfigService = SpringUtil.getBean(Constant.SIMULATOR_HANDLER + Constant.CONFIG);
                if (simulatorConfigService != null){
                    speedValue = ((SimulatorConfigService)simulatorConfigService).getSpeedValue(commonSiteMemory.getSiteId());
                } else {
                    speedValue = 1;
                }
                double resultWaitTime = waitTime * 1000 / speedValue;
                boolean waitFlag = time - currentTime >= resultWaitTime;
                rmsLogService.trace(commonSiteMemory.getSiteId(),"小车[{}]等待状态是否恢复[{}],等待时间[{}],实际等待时间[{}]!",vehicleWorkStatusDTO.getVehicleCode(),waitFlag,resultWaitTime,time - currentTime);
                if(waitFlag){
                    //String taskId = latentSiteMemory.getVehicleCurrentTaskId(vehicleWorkStatusDTO.getVehicleCode());
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleWorkStatusDTO.getVehicleModel());
                    Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleWorkStatusDTO.getVehicleCode(),vehicleWorkStatusDTO.getVehicleModel());
                    VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
                    if(vehicleTask == null){
                        vehicleStatusService.goIntoVehicleStatusIdle(vehicleWorkStatusDTO.getSiteId(),vehicleWorkStatusDTO.getVehicleCode(),vehicleWorkStatusDTO.getVehicleModel());
                    }else{
                        vehicleStatusService.goIntoVehicleStatusWorking(vehicleWorkStatusDTO.getSiteId(),vehicleWorkStatusDTO.getVehicleCode(),vehicleWorkStatusDTO.getVehicleModel());
                        //查看下一个节点任务资源是否锁定，无锁定则转入pipeline
                        Integer nextStep = vehicleTask.getCurrentStepId() + 1;
                        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
                        if(vehicleTask.getCurrentStepId() >= customTask.getActionCodes().size()-1){
                            //等待结束走任务end
                            taskHandlerBase(vehicleTask).end(vehicleTask,vehicleTask.getCurrentStepId(),commonSiteMemory);
                        }else{
                            vehicleTask.setCurrentStepId(nextStep);
                            String nextActionCode = customTask.getActionCodes().get(nextStep);
                            String paramKey = ReplaceUtil.getStepActionParamKey(customTask,nextActionCode);
                            String stepResource = Constant.stepTargetResource+"-"+paramKey;
                            String stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
                            if(customTask.getActualTarget().containsKey(stepResource) && customTask.getActualTarget().containsKey(stepResourceType)){
                                vehicleTask.resetPart();
                                vehicleTask.setTaskStatus(TaskStatus.Executing);
                            }else{
                                //转入pipeline
                                vehicleTask.setCanUseVehicles(Arrays.asList(vehicleWorkStatusDTO.getId()));
                                commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
                                commonSiteMemory.fastSaveTaskToPipeline(vehicleTask);
                                taskService.formatTaskLog(vehicleTask.getTaskId(),vehicle.getVehicleCode(),vehicle.getVehicleType(),vehicle.getVehicleModel(),vehicle.getSiteId(),TaskProcess.PREPARE.toString(),TaskProcess.PREPARE.getName(),TaskProcess.PREPARE.getDesc(),null);

                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 为需要离开当前点的vehicle下发回休息区任务
     *
     * @param siteId
     * @param commonSiteMemory
     */
    protected void vehicleNeedLeave(Integer siteId, CommonSiteMemory commonSiteMemory, List<VehicleTask> pipelineTasks, PrepareResourceDTO prepareResourceDTO) {
        this.checkNeedRestVehicle(siteId, commonSiteMemory, pipelineTasks);
        TaskBaseStrategyValue taskBaseStrategyValue = commonSiteMemory.getCurrentTaskStrategy().getTaskBaseStrategyValue();
        boolean appointVehicleRest = formTemplateService.getParamValue(siteId, "All", "appointVehicleRest", false);
        Long restIntervalTime = taskBaseStrategyValue.getRestIntervalTime();
        Map<String,ResourceLeave> needLeaveSet = commonSiteMemory.getNeedLeaveVehicle();
        List<String> appointVehicleIds = new ArrayList<>();
        if(!appointVehicleRest){
            appointVehicleIds = pipelineTasks.stream().filter(vehicleTask -> vehicleTask.getAppointedVehicleUniqueId() != null).map(VehicleTask::getAppointedVehicleUniqueId).collect(Collectors.toList());
        }
        if (!MapUtils.isEmpty(needLeaveSet)) {
            Iterator iter = needLeaveSet.keySet().iterator();
            long currentTime = System.currentTimeMillis();
            while (iter.hasNext()) {
                String id = (String)iter.next();
                String taskId = null;
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(id);
                rmsLogService.debug(siteId,"小车[{}]准备回休息区!",id);
                if (vehicleInfo == null) {
                    iter.remove();
                    needLeaveSet.remove(id);
                    commonSiteMemory.removeLeaveTime(id);
                    rmsLogService.debug(siteId,"小车[{}]内存不存在，无法回休息区!",id);
                    continue;
                }
                Vehicle vehicle = commonSiteMemory.getVehicleMap().get(id);
                if (vehicle == null){
                    iter.remove();
                    needLeaveSet.remove(id);
                    commonSiteMemory.removeLeaveTime(id);
                    rmsLogService.debug(siteId,"小车[{}]内存不存在，无法回休息区!",id);
                    continue;
                }
                if(vehicle.getMaintain() == null || vehicle.getMaintain()){
                    iter.remove();
                    needLeaveSet.remove(id);
                    commonSiteMemory.removeLeaveTime(id);
                    rmsLogService.debug(siteId,"小车[{}]维护中，无法回休息区!",id);
                    continue;
                }

                taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                if (taskId != null && commonSiteMemory.getTaskFromExecute(taskId) != null) {
                    iter.remove();
                    needLeaveSet.remove(id);
                    commonSiteMemory.removeLeaveTime(id);
                    rmsLogService.debug(siteId,"小车[{}]存在任务[{}]，无法回休息区!",id,taskId);
                    continue;
                }
                if(!appointVehicleRest){
                    if(appointVehicleIds.contains(id)){
                        iter.remove();
                        needLeaveSet.remove(id);
                        commonSiteMemory.removeLeaveTime(id);
                        continue;
                    }
                }
                String customCode = customTaskService.getNormalTaskCustomCode(siteId,vehicleInfo.getId(),VehicleTaskType.RUN_TO_REST);
                if(customCode == null){
                    iter.remove();
                    needLeaveSet.remove(id);
                    commonSiteMemory.removeLeaveTime(id);
                    rmsLogService.debug(siteId,"回休息区任务不存在，小车[{}]无法回休息区!",id);
                    continue;
                }
                VehicleWorkStatusDTO vehicleWorkStatusDTO = prepareResourceDTO.getVehicleStatuses().get(id);
                if(vehicleWorkStatusDTO == null){
                    commonSiteMemory.addLeaveTime(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                    continue;
                }
                if(!VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) && !VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){
                    commonSiteMemory.addLeaveTime(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                    continue;
                }
                Long time = commonSiteMemory.getLeaveTime().get(id);
                if(time != null && currentTime-time.longValue()<restIntervalTime*1000){
                    continue;
                }
                CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                customTaskDTO.setCode(customCode);
                customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
                customTaskDTO.setSiteId(siteId);
                Map<String,Object> params = new NullSafeConcurrentMap<>();
                params.put("vehicle",vehicleInfo.getId());
                params.put("appoint_vehicle",true);
                ResourceLeave resourceLeave = needLeaveSet.get(id);

                if(resourceLeave != null){
                    customTaskDTO.setItem(resourceLeave.getItem());
                    params.put("rest_target",resourceLeave.getBackZones());
                }

                customTaskDTO.setNeedCatch(false);
                customTaskDTO.setParams(params);
                try {
                    VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                    if (vehicleTask != null && vehicleTask.getTaskId() != null) {
                        iter.remove();
                        needLeaveSet.remove(id);
                        commonSiteMemory.removeLeaveTime(id);
                        rmsLogService.debug(siteId,"小车[{}]生成回休息区任务[{}]!",id,vehicleTask.getTaskId());
                    }else{
                        commonSiteMemory.addLeaveTime(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                    }
                }catch (Exception e){
                    //rmsLogService.error(siteId,"小车[{}]回休息区失败:{}!",vehicleInfo.getId(),Util.getExceptionInfo(e));
                    e.printStackTrace();
                }

            }
        }
        //根据系统参数判断空闲小车是否回休息区

        //刷新需要回休息区的vehicle
        //commonSiteMemory.clearNeedLeaveVehicle();
    }

    protected void loadNeedLeave(Integer siteId, CommonSiteMemory commonSiteMemory){
        List<String> taskLoads = commonSiteMemory.getLoadPipelineTask();
        Map<String,ResourceLeave> needLeaveSet = commonSiteMemory.getNeedLeaveLoad();
        if (!MapUtils.isEmpty(needLeaveSet)) {
            Iterator iter = needLeaveSet.keySet().iterator();

            while (iter.hasNext()) {
                String id = (String)iter.next();
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(id);
                if (vehicleInfo == null) {
                    iter.remove();
                    needLeaveSet.remove(id);
                    commonSiteMemory.removeLeaveTime(id);
                    continue;
                }

                Map<String,Object> additional = vehicleInfo.getAdditional();

                for(Container container : vehicleInfo.getContainers()){
                    if(container.getLoadUniqueId() != null && !container.getLoadUniqueId().equals("0")){
                        String loadId = container.getLoadUniqueId();
                        Load load = commonSiteMemory.getLoadById(loadId);
                        if (load == null || load.getDisabled() == null || load.getDisabled()) {
                            iter.remove();
                            needLeaveSet.remove(id);
                            commonSiteMemory.removeLeaveTime(id);
                            if(additional != null){
                                additional.remove("leaveLoad");
                            }
                            break;
                        }

                        if (taskLoads != null && taskLoads.contains(loadId)) {
                            rmsLogService.debug(siteId,"载具[{}]无需回储位,当前已有任务准备使用载具!",loadId);
                            iter.remove();
                            needLeaveSet.remove(id);
                            commonSiteMemory.removeLeaveTime(id);
                            if(additional != null){
                                additional.remove("leaveLoad");
                            }
                            break;
                        }

                        String taskId = commonSiteMemory.getLoadLockMap().get(loadId);
                        if (taskId != null && commonSiteMemory.getTaskFromExecute(taskId) != null){
                            rmsLogService.debug(siteId,"载具[{}]无需回储位,当前已有任务准备使用载具!",loadId);
                            iter.remove();
                            needLeaveSet.remove(id);
                            commonSiteMemory.removeLeaveTime(id);
                            if(additional != null){
                                additional.remove("leaveLoad");
                            }
                            break;
                        }


                        String customCode = customTaskService.getNormalTaskCustomCode(siteId,vehicleInfo.getId(),VehicleTaskType.CARRY_LOAD);
                        if(customCode == null){
                            iter.remove();
                            needLeaveSet.remove(id);
                            commonSiteMemory.removeLeaveTime(id);
                            if(additional != null){
                                additional.remove("leaveLoad");
                            }
                            break;
                        }
                        CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                        customTaskDTO.setCode(customCode);
                        customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
                        Map<String,Object> params = new NullSafeConcurrentMap<>();
                        customTaskDTO.setSiteId(siteId);

                        params.put("fetch_load",loadId);
                        params.put("fetch_load_type",ParamType.LOAD.toString());
                        params.put("fetch_load_target_type","FROM_"+ParamType.LOAD);
                        params.put("fetch_load_storage_type","FROM_"+ParamType.LOAD);

                        params.put("put_target_type","FROM_"+ParamType.STORE);
                        params.put("put_storage_type",ParamType.STORE);

                        ResourceLeave resourceLeave = needLeaveSet.get(id);
                        if(resourceLeave != null){
                            customTaskDTO.setItem(resourceLeave.getItem());
                            params.put("put_storage",resourceLeave.getBackZones());
                        }
                        params.put("vehicle",vehicleInfo.getId());

                        customTaskDTO.setParams(params);
                        try {
                            VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                            if (vehicleTask != null && vehicleTask.getTaskId() != null) {
                                iter.remove();
                                needLeaveSet.remove(id);
                                commonSiteMemory.removeLeaveTime(id);
                                if(additional != null){
                                    additional.remove("leaveLoad");
                                }
                                break;
                            }
                        }catch (Exception e){
                            rmsLogService.error(siteId,"载具[{}]回储位失败:{}!",vehicleInfo.getId(),Util.getExceptionInfo(e));
                        }
                    }
                }
            }
        }
    }

    /**
     * 为需要离开当前点的vehicle下发回休息区任务
     *
     * @param siteId
     * @param commonSiteMemory
     */
    protected void vehicleNeedCharger(Integer siteId, CommonSiteMemory commonSiteMemory, PrepareResourceDTO prepareResourceDTO) {
        List<VehicleInfo> currentSiteVehicleInfo = vehicleService.getVehicleSortBattery(siteId,true,true);

        for(VehicleInfo vehicleInfo : currentSiteVehicleInfo){
            String id = vehicleInfo.getId();
            ChargerMessage chargerMessage = commonSiteMemory.getNeedChargeVehicle().get(id);
            if(chargerMessage != null){
                Vehicle vehicle = commonSiteMemory.getVehicleMap().get(id);
                if(vehicle == null){
                    commonSiteMemory.getNeedChargeVehicle().remove(id);
                    rmsLogService.debug(siteId,"小车[{}]不存在，无法充电!",id);
                    continue;
                }
                VehicleWorkStatusDTO vehicleWorkStatusDTO = prepareResourceDTO.getVehicleStatuses().get(id);
                if(vehicleWorkStatusDTO == null){
                    commonSiteMemory.getNeedChargeVehicle().remove(id);
                    rmsLogService.debug(siteId,"小车[{}]状态不存在，无法充电!",id);
                    continue;
                }
                if(VehicleStatus.Charging.equals(vehicleWorkStatusDTO.getVehicleStatus())){
                    commonSiteMemory.getNeedChargeVehicle().remove(id);
                    rmsLogService.debug(siteId,"小车[{}]正在充电!",id);
                    continue;
                }
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                if(vehicleModel == null){
                    commonSiteMemory.getNeedChargeVehicle().remove(id);
                    rmsLogService.debug(siteId,"小车[{}]模型不存在，无法充电!",id);
                    continue;
                }
                String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                if (taskId != null) {
                    if(VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){
                        VehicleWaitTask vehicleWaitTask = vehicleWorkStatusDTO.getVehicleWaitTask();
                        if(vehicleWaitTask != null && vehicleWaitTask.getVehicleCanCharge() != null && vehicleWaitTask.getVehicleCanCharge()){

                        }
                    }else{
                        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                        if(vehicleTask != null && VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())){
                            commonSiteMemory.getNeedChargeVehicle().remove(id);
                            rmsLogService.debug(siteId,"小车[{}]正在充电!",id);
                        }else{
                            rmsLogService.trace(siteId,"小车[{}]存在任务[{}]，无法充电!",id,taskId);
                        }
                        continue;
                    }
                }
                ChargingStrategyValue chargingStrategyValue = chargerMessage.getChargingStrategy().getStrategyValue().get(chargerMessage.getChargingStrategy().getChargingStrategyType());
                Boolean isCanCharge = chargingStrategyService.checkIsNeedCharge(vehicle, siteId, chargingStrategyValue.getVehicleChargingBatteryMinValue(), chargingStrategyValue.getVehicleChargingVoltageMinValue(), vehicleInfo);
                if(!isCanCharge){
                    commonSiteMemory.getNeedChargeVehicle().remove(id);
                    rmsLogService.debug(siteId,"小车[{}]电量无需充电!",id);
                    continue;
                }

                if(!VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) && !VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){
                    continue;
                }

                try {
                    VehicleChargeService vehicleChargeService = adapterVehicleService.getVehicleChargeService(vehicleModel.getAdapterType(vehicle));
                    VehicleTask vehicleTask = vehicleChargeService.createChargeTask(siteId,vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel(),chargerMessage.getIsFullCharger(),chargerMessage.getChargingStrategy(),chargerMessage.getIsManualCharge());
                    if(vehicleTask != null){
                        commonSiteMemory.getNeedChargeVehicle().remove(id);
                    }
                }catch (Exception e){
                    chargerMessage.setFailedReason(Util.getExceptionInfo(e));
                }
            }
        }

    }

    /**
     * 从 pipeline 转移到execute
     *
     * @param vehicleTask
     */
    public void transferToExecute(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {
        if (vehicleTask == null) {
            return;
        }

        rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]锁定资源完成,准备执行!",vehicleTask.getTaskId());
        vehicleTask.setTaskStatus(TaskStatus.Executing);
        vehicleTask.resetPart();//TODO v2 将复用的字段归位
        commonSiteMemory.fastRemoveTaskFormPipeline(vehicleTask.getTaskId());
        commonSiteMemory.fastSaveTaskToExecute(vehicleTask);
        commonSiteMemory.getTaskFailedReasons().remove(vehicleTask.getTaskId());
        doExecute(vehicleTask.getSiteId(), vehicleTask.getTaskId(), commonSiteMemory);
    }

    public void executeTask(Integer siteId,String taskId,CommonSiteMemory commonSiteMemory){
        long timeCost = System.currentTimeMillis();
        boolean hasTriedExecuted = false;
        VehicleTask vehicleTask = null;
        boolean lockSuccess = ReentrantLockUtil.tryLock(Constant.TASK_EXECUTE_POOL + taskId);
        writeLog(System.currentTimeMillis()-timeCost,siteId,"任务[{}]抢锁flag[{}]",taskId,lockSuccess);
        if(lockSuccess){
            try {

                vehicleTask = commonSiteMemory.fastGetTaskFromExecute(taskId);
                if (vehicleTask == null) {
                    rmsLogService.debug(siteId, "任务[{}]已经不在执行队列", taskId);
                    writeLog(System.currentTimeMillis()-timeCost,siteId,"任务[{}]检测不存在",taskId);
                    return;
                }

                if(taskHandlerBase(vehicleTask).skipTask(vehicleTask.getTaskId(),commonSiteMemory)){
                    return;
                }

                PathActionTask pathActionTask = commonSiteMemory.getTaskFinished(taskId);
                if(pathActionTask != null){
                    pathActionTaskRepository.save(pathActionTask);
                    taskService.taskStatistic(vehicleTask,pathActionTask);
                    taskHandlerBase(vehicleTask).end(vehicleTask,pathActionTask.getStep(),commonSiteMemory);
                    commonSiteMemory.taskFinishedRemove(taskId);
                }

                vehicleTask = commonSiteMemory.fastGetTaskFromExecute(taskId);
                if (vehicleTask == null) {
                    rmsLogService.debug(siteId, "任务[{}]已经不在执行队列", taskId);
                    writeLog(System.currentTimeMillis()-timeCost,siteId,"任务[{}]完成内存删除",taskId);
                    return;
                }

                //执行NEW状态的或EXECUTE
                if(!TaskStatus.New.equals(vehicleTask.getTaskStatus()) && !TaskStatus.Executing.equals(vehicleTask.getTaskStatus())){
                    return;
                }

                //已经执行
                if ((vehicleTask.getIsExecuted() != null && vehicleTask.getIsExecuted())) {
                    return;
                }


                //延迟执行
                if (vehicleTask.getNextExecuteTimestamp() != null && System.currentTimeMillis() < vehicleTask.getNextExecuteTimestamp()) {
                    return;
                }

                //如果次数超过，将任务变为失败
                if (vehicleTask.getTriedTimes() != null && vehicleTask.getExecuteMaxTry() != null && vehicleTask.getExecuteMaxTry() > 0 && vehicleTask.getTriedTimes() >= vehicleTask.getExecuteMaxTry()) {
                    vehicleTask.setTriedTimes(0);
                    taskHandlerBase(vehicleTask).error(vehicleTask,commonSiteMemory);
                    return;
                }

                //过期将任务变为失败
                if (vehicleTask.getExpiredTimestamp() != null && System.currentTimeMillis() > vehicleTask.getExpiredTimestamp()) {
                    taskHandlerBase(vehicleTask).error(vehicleTask,commonSiteMemory);
                    return;
                }


                //rmsLogService.trace(vehicleTask.getSiteId(), "Execute开始执行任务[{}]", vehicleTask.getTaskId());

                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
                if (vehicleInfo == null) {
                    rmsLogService.warn(siteId, "taskId:{},vehicleCode:{},准备执行时未查询到小车信息", vehicleTask.getTaskId(), vehicleTask.getCurrentVehicleCode());
                    return;
                }
//                    VehicleNoChangeDTO vehicleNoChangeDTO = commonSiteMemory.getFormVehicleNextCellNoChange(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
//                    if (vehicleNoChangeDTO == null){
//                        rmsLogService.warn(siteId, "taskId:{},vehicleCode:{},准备执行时未收到小车请求路径!", vehicleTask.getTaskId(), vehicleTask.getCurrentVehicleCode());
//                        return;
//                    }



                // 任务可以通过急停区域，需要保存该车通过急停区域配置，不可通过则删除
                if (null != vehicleTask.getSiteId() && null != vehicleTask.getCurrentVehicleCode()) {
                    if (null != vehicleTask.getEmergencyAreaChecked() && vehicleTask.getEmergencyAreaChecked()) {
                        commonSiteMemory.saveVehicleEStopFlag(vehicleInfo.getId(), vehicleTask.getEmergencyAreaChecked());
                    } else {
                        commonSiteMemory.removeVehicleEStopFlag(vehicleInfo.getId());
                    }
                }
                rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}][{}]开始计算路径!",vehicleTask.getTaskId(),vehicleTask.getCurrentStepId());
                vehicleTask.setLastExecutedTimestamp(System.currentTimeMillis());
                hasTriedExecuted = true;
                PathActionTask sendPath = taskHandlerBase(vehicleTask).execute(vehicleTask,commonSiteMemory);

                //尝试执行次数+1
                Integer triedTimes = vehicleTask.getTriedTimes();
                if (triedTimes == null) {
                    vehicleTask.setTriedTimes(1);
                } else {
                    vehicleTask.setTriedTimes(++triedTimes);
                }

                //任务开始执行 查看是否有关联任务的告警记录 有则删除
                //alertCenterService.deleteTaskAlert(vehicleTask.getSiteId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId());
                doSending(siteId,vehicleTask,sendPath,commonSiteMemory);
                taskService.saveTask(vehicleTask);
            } catch (RMSException rmsException) {
                boolean error = null != vehicleTask && vehicleTask.getTriedTimes() != null && vehicleTask.getExecuteMaxTry() != null && vehicleTask.getTriedTimes() == vehicleTask.getExecuteMaxTry() - 1;
                if (error) {
                    //wcsLogService.vehicleErrorNotification(vehicleTask.getSiteId(), vehicleTask.getCurrentVehicleCode(), vehicleTask.getTaskId(), "wcs.errorNotification.title.task.taskExecuteError", taskExecuteException.getOriginalMessage(), taskExecuteException.getArguments());
                }
                rmsLogService.error(siteId, "执行任务[{}]阶段,执行失败[{}]", taskId, rmsException.getMessage());
            } catch (Throwable e) {
                boolean error = null != vehicleTask && vehicleTask.getTriedTimes() != null && vehicleTask.getExecuteMaxTry() != null && vehicleTask.getTriedTimes() == vehicleTask.getExecuteMaxTry() - 1;
                if (error) {
                    //wcsLogService.vehicleErrorNotification(vehicleTask.getSiteId(), vehicleTask.getCurrentVehicleCode(), vehicleTask.getTaskId(), "wcs.errorNotification.title.task.taskExecuteError", "wcs.errorNotification.detail.task.exception", Util.getExceptionInfo(e));
                }
                rmsLogService.error(siteId, e, "执行任务[{}]阶段,发生错误[{}]", taskId, Util.getExceptionInfo(e));
            } finally {
                try {
                    boolean setTime = vehicleTask != null && hasTriedExecuted && vehicleTask.getDelayMS() != null && (vehicleTask.getIsExecuted() == null || !vehicleTask.getIsExecuted());
                    if (setTime) {
                        vehicleTask.setNextExecuteTimestamp(System.currentTimeMillis() + vehicleTask.getDelayMS());
                        commonSiteMemory.fastSaveTaskToExecute(vehicleTask);
                    }
                } catch (Exception e) {
                    rmsLogService.error(siteId, e, "Execute完成执行任务[{}],发生错误:", taskId, Util.getExceptionInfo(e));
                }
                ReentrantLockUtil.unLock(Constant.TASK_EXECUTE_POOL + taskId);
                long executeTime = System.currentTimeMillis() - timeCost;
                if(executeTime > 500){
                    rmsLogService.trace(siteId, "Execute完成执行任务[{}],花费时间[{}]ms", taskId, System.currentTimeMillis() - timeCost);
                }
            }
        }
    }

    public void doSending(Integer siteId, VehicleTask vehicleTask, PathActionTask pathActionTask,CommonSiteMemory commonSiteMemory) {
        if (siteId == null || pathActionTask == null || CollectionUtils.isEmpty(pathActionTask.getOrderNodes()) || !pathActionTask.isNeedSendLock()) {
            return;
        }

        boolean flag = false;
        if(pathActionTask.getOrderNodes().size() == 1){
            OrderNode orderNode = pathActionTask.getOrderNodes().get(0);
            List<VehicleAction> vehicleActions = orderNode.getActions();
            long time = System.currentTimeMillis();
            if(vehicleActions == null || vehicleActions.size() == 1){
                if(!org.apache.commons.collections.CollectionUtils.isEmpty(vehicleActions)){
                    for(VehicleAction vehicleAction : vehicleActions){
                        if(ActionType.Finish.toString().equals(vehicleAction.getActionType())){
                            vehicleAction.setStartTime(time);
                            vehicleAction.setFinishTime(time);
                            vehicleAction.setReleaseTime(time);
                            vehicleAction.setReleased(true);
                            vehicleAction.setActionState(ActionState.FINISHED);
                            flag = true;
                        }
                    }
                }
            }
            if(flag){
                orderNode.setReleased(true);
                orderNode.setReleaseTime(time);
                orderNode.setActionState(ActionState.FINISHED);
                pathActionTask.setTaskStatus(TaskStatus.Finished);
                pathActionTask.setUpdateTime(LocalDateTime.now());
                vehicleTask.setIsExecuted(true);
            }
        }
        boolean changePath = false;
        VehicleNoChangeDTO vehicleNoChangeDTO = commonSiteMemory.getFormVehicleNextCellNoChange(pathActionTask.getVehicleCode(),pathActionTask.getVehicleModel());
        if(vehicleNoChangeDTO != null && vehicleNoChangeDTO.getSpecifyRecalculationLocationId() != null && vehicleNoChangeDTO.getSpecifyRecalculationDirection() != null){
            changePath = true;
        }
        commonSiteMemory.removeFormVehicleNextCellNoChange(pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel());
        if(flag){
            commonSiteMemory.taskFinished(pathActionTask);
        }else{
            PathActionTask returnPathActionTask = null;
            if(changePath){
                commonSiteMemory.getPathActionTaskChangeMap().put(pathActionTask.getVehicleUniqueId(),pathActionTask);
                returnPathActionTask = pathActionTask;
            }else{
                returnPathActionTask = trafficService.saveTask(pathActionTask);
            }
            if (returnPathActionTask != null && returnPathActionTask.getTaskId() != null) {
                vehicleTask.setIsExecuted(true);
                vehicleTask.setUpdateTime(LocalDateTime.now());
                commonSiteMemory.fastSaveTaskToExecute(vehicleTask);
                List<Object> arguments = new ArrayList<>();
                arguments.add(vehicleTask.getCurrentStepId());
                arguments.add(vehicleTask.getCurrentActionCode());
                taskService.formatTaskLog(vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType(),vehicleTask.getVehicleModel(),vehicleTask.getSiteId(),TaskProcess.TRAFFIC.toString(),TaskProcess.TRAFFIC.getName(), TaskProcess.TRAFFIC.getDesc(),arguments);
            }
        }
    }

    public void writeLog(long time,Integer siteId,String message,Object... args){
        if(time >= 500){
            FormattingTuple ft = MessageFormatter.arrayFormat(message, args);
            rmsLogService.trace(siteId,ft.getMessage()+",花费时间["+time+"]");
        }
    }
}
