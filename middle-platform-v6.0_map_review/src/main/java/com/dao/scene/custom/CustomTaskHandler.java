package com.dao.scene.custom;

import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.mapc.AStarShortestPath;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.task.dto.PathTaskDTO;
import com.dao.util.ReentrantLockUtil;
import com.dao.util.ReplaceUtil;
import com.google.gson.reflect.TypeToken;
import com.dao.common.ChargerStatusEnum;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.lock.LockCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.GlobalMemory;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.entity.*;
import com.dao.task.AbstractTaskHandler;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.entity.*;
import com.dao.tasklog.*;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleStatusService;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

@Slf4j
@Component(Constant.VEHICLE_TASK + "CUSTOM")
public class CustomTaskHandler extends AbstractTaskHandler {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Override
    public VehicleTask submit(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {
        try {
            if (vehicleTask.getTaskId() == null) {
                vehicleTask.setTaskId(ObjectId.get().toString());
            }
            CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
            //有关于任务方面的需要限流的，需要做同步处理，并发会导致突破限流器

            if (!CollectionUtils.isEmpty(commonSiteMemory.getAllTaskLimit(TaskLimitTime.beforePrepare))) {
                rmsLogService.debug(commonSiteMemory.getSiteId(), "任务[{}]submit需要进入任务限流!", vehicleTask.getTaskId());
                synchronized ("submit") {
                    submitTask(vehicleTask, commonSiteMemory, customTask);
                }
            } else {
                submitTask(vehicleTask, commonSiteMemory, customTask);
            }
            return vehicleTask;
        } catch (Exception e) {
            rmsLogService.error(vehicleTask.getSiteId(), Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    private void submitTask(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, CustomTask customTask) {
        TaskLimiter taskLimiter = checkTaskLimit(vehicleTask, commonSiteMemory);
        if (taskLimiter != null) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_FAILED_TASKISLIMIT, vehicleTask.getCustomName(), Util.GSON.toJson(taskLimiter.getResourceCodes()), taskLimiter.getLimitType(), taskLimiter.getLimitNum());
        }
        preprocessTask(vehicleTask, commonSiteMemory);

        //任务需要立即执行
        if (vehicleTask.isImmediately()) {
            String vehicleUniqueId = vehicleTask.getAppointedVehicleUniqueId();
            if (vehicleUniqueId == null) {
                List<String> canUseVehicles = vehicleTask.getCanUseVehicles();
                //任务没有能够使用的小车
                if (CollectionUtils.isEmpty(canUseVehicles)) {
                    Map<String, VehicleScore> vehicleScoreMap = findCustomTaskCanUseVehicle(vehicleTask, customTask, commonSiteMemory);
                    if (CollectionUtils.isEmpty(vehicleScoreMap)) {
                        throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_FAILED_NOCANUSEVEHICLES, vehicleTask.getCustomName());
                    }
                    canUseVehicles = new ArrayList<>(vehicleScoreMap.keySet());
                }
                vehicleUniqueId = canUseVehicles.get(0);
            }
            //任务没有能够使用的小车
            if (StringUtils.isEmpty(vehicleUniqueId)) {
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_FAILED_NOCANUSEVEHICLES, vehicleTask.getCustomName());
            }
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
            Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
            //任务指定的小车不存在
            if (vehicleInfo == null || vehicle == null) {
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.platform_task_failed_vehicleNotFound, vehicleTask.getCustomName(), vehicleUniqueId);
            }
            vehicleTask.setCurrentVehicleCode(vehicleInfo.getVehicleCode());
            vehicleTask.setVehicleType(vehicleInfo.getVehicleType());
            vehicleTask.setVehicleModel(vehicle.getVehicleModel());
            vehicleTask.setAppointedVehicleUniqueId(vehicleInfo.getId());
            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
            //判断任务是否可以使用小车
            boolean workingVehicle = vehicleWorkStatusDTO != null && VehicleStatus.Working.equals(vehicleWorkStatusDTO.getVehicleStatus());
            ResultDTO resultDTO = checkCanUseVehicle(commonSiteMemory.getSiteId(), vehicleTask, vehicleUniqueId, vehicleUniqueId, commonSiteMemory, false, null, workingVehicle, vehicleWorkStatusDTO);
            if ("-1".equals(resultDTO.getCode())) {
                VehicleTaskPrepare vehicleTaskPrepare = (VehicleTaskPrepare) resultDTO.getData();
                if (vehicleTaskPrepare != null && !CollectionUtils.isEmpty(vehicleTaskPrepare.getFailedReasonKeys())) {
                    throw new RMSException(ResultCode.FAILED.getCode(), vehicleTaskPrepare);
                } else {
                    throw new RMSException(ResultCode.FAILED.getCode(), "无法使用小车");
                }
            } else {
                //判断任务是否能够获取到锁
                try {
                    ResultDTO<VehicleTaskPrepare> res = prepare(vehicleTask, commonSiteMemory, new MemoryNeedLockDTO());
                    rmsLogService.trace(vehicleTask.getSiteId(), "任务[{}]失败:{}", vehicleTask.getTaskId(), Util.GSON.toJson(res));
                    if (res == null || "-1".equals(res.getCode())) {
                        customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                        if (res != null && res.getData() != null && !CollectionUtils.isEmpty(res.getData().getFailedReasonKeys())) {
                            VehicleTaskPrepare vehicleTaskPrepare = res.getData();
                            throw new RMSException(ResultCode.FAILED.getCode(), vehicleTaskPrepare);
                        } else {
                            throw new RMSException(ResultCode.FAILED.getCode(), "创建任务失败");
                        }
                    }
                } catch (RMSException e) {
                    customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                    throw e;
                } catch (Exception e) {
                    customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                    //rmsLogService.error(vehicleTask.getSiteId(),"创建任务{}异常:{}!",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
                    throw new RMSException(ResultCode.FAILED.getCode(), "创建任务失败:{}!", Util.getExceptionInfo(e));
                } catch (Throwable e) {
                    customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                    //rmsLogService.error(vehicleTask.getSiteId(),"创建任务{}异常:{}!",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
                    throw new RMSException(ResultCode.FAILED.getCode(), "创建任务失败:{}!", Util.getExceptionInfo(e));
                }
            }
            vehicleTask.setCreateTime(LocalDateTime.now());
            vehicleTask.setCreateTimeMilliseconds(System.currentTimeMillis());
            taskService.saveTask(vehicleTask);
            VehicleTask result = taskService.getTaskById(vehicleTask.getTaskId());
            sendTaskStatusChange(result, TaskStatus.New);
            commonSiteMemory.fastSaveTaskToExecute(result);
            sendTaskStatusChange(vehicleTask, TaskStatus.Executing);
        } else {
            vehicleTask.setCreateTime(LocalDateTime.now());
            vehicleTask.setCreateTimeMilliseconds(System.currentTimeMillis());
            taskService.saveTask(vehicleTask);
            VehicleTask result = taskService.getTaskById(vehicleTask.getTaskId());
            sendTaskStatusChange(result, TaskStatus.New);
            commonSiteMemory.recordPipelineTaskParams(commonSiteMemory.recordTaskParamsCount(result, customTask, false), result.getTaskId());
            commonSiteMemory.fastSaveTaskToPipeline(result);
            taskService.formatTaskLog(vehicleTask.getTaskId(),null,null,null,vehicleTask.getSiteId(),TaskProcess.PREPARE.toString(),TaskProcess.PREPARE.getName(),TaskProcess.PREPARE.getDesc(),null);
            //通过webHook推送别人信息
            //webHookPushService.pushTaskStatusChange(result, TaskStatus.New);
        }
    }

    @Override
    public ResultDTO<VehicleTaskPrepare> prepare(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, MemoryNeedLockDTO memoryNeedLockDTO) {
        long time = System.currentTimeMillis();
        Integer siteId = vehicleTask.getSiteId();
        String taskId = vehicleTask.getTaskId();
        String vehicleModel = vehicleTask.getVehicleModel();
        String currentVehicleCode = vehicleTask.getCurrentVehicleCode();
        String vehicleUniqueId = Util.createId(siteId, vehicleModel, currentVehicleCode);
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);
        ResultDTO<VehicleTaskPrepare> resultDTO = new ResultDTO<>();
        VehicleTaskPrepare vehicleTaskPrepare = commonSiteMemory.getVehicleTaskPrepare(taskId, vehicleUniqueId, currentVehicleCode);
        resultDTO.setData(vehicleTaskPrepare);
        resultDTO.setCode("-1");
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(currentVehicleCode, vehicleModel);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(currentVehicleCode, vehicleModel);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(currentVehicleCode, vehicleModel);
        if (vehicleInfo == null || vehicleWorkStatusDTO == null) {
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleNotFound, MessageConstant.platform_task_failed_vehicleNotFound, vehicleTask.getCustomName(), currentVehicleCode);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, taskId, vehicleUniqueId, vehicleTaskPrepare);
            customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
            rmsLogService.trace(siteId, "任务[{}]获取资源失败cost:{}", taskId, System.currentTimeMillis() - time);
            return resultDTO;
        }
        vehicleTaskPrepare.setVehicleType(vehicleInfo.getVehicleType());
        vehicleTaskPrepare.setVehicleModel(vehicle.getVehicleModel());
        if (customTask == null) {
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_customTaskNotFound, MessageConstant.platform_task_failed_customTaskNotFound, vehicleTask.getCustomName());
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, taskId, vehicleUniqueId, vehicleTaskPrepare);
            rmsLogService.trace(siteId, "任务[{}]获取资源失败cost:{}", taskId, System.currentTimeMillis() - time);
            return resultDTO;
        }

        boolean lock = ReentrantLockUtil.tryLock(vehicleUniqueId);
        if(lock){
            try {

                Map<String, CustomAction> customActions = customTask.getCustomActions();

                Map<String, CustomWaitAction> customWaits = customTask.getCustomWaits();

                Map<String, CustomAction> customPreActions = customTask.getCustomPreActions();

                //目前已有资源
                Map<String, Object> customTarget = vehicleTask.getActualTarget();


                //执行动作actionCode,已排序后
                List<String> actionCodes = customTask.getCodes().stream().filter(actionCode -> customActions.containsKey(actionCode) || (customWaits != null && customWaits.containsKey(actionCode))).collect(Collectors.toList());
                Integer currentStep = vehicleTask.getCurrentStepId();
                if(currentStep == null){
                    currentStep = 0;
                }

                VehicleStatus vehicleStatus = vehicleWorkStatusDTO.getVehicleStatus();
                boolean canLock = false;
                String lockTask = commonSiteMemory.getVehicleCurrentTaskId(currentVehicleCode, vehicleModel);
                if (lockTask != null && lockTask.equals(taskId)) {
                    canLock = true;
                } else if (VehicleStatus.Charging.equals(vehicleStatus)) {
                    //充电状态处尝试打断
                    canLock = true;
                    memoryNeedLockDTO.setSwitchTaskId(lockTask);
                } else if (VehicleStatus.Idle.equals(vehicleStatus)) {
                    canLock = commonSiteMemory.canLockVehicle(vehicleTask.getCurrentVehicleCode(), vehicleModel, vehicleTask.getTaskId());
                    rmsLogService.trace(siteId, "加锁vehicle,vehicleCode:{},taskId:{},result:{}", vehicleTask.getCurrentVehicleCode(), taskId, canLock);
                } else if (VehicleStatus.StandBy.equals(vehicleStatus)) {
                    String switchTaskId = commonSiteMemory.getVehicleCurrentTaskId(currentVehicleCode, vehicleModel);
                    VehicleTask switchTask = commonSiteMemory.getTaskFromExecute(switchTaskId);
                    TaskStatus switchTaskStatus = null;
                    if (switchTask != null) {
                        switchTaskStatus = switchTask.getTaskStatus();
                    }
                    rmsLogService.trace(siteId, "任务[{}]使用等待中的小车[{}]，当前小车任务[{}]，任务状态[{}]!", taskId, currentVehicleCode, switchTaskId, switchTaskStatus);
                    memoryNeedLockDTO.setSwitchTaskId(switchTaskId);
                    canLock = true;
                } else if (VehicleStatus.Error.equals(vehicleStatus)) {
                    if (VehicleTaskType.CHARGE_RUN.toString().equals(customTask.getVehicleTaskType())
                            || VehicleTaskType.RUN_TO_SAFETY_AREA.toString().equals(customTask.getVehicleTaskType())) {
                        canLock = true;
                    }
                } else if (VehicleStatus.Working.equals(vehicleStatus)) {
                    TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
                    boolean useRestVehicle = taskHoursStrategy.getTaskBaseStrategyValue().isUseRestVehicle();
                    VehicleTask rest = commonSiteMemory.getTaskFromExecute(lockTask);
                    if (rest != null && taskService.checkVehicleCanInterrupter(useRestVehicle, vehicleInfo, commonSiteMemory)) {
                        memoryNeedLockDTO.setSwitchTaskId(lockTask);
                        canLock = true;
                    }
                }

                List<CustomLoadParam> vehicleContainers = new ArrayList<>();

                for (Container container : vehicleInfo.getContainers()) {
                    CustomLoadParam customLoadParam = new CustomLoadParam();
                    customLoadParam.setStorageId(String.valueOf(container.getIndex()));
                    customLoadParam.setLoadId(container.getLoadUniqueId());
                    customLoadParam.setLoadCode(container.getLoadCode());
                    customLoadParam.setAngle(container.getLoadAngle());
                    if (Util.checkLoadIsTrue(container.getLoadUniqueId())) {
                        Load load = commonSiteMemory.getLoadById(container.getLoadUniqueId());
                        if(load == null){
                            rmsLogService.debug(siteId, "任务[{}]无法使用小车[{}]，小车容器[{}]中载具[{}]不存在!", taskId, vehicleInfo.getId(), container.getIndex(), container.getLoadUniqueId());
                            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleLoadIsNotFound, MessageConstant.platform_task_failed_vehicleLoadIsNotFound, taskId, vehicleInfo.getId(), String.valueOf(container.getIndex()), container.getLoadUniqueId());
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, taskId, vehicleUniqueId, vehicleTaskPrepare);
                            customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                            rmsLogService.trace(siteId, "任务[{}]获取资源失败cost:{}", taskId, System.currentTimeMillis() - time);
                            return resultDTO;
                        }else{
                            if(!commonSiteMemory.canLockLoad(load.getId(), vehicleTask.getTaskId())){
                                String switchTask = memoryNeedLockDTO.getSwitchTaskId();
                                if(switchTask == null || !switchTask.equals(commonSiteMemory.getLoadLockMap().get(load.getId()))){
                                    rmsLogService.trace(siteId, "任务[{}]无法使用小车[{}]，小车容器[{}]中载具[{}]被任务[{}]锁定!", taskId, vehicleInfo.getId(), container.getIndex(), container.getLoadUniqueId(), commonSiteMemory.getLoadLockMap().get(load.getId()));
                                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotLockLoad, MessageConstant.platform_task_failed_canNotLockLoad, memoryNeedLockDTO.getTaskId(), load.getId(), commonSiteMemory.getLoadLockMap().get(load.getId()));
                                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, taskId, vehicleUniqueId, vehicleTaskPrepare);
                                    customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                                    rmsLogService.trace(siteId, "任务[{}]获取资源失败cost:{}", taskId, System.currentTimeMillis() - time);
                                    return resultDTO;
                                }
                            }
                        }
                        memoryNeedLockDTO.addLoads(load.getLoadCode());
                        memoryNeedLockDTO.setLoadType(load.getType());
                    }
                    vehicleContainers.add(customLoadParam);
                }

                //查看当前节点是否有取载具的动作
                VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
                if (!taskBuildService.checkAdapterIsExist(siteId, model.getAdapterType(vehicle))) {
                    rmsLogService.error(vehicleTask.getSiteId(), "适配器[{}]未注册!", model.getAdapterType(vehicle));
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_adapterIsNotRegister, MessageConstant.platform_task_failed_adapterIsNotRegister, model.getAdapterType(vehicle));
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, taskId, vehicleUniqueId, vehicleTaskPrepare);
                    rmsLogService.trace(siteId, "任务[{}]获取资源失败cost:{}", taskId, System.currentTimeMillis() - time);
                    return resultDTO;
                }

                if (!canLock) {
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_lockVehicleFailed, MessageConstant.platform_task_failed_lockVehicleFailed, vehicleTask.getCustomName(), currentVehicleCode, lockTask);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, taskId, vehicleUniqueId, vehicleTaskPrepare);
                    customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                    rmsLogService.trace(siteId, "任务[{}]获取资源失败cost:{}", taskId, System.currentTimeMillis() - time);
                    return resultDTO;
                }


                String currentLocationId = vehicleInfo.getCurrentLocationId();
                Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                Map<String, Object> actualTarget = new NullSafeConcurrentMap<>();
                actualTarget.put(Constant.vehicleContainers, vehicleContainers);
                actualTarget.put(Constant.vehicleLogic, vehicleInfo.getAreaCode());
                actualTarget.put(ParamType.TARGET + "-" + ParamType.CELL, currentLocationId);

                List<TaskLimiter> taskLimiters = null;
                if (vehicleTask.getCurrentStepId() == 0 || vehicleTask.getCurrentStepId() == null) {
                    //任务最开始的时候
                    taskLimiters = commonSiteMemory.getNotBeforePrepareTaskLimit();
                } else {
                    taskLimiters = commonSiteMemory.getAllTaskLimit(TaskLimitTime.taskAllTime,TaskLimitTime.stepTaskStart);
                }
                for (int i = 0; i < actionCodes.size(); i++) {
                    String actionCode = actionCodes.get(i);
                    if (currentStep == null || currentStep == 0) {

                    }
                    String nextActionCode = null;
                    if (i + 1 < actionCodes.size()) {
                        nextActionCode = actionCodes.get(i + 1);
                    }
                    CustomAction customAction = customActions.get(actionCode);
                    if (customAction == null) {
                        continue;
                    }
                    String paramKey = customAction.getStep();

                    //判断是否是执行到当前目标才需要锁资源


                    LockTime resourceTime = customAction.getResourceTime(customTask.getCustomExecuteSequenceMap());

                    if(LockTime.BeginStepTaskStart.equals(resourceTime) &&  i != currentStep){
                        //不是任务开始前，或当前节点的不去获取资源
                        boolean flag = true;
                        //任务节点需要顺序优化
                        if(customAction.getExecuteStep() != null && customAction.getExecuteStep().intValue() == i){
                            flag = false;
                        }
                        if(flag){
                            continue;
                        }
                    }

                    LockTime lockStoreTime = null;
                    LockTime lockTargetTime = null;
                    LockTime lockLoadTime = null;

                    Map<String, LockTime> lockTimes = customAction.getLockTimes();
                    if (lockTimes != null && lockTimes.get(Constant.STORE) != null) {
                        lockStoreTime = lockTimes.get(Constant.STORE);
                    }
                    if (lockTimes != null && lockTimes.get(Constant.TARGET) != null) {
                        lockTargetTime = lockTimes.get(Constant.TARGET);
                    }
                    if (lockTimes != null && lockTimes.get(ParamType.LOAD.toString()) != null) {
                        lockLoadTime = lockTimes.get(ParamType.LOAD.toString());
                    }

                    //可能会重复进入prepare
                    String stepResource = Constant.stepTargetResource + "-" + paramKey;
                    String stepResourceType = Constant.stepTargetResourceType + "-" + paramKey;
                    Object appointTarget = customTarget.get(stepResource);
                    Object resourceType = customTarget.get(stepResourceType);
                    if (appointTarget != null && resourceType != null) {
                        String stepTargetLocation = Constant.stepTargetLocation + "-" + paramKey;
                        String stepTargetLogic = Constant.stepTargetLogic + "-" + paramKey;
                        String stepLoad = Constant.stepLoad + "-" + paramKey;
                        String stepStorage = Constant.stepStorage + "-" + paramKey;
                        actualTarget.put(stepResource, appointTarget);
                        actualTarget.put(stepResourceType, resourceType);
                        actualTarget.put(stepTargetLocation, customTarget.get(stepTargetLocation));
                        actualTarget.put(stepTargetLogic, customTarget.get(stepTargetLogic));
                        actualTarget.put(stepLoad, customTarget.get(stepLoad));
                        actualTarget.put(stepStorage, customTarget.get(stepStorage));
                        if(i != currentStep){
                            continue;
                        }
                        //任务开始
                        if(LockTime.BeginTaskStart.equals(resourceTime)
                                && (LockTime.Lock.equals(lockTargetTime)
                                || LockTime.Lock.equals(lockStoreTime)
                                || LockTime.Lock.equals(lockLoadTime))){
                            //任务开始前确定资源了，但是要子任务的时候锁定
                        }else{
                            continue;
                        }
                    }

                    Map<String, AppointResource> appointResource = null;
                    if(customAction.getTargetAction() != null){
                        appointResource = customAction.getTargetAction().getTarget();
                    }



                    if (customAction.getParser() == null && (appointResource == null || appointResource.get(ParamType.TARGET.toString()) == null)) {
                        rmsLogService.error(siteId, "任务[{}]当前节点[{}]未指定资源!");
                        vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noTargetResource, MessageConstant.platform_task_failed_noTargetResource, vehicleTask.getCustomName(), actionCode);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, taskId, vehicleUniqueId, vehicleTaskPrepare);
                        customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                        rmsLogService.trace(siteId, "任务[{}]获取资源失败cost:{}", taskId, System.currentTimeMillis() - time);
                        return resultDTO;
                    }




                    String mapScopeCode = null;
                    if (customAction.getPathCode() != null) {
                        mapScopeCode = customAction.getPathCode().get(vehicleInfo.getCurrentMapId());
                    }
                    if (actualTarget.get(ParamType.TARGET + "-" + ParamType.CELL) != null) {
                        currentLocationId = String.valueOf(actualTarget.get(ParamType.TARGET + "-" + ParamType.CELL));
                    }
                    mapScopeCode = mapService.getScopeCode(vehicleTask.getSiteId(), mapScopeCode, vehicleInfo, vehicleInfo.getCurrentMapId());
                    SysCell currentCell = layout.getSysCellMap().get(currentLocationId);
                    boolean flag = stepTaskHandler(customAction.getItem()).prepare(vehicleTaskPrepare, vehicleTask, vehicleInfo, actualTarget, customAction, customPreActions, taskLimiters, commonSiteMemory, paramKey, actionCode, memoryNeedLockDTO, vehicleContainers, currentCell, mapScopeCode, nextActionCode, i);

                    if (!flag) {
                        rmsLogService.trace(siteId, "任务[{}]获取资源失败{}cost:{}", taskId, Util.GSON.toJson(vehicleTaskPrepare), System.currentTimeMillis() - time);
                        //解除前置任务资源
                        List<CustomCheckParam> preActions = customAction.getCheckParams();
                        if(preActions != null) {
                            List<String> targetLocations = new ArrayList<>();
                            List<String> storages = new ArrayList<>();
                            for(int j = i+1;j < actionCodes.size();j++){
                                String code = actionCodes.get(j);
                                if(vehicleTask.getTargetLocationIds().get(code) != null){
                                    targetLocations.addAll(vehicleTask.getTargetLocationIds().get(actionCode));
                                }
                                if(vehicleTask.getStoreCellIds().get(code) != null){
                                    storages.addAll(vehicleTask.getStoreCellIds().get(actionCode));
                                }
                                if(vehicleTask.getRelyStorages().get(code) != null){
                                    storages.addAll(vehicleTask.getRelyStorages().get(actionCode));
                                }
                            }
                            for (CustomCheckParam customCheckParam : preActions) {
                                if (customCheckParam.getActionCode() != null
                                        && customPreActions != null
                                        && customPreActions.containsKey(customCheckParam.getActionCode())) {
                                    String code = customCheckParam.getActionCode();
                                    String stepTargetLocation = code+"-"+i+"_location";
                                    stepResource = code+"-"+i+"_id";
                                    stepResourceType = code+"-"+i+"_type";
                                    if(actualTarget.get(stepTargetLocation) != null){
                                        String locationId = String.valueOf(actualTarget.get(stepTargetLocation));
                                        if(!targetLocations.contains(locationId)){
                                            targetLocationLockService.unlockTargetLocationLockedByTask(siteId,vehicleTask.getTaskId(),locationId);
                                        }
                                    }
                                    if(actualTarget.get(stepResource) != null && actualTarget.get(stepResourceType) != null && ParamType.STORE.toString().equals(String.valueOf(actualTarget.get(stepResourceType)))){
                                        String storageId = String.valueOf(actualTarget.get(stepResource));
                                        if(!storages.contains(storageId)){
                                            storageLockService.unlockStoreCellsByTaskId(siteId,vehicleTask.getTaskId(),storageId);
                                        }
                                    }
                                }
                            }
                        }
                        customTaskService.unLockCustomResource(vehicleTask,commonSiteMemory);
                        return resultDTO;
                    }
                }

                rmsLogService.trace(siteId, "任务[{}]获取资源cost:{}", taskId, System.currentTimeMillis() - time);
                memoryNeedLockDTO.setVehicleCode(vehicleTask.getCurrentVehicleCode());
                memoryNeedLockDTO.setTaskId(taskId);
                boolean canSwitch = true;
                try {
                    canSwitch = switchCustomResource(vehicleInfo, vehicleTask, memoryNeedLockDTO, commonSiteMemory, vehicleTaskPrepare);
                }catch (Exception e){
                    rmsLogService.error(siteId,"任务[{}]切换小车[{}]资源出现异常:{}",taskId,vehicleInfo.getVehicleCode(),Util.getExceptionInfo(e));
                    canSwitch = false;
                }
                if (!canSwitch) {
                    customTaskService.unLockCustomResource(vehicleTask, commonSiteMemory);
                    return resultDTO;
                }
                actualTarget.putAll(customTarget);
                vehicleTask.setVehicleType(vehicleInfo.getVehicleType());
                vehicleTask.setVehicleModel(vehicle.getVehicleModel());
                vehicleTask.setActualTarget(actualTarget);
                commonSiteMemory.recordExecuteTaskParams(commonSiteMemory.recordTaskParamsCount(vehicleTask, customTask, true), vehicleTask.getTaskId());
                commonSiteMemory.removePipelineTaskParams(taskId);
                lockCustomResource(vehicleTask, memoryNeedLockDTO, commonSiteMemory, vehicleInfo);
                //sendTaskStatusChange(vehicleTask, TaskStatus.Prepare);
                //通过webHook推送别人信息
                //webHookPushService.pushTaskStatusChange(vehicleTask, TaskStatus.Prepare);
                resultDTO.setCode("0");
                return resultDTO;
            }catch (Exception e){
                rmsLogService.error(siteId,"任务[{}]使用小车[{}]获取资源异常:{}",taskId,vehicleUniqueId,Util.getExceptionInfo(e));
            }finally {
                ReentrantLockUtil.unLock(vehicleUniqueId);
            }
        }else{
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_otherTaskUseVehicle,MessageConstant.platform_task_failed_otherTaskUseVehicle,vehicleUniqueId);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,taskId,vehicleUniqueId,vehicleTaskPrepare);
        }
        return resultDTO;
    }

    @Override
    public PathActionTask execute(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {
        vehicleTask.setTaskStatus(TaskStatus.Executing);
        rmsLogService.debug(vehicleTask.getSiteId(), "任务[{}][{}]计算路径!", vehicleTask.getTaskId(), vehicleTask.getCurrentStepId());
        Integer siteId = vehicleTask.getSiteId();
        String taskId = vehicleTask.getTaskId();
        String vehicleCode = vehicleTask.getCurrentVehicleCode();
        String vehicleModel = vehicleTask.getVehicleModel();
        if (vehicleCode == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "当前自定义任务[{}]计算路径失败,未分配小车!", taskId);
        }
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicle.getVehicleType());
        if (vehicleWorkStatusDTO == null || (!vehicleWorkStatusDTO.getVehicleStatus().equals(VehicleStatus.Working) && !vehicleWorkStatusDTO.getVehicleStatus().equals(VehicleStatus.Charging))) {
            VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(model.getAdapterType(vehicle));
            if (VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())) {
                vehicleStatusService.goIntoVehicleStatusCharging(siteId, vehicleCode, vehicleModel);
            } else if (VehicleTaskType.RUN_TO_SAFETY_AREA.toString().equals(vehicleTask.getVehicleTaskType())) {
                vehicleStatusService.goIntoVehicleStatusWorking(siteId, vehicleCode, vehicleModel);
            } else {
                vehicleStatusService.goIntoVehicleStatusWorking(siteId, vehicleCode, vehicleModel);
            }
        }
        if (!taskBuildService.checkAdapterIsExist(siteId, model.getAdapterType(vehicle))) {
            throw new RMSException(ResultCode.FAILED.getCode(), "执行任务[{}][{}]未找到适配器[{}]!", taskId, vehicleTask.getCurrentStepId(), model.getAdapterType(vehicle));
        }

        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);
        //List<String> codes = customTask.getCodes();
        List<String> actionCodes = customTask.getActionCodes();
        Map<String, CustomAction> customActions = customTask.getCustomActions();
        Map<String, CustomWaitAction> customWaits = customTask.getCustomWaits();


        Map<String, Object> appointTargetMap = vehicleTask.getActualTarget();
        Map<Integer, Map<String, PathTaskDTO>> pathActionTasks = vehicleTask.getVehicleStepTasks();
        if (pathActionTasks == null) {
            pathActionTasks = new HashMap<>();
        }
        String currentLocationId = vehicleInfo.getCurrentLocationId();
        Integer currentAngle = vehicleInfo.getDirection();
        Integer currentNAngle = vehicleInfo.getNaviDirection();

        Integer currentTaskStep = vehicleTask.getCurrentStepId();

        if (currentTaskStep == null) {
            currentTaskStep = 0;
            vehicleTask.setCurrentActionCode(customTask.getActionCodes().get(0));
        }

        VehicleNoChangeDTO vehicleNoChangeDTO = commonSiteMemory.getFormVehicleNextCellNoChange(vehicleCode,vehicleModel);
        if(vehicleNoChangeDTO != null && vehicleNoChangeDTO.getSpecifyRecalculationLocationId() != null && vehicleNoChangeDTO.getSpecifyRecalculationDirection() != null){
            currentLocationId = vehicleNoChangeDTO.getSpecifyRecalculationLocationId();
            currentAngle = vehicleNoChangeDTO.getSpecifyRecalculationDirection();
        }

        //顺序优化
        sortActionExecuteSequence(customTask,vehicleTask,layout,vehicleInfo,commonSiteMemory);

//        if(currentCellId == null || currentCellId == -1){
//            buildPathFailed(actionCodes.get(currentTaskStep),vehicleTask,vehicleInfo,"vehicleNoLocation","wcs.taskException.task.vehicleNoLocation",taskId,String.valueOf(vehicleTask.getCurrentStepId()),vehicleInfo.getVehicleCode());
//            throw new RMSException(ResultCode.FAILED.getCode(), "执行任务[{}][{}]小车[{}]当前不在点位上!",taskId,vehicleTask.getCurrentStepId(),vehicleInfo.getVehicleCode());
//        }
        //处理第一步和第二步动作
        Map<Integer, Map<String, PathTaskDTO>> pathActionTaskMap = vehicleTask.getVehicleStepTasks();
        if (!CollectionUtils.isEmpty(pathActionTaskMap)) {
            Map<String, PathTaskDTO> taskMap = pathActionTaskMap.get(currentTaskStep);
            if (!CollectionUtils.isEmpty(taskMap) && vehicleTask.getCurrentActionCode() != null) {
                Map<Integer, Map<String, Boolean>> firstActionFinish = vehicleTask.getFirstActionFinish();
                Map<Integer, Map<String, Boolean>> secondActionFinish = vehicleTask.getSecondActionFinish();
                PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleCode,vehicleModel);
                if (pathActionTask != null && !CollectionUtils.isEmpty(pathActionTask.getOrderNodes())) {
                    List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                    OrderNode firstNode = orderNodes.get(0);
                    List<VehicleAction> vehicleActions = firstNode.getActions();
                    if (!CollectionUtils.isEmpty(vehicleActions)) {
                        for (VehicleAction vehicleAction : vehicleActions) {
                            if (ActionState.FINISHED.equals(vehicleAction.getActionState()) && !CollectionUtils.isEmpty(vehicleAction.getOtherInfo()) && vehicleAction.getOtherInfo().get("first") != null) {
                                String actionCode = vehicleAction.getOtherInfo().get("actionCode");
                                if (actionCode != null) {
                                    if (firstActionFinish == null) {
                                        firstActionFinish = new HashMap<>();
                                    }
                                    Map<String, Boolean> booleanMap = firstActionFinish.get(currentTaskStep);
                                    if (booleanMap == null) {
                                        booleanMap = new HashMap<>();
                                    }
                                    booleanMap.put(actionCode, true);
                                    firstActionFinish.put(currentTaskStep, booleanMap);
                                }
                            }
                        }
                        vehicleTask.setFirstActionFinish(firstActionFinish);
                    }
                    if (orderNodes.size() > 1) {
                        OrderNode secondNode = orderNodes.get(1);
                        List<VehicleAction> secondNodeActions = secondNode.getActions();
                        if (!CollectionUtils.isEmpty(secondNodeActions)) {
                            for (VehicleAction vehicleAction : secondNodeActions) {
                                if (ActionState.FINISHED.equals(vehicleAction.getActionState()) && !CollectionUtils.isEmpty(vehicleAction.getOtherInfo()) && vehicleAction.getOtherInfo().get("second") != null) {
                                    String actionCode = vehicleAction.getOtherInfo().get("actionCode");
                                    if (actionCode != null) {
                                        if (secondActionFinish == null) {
                                            secondActionFinish = new HashMap<>();
                                        }
                                        Map<String, Boolean> booleanMap = secondActionFinish.get(currentTaskStep);
                                        if (booleanMap == null) {
                                            booleanMap = new HashMap<>();
                                        }
                                        booleanMap.put(actionCode, true);
                                        secondActionFinish.put(currentTaskStep, booleanMap);
                                    }
                                }
                            }
                            vehicleTask.setSecondActionFinish(secondActionFinish);
                        }
                    }
                }
            }
        }

        rmsLogService.debug(siteId, "任务[{}]开始计算路径,当前小车信息[{}]", taskId, Util.GSON.toJson(vehicleInfo));

        List<CustomLoadParam> vehicleContainers = new ArrayList<>();

        for (Container container : vehicleInfo.getContainers()) {
            CustomLoadParam customLoadParam = new CustomLoadParam();
            customLoadParam.setStorageId(String.valueOf(container.getIndex()));
            customLoadParam.setLoadId(container.getLoadUniqueId());
            customLoadParam.setLoadCode(container.getLoadCode());
            customLoadParam.setAngle(container.getLoadAngle());
            if (container.getLoadCode() != null && !"0".equals(container.getLoadCode()) && container.getLoadUniqueId() == null) {
                buildPathFailed(actionCodes.get(currentTaskStep), vehicleTask, vehicleInfo, "vehicleLoadIsNotExist", "wcs.taskException.task.vehicleLoadIsNotExist", vehicleInfo.getVehicleCode(), String.valueOf(container.getIndex()), container.getLoadCode());
                throw new RMSException(ResultCode.FAILED.getCode(), "任务[{}]无法使用小车[{}]，小车容器[{}]中载具[{}]不存在!", taskId, vehicleInfo.getId(), container.getIndex(), container.getLoadCode());
            }
            if (Util.checkLoadIsTrue(container.getLoadUniqueId())) {
                Load load = commonSiteMemory.getLoadById(container.getLoadUniqueId());
                if (load == null) {
                    buildPathFailed(actionCodes.get(currentTaskStep), vehicleTask, vehicleInfo, "vehicleLoadIsNotExist", "wcs.taskException.task.vehicleLoadIsNotExist", vehicleInfo.getVehicleCode(), String.valueOf(container.getIndex()), container.getLoadCode());
                    throw new RMSException(ResultCode.FAILED.getCode(), "任务[{}]无法使用小车[{}]，小车容器[{}]中载具[{}]不存在!", taskId, vehicleInfo.getId(), container.getIndex(), container.getLoadCode());
                }
            }
            vehicleContainers.add(customLoadParam);
        }
        appointTargetMap.put(ParamType.VEHICLE.toString(), vehicleCode);
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.TYPE, vehicleInfo.getVehicleType());
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.CELL, currentLocationId);
        appointTargetMap.put(ParamType.TARGET + Constant.HYPHEN + ParamType.CELL, currentLocationId);
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.ANGLE, String.valueOf(currentAngle));
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.NAVI + Constant.HYPHEN + ParamType.ANGLE, String.valueOf(currentNAngle));
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.STORE, vehicleContainers);
        appointTargetMap.put(Constant.vehicleLogic, vehicleInfo.getAreaCode());
        if (!CollectionUtils.isEmpty(vehicleContainers)) {
            String clone = Util.GSON.toJson(vehicleContainers);
            Type type = new TypeToken<List<CustomLoadParam>>() {
            }.getType();
            appointTargetMap.put(Constant.vehicleContainers, Util.GSON.fromJson(clone, type));
        }

        String actionCode = actionCodes.get(currentTaskStep);
        String actionItem = null;
        String paramKey = null;
        if (customActions != null && customActions.containsKey(actionCode)) {
            CustomAction customAction = customActions.get(actionCode);
            actionItem = customAction.getItem();
            paramKey = customAction.getStep();
        } else if (customWaits != null && customWaits.containsKey(actionCode)) {
            CustomWaitAction customWaitAction = customWaits.get(actionCode);
            actionItem = customWaitAction.getItem();
            paramKey = customWaitAction.getStep();
            VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(model.getAdapterType(vehicle));
            vehicleStatusService.goIntoVehicleStatusStandBy(siteId,vehicleCode,vehicleModel,customWaitAction.getVehicleWaitTask());
        }

        String stepLoad = Constant.stepLoad+"-"+paramKey;
        List<CustomLoadParam> stepLoads = ReplaceUtil.getListValue(appointTargetMap.get(stepLoad));
        if(!CollectionUtils.isEmpty(stepLoads)){
            for(CustomLoadParam customLoadParam : stepLoads){
                if(customLoadParam.getLoadId() != null && customLoadParam.getLoadId().startsWith("@")){
                    List<String> results = ReplaceUtil.getActionCodes(null,vehicleTask.getRequestParams(),appointTargetMap,customLoadParam.getLoadId());
                    if(!CollectionUtils.isEmpty(results)){
                        customLoadParam.setLoadId(results.get(0));
                    }
                }
                if(customLoadParam.getLoadCode() != null && customLoadParam.getLoadCode().startsWith("@")){
                    List<String> results = ReplaceUtil.getActionCodes(null,vehicleTask.getRequestParams(),appointTargetMap,customLoadParam.getLoadCode());
                    if(!CollectionUtils.isEmpty(results)){
                        customLoadParam.setLoadCode(results.get(0));
                    }
                }
            }
        }

        List<Object> arguments = new ArrayList<>();
        arguments.add(currentTaskStep);
        arguments.add(actionCode);
        taskService.formatTaskLog(vehicleTask.getTaskId(),vehicleCode,vehicleType.getCode(),vehicleModel,siteId,TaskProcess.EXECUTE.toString(),TaskProcess.EXECUTE.getName(), TaskProcess.EXECUTE.getDesc(), arguments);
        PathActionTask currentTask = stepTaskHandler(actionItem).execute(vehicleInfo, vehicleType, currentTaskStep, paramKey, actionCodes.get(currentTaskStep), customActions, customWaits, appointTargetMap, commonSiteMemory, vehicleTask, customTask);

        if (currentTask != null && currentTask.getCustomCode() != null) {
            vehicleTask.setCurrentActionCode(currentTask.getCustomCode());
            Map<String, PathTaskDTO> currentTaskLists = pathActionTasks.get(currentTaskStep);
            if (currentTaskLists == null) {
                currentTaskLists = new HashMap<>();
            }
            if(currentTaskLists.get(currentTask.getCustomCode()) == null){
                currentTaskLists.put(currentTask.getCustomCode(), new PathTaskDTO(currentTask));
            }
            pathActionTasks.put(currentTaskStep, currentTaskLists);
            currentTask.setId(ObjectId.get().toString());
        }
        if (currentTask == null || CollectionUtils.isEmpty(currentTask.getOrderNodes())) {
            //任务路径没算的出来
            //记录tasklog
            buildPathFailed(actionCodes.get(currentTaskStep), vehicleTask, vehicleInfo, "buildTaskFailed", "wcs.taskException.task.buildTaskFailed");
        }else{
            //检测有没有需要拼接下一个wait节点的动作
            OrderNode lastNode = currentTask.getOrderNodes().get(currentTask.getOrderNodes().size()-1);
            boolean flag = false;
            if(!CollectionUtils.isEmpty(lastNode.getActions())){
                for(VehicleAction vehicleAction : lastNode.getActions()){
                    if(vehicleAction.getActionType().contains("ExecuteWaitAction")){
                        flag = true;
                        break;
                    }
                }
            }
            if(flag){
                Integer nextStep = currentTaskStep+1;
                if(nextStep < actionCodes.size()){
                    String nextActionCode = actionCodes.get(nextStep);
                    if(customWaits != null && customWaits.get(nextActionCode) != null){
                        //开始拼接
                        CustomWaitAction waitAction = customWaits.get(nextActionCode);
                        String item = waitAction.getItem();
                        String step = waitAction.getStep();
                        String locationId = lastNode.getNodePosition().getLocationId();
                        Integer angle = lastNode.getTargetAngle();
                        if(angle == null){
                            angle = lastNode.getAngle();
                        }
                        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.CELL, locationId);
                        appointTargetMap.put(ParamType.TARGET + Constant.HYPHEN + ParamType.CELL, locationId);
                        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.ANGLE, String.valueOf(angle));
                        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.NAVI + Constant.HYPHEN + ParamType.ANGLE, String.valueOf(angle));
                        appointTargetMap.put(Constant.vehicleLogic, lastNode.getAreaCode());
                        PathActionTask waitPath = stepTaskHandler(item).execute(vehicleInfo, vehicleType, nextStep, step, nextActionCode, customActions, customWaits, appointTargetMap, commonSiteMemory, vehicleTask, customTask);
                        if (waitPath != null && waitPath.getOrderNodes() != null && waitPath.getCustomCode() != null) {
                            Map<String, PathTaskDTO> currentTaskLists = pathActionTasks.get(nextStep);
                            if (currentTaskLists == null) {
                                currentTaskLists = new HashMap<>();
                            }
                            if(currentTaskLists.get(waitPath.getCustomCode()) == null){
                                currentTaskLists.put(waitPath.getCustomCode(), new PathTaskDTO(waitPath));
                            }
                            pathActionTasks.put(nextStep, currentTaskLists);
                            waitAction.setId(ObjectId.get().toString());
                            currentTask = taskBuildService.buildPathJoint(currentTask,waitPath);
                        }
                    }
                }
            }
        }

        vehicleTask.setVehicleStepTasks(pathActionTasks);
        vehicleTask.setCurrentStepId(currentTaskStep);
        vehicleTask.setTaskStatus(TaskStatus.Executing);
        vehicleTask.setUpdatedByUser(UserThreadLocalManager.getUserName());
        vehicleTask.setUpdateTime(LocalDateTime.now());
        commonSiteMemory.fastSaveTaskToExecute(vehicleTask);
        taskService.saveTask(vehicleTask);
        boolean recoverTaskFailedLog = formTemplateService.getParamValue(vehicleTask.getSiteId(), "All", "recoverTaskFailedLog", false);
        if (recoverTaskFailedLog && currentTask != null && !CollectionUtils.isEmpty(currentTask.getOrderNodes()) && !CollectionUtils.isEmpty(currentTask.getTaskBuildParams())) {
            //当前是新增
            List<String> path = new ArrayList<>();
            for (TaskBuildParam taskBuildParam : currentTask.getTaskBuildParams()) {
                try {
                    String id = taskBuildParam.getStartLocation() + "-" + taskBuildParam.getTargetLocation();
                    if (path.contains(id)) {
                        continue;
                    }
                    TaskLog taskLog = new TaskLog();
                    taskLog.setSiteId(siteId);
                    taskLog.setTaskId(taskId);
                    taskLog.setVehicleCode(vehicleCode);
                    taskLog.setVehicleType(vehicleInfo.getVehicleType());
                    taskLog.setVehicleModel(vehicle.getVehicleModel());
                    taskLog.setLocationId(currentLocationId);
                    taskLog.setLogType(LogType.SYSTEM);
                    taskLog.setLogLevel(LogLevel.INFO);
                    taskLog.setLogId(vehicleInfo.getId());
                    taskLog.setLogName("taskBuildParam");
                    List<AdditionalInfo> additionalInfos = new ArrayList<>();
                    AdditionalInfo additionalInfo = new AdditionalInfo();
                    additionalInfo.setKey("step");
                    additionalInfo.setValue(String.valueOf(vehicleTask.getCurrentStepId()));
                    additionalInfos.add(additionalInfo);
                    AdditionalInfo count = new AdditionalInfo();
                    count.setKey("count");
                    additionalInfos.add(count);
                    AdditionalInfo action = new AdditionalInfo();
                    action.setKey("actionCode");
                    action.setValue(actionCode);
                    additionalInfos.add(action);
                    taskLog.setDetail(additionalInfos);
                    taskLog.setDescription("wcs.buildParam.task.pathParam");
                    taskLog.setOperator("system");
                    taskLog.setArguments(Arrays.asList(vehicleCode, taskId, taskBuildParam.getStartLocation(), taskBuildParam.getTargetLocation(), taskBuildParam.getBlockLocations(), taskBuildParam.getVehiclesStopCellCosts(), taskBuildParam.getBlockRelations()).toArray());
                    taskLog.setUpdateTime(LocalDateTime.now());
                    taskLogRepository.save(taskLog);
                    path.add(id);
                } catch (Exception e) {
                    rmsLogService.error(siteId, "记录任务[{}]buildparam日志异常:{}", vehicleTask.getTaskId(), Util.getExceptionInfo(e));
                }
            }
        }
        if(currentTask != null){
            currentTask.setTaskBuildParams(null);
        }
        return currentTask;
    }

    @Override
    public PathActionTask getStepTaskTargetLocation(String vehicleId,String currentLocationId,Integer currentAngle,CommonSiteMemory commonSiteMemory) {
        PathActionTask lockTask = commonSiteMemory.getPathActionTaskMap().get(vehicleId);
        if(lockTask == null){
            //当前不存在锁格任务，不需要动态切换路径
            return null;
        }
        VehicleTask vehicleTask = commonSiteMemory.getExecuteTaskMap().get(lockTask.getTaskId());
        if(vehicleTask == null){
            return null;
        }
        rmsLogService.debug(vehicleTask.getSiteId(), "任务[{}][{}]尝试跟换路径!", vehicleTask.getTaskId(), vehicleTask.getCurrentStepId());
        Integer siteId = vehicleTask.getSiteId();
        String taskId = vehicleTask.getTaskId();
        String vehicleCode = vehicleTask.getCurrentVehicleCode();
        String vehicleModel = vehicleTask.getVehicleModel();
        if (vehicleCode == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "当前自定义任务[{}]计算路径失败,未分配小车!", taskId);
        }
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId, vehicleModel, vehicleCode));
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicle.getVehicleType());

        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);
        //List<String> codes = customTask.getCodes();
        List<String> actionCodes = customTask.getActionCodes();
        Map<String, CustomAction> customActions = customTask.getCustomActions();
        Map<String, CustomWaitAction> customWaits = customTask.getCustomWaits();

        Map<String, Object> appointTargetMap = vehicleTask.getActualTarget();

        Integer currentNAngle = vehicleInfo.getNaviDirection();

        Integer currentTaskStep = vehicleTask.getCurrentStepId();

        if (currentTaskStep == null) {
            currentTaskStep = 0;
            vehicleTask.setCurrentActionCode(customTask.getActionCodes().get(0));
        }

        VehicleNoChangeDTO vehicleNoChangeDTO = commonSiteMemory.getFormVehicleNextCellNoChange(vehicleCode,vehicleModel);
        if(vehicleNoChangeDTO != null && vehicleNoChangeDTO.getSpecifyRecalculationLocationId() != null && vehicleNoChangeDTO.getSpecifyRecalculationDirection() != null){
            currentLocationId = vehicleNoChangeDTO.getSpecifyRecalculationLocationId();
            currentAngle = vehicleNoChangeDTO.getSpecifyRecalculationDirection();
        }

        //顺序优化
        sortActionExecuteSequence(customTask,vehicleTask,layout,vehicleInfo,commonSiteMemory);


        List<CustomLoadParam> vehicleContainers = new ArrayList<>();

        for (Container container : vehicleInfo.getContainers()) {
            CustomLoadParam customLoadParam = new CustomLoadParam();
            customLoadParam.setStorageId(String.valueOf(container.getIndex()));
            customLoadParam.setLoadId(container.getLoadUniqueId());
            customLoadParam.setLoadCode(container.getLoadCode());
            customLoadParam.setAngle(container.getLoadAngle());
            if (container.getLoadCode() != null && !"0".equals(container.getLoadCode()) && container.getLoadUniqueId() == null) {
                buildPathFailed(actionCodes.get(currentTaskStep), vehicleTask, vehicleInfo, "vehicleLoadIsNotExist", "wcs.taskException.task.vehicleLoadIsNotExist", vehicleInfo.getVehicleCode(), String.valueOf(container.getIndex()), container.getLoadCode());
                throw new RMSException(ResultCode.FAILED.getCode(), "任务[{}]无法使用小车[{}]，小车容器[{}]中载具[{}]不存在!", taskId, vehicleInfo.getId(), container.getIndex(), container.getLoadCode());
            }
            if (Util.checkLoadIsTrue(container.getLoadUniqueId())) {
                Load load = commonSiteMemory.getLoadById(container.getLoadUniqueId());
                if (load == null) {
                    buildPathFailed(actionCodes.get(currentTaskStep), vehicleTask, vehicleInfo, "vehicleLoadIsNotExist", "wcs.taskException.task.vehicleLoadIsNotExist", vehicleInfo.getVehicleCode(), String.valueOf(container.getIndex()), container.getLoadCode());
                    throw new RMSException(ResultCode.FAILED.getCode(), "任务[{}]无法使用小车[{}]，小车容器[{}]中载具[{}]不存在!", taskId, vehicleInfo.getId(), container.getIndex(), container.getLoadCode());
                }
            }
            vehicleContainers.add(customLoadParam);
        }
        appointTargetMap.put(ParamType.VEHICLE.toString(), vehicleCode);
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.TYPE, vehicleInfo.getVehicleType());
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.CELL, currentLocationId);
        appointTargetMap.put(ParamType.TARGET + Constant.HYPHEN + ParamType.CELL, currentLocationId);
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.ANGLE, String.valueOf(currentAngle));
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.NAVI + Constant.HYPHEN + ParamType.ANGLE, String.valueOf(currentNAngle));
        appointTargetMap.put(ParamType.VEHICLE + Constant.HYPHEN + ParamType.STORE, vehicleContainers);
        appointTargetMap.put(Constant.vehicleLogic, vehicleInfo.getAreaCode());
        if (!CollectionUtils.isEmpty(vehicleContainers)) {
            String clone = Util.GSON.toJson(vehicleContainers);
            Type type = new TypeToken<List<CustomLoadParam>>() {
            }.getType();
            appointTargetMap.put(Constant.vehicleContainers, Util.GSON.fromJson(clone, type));
        }

        String actionCode = actionCodes.get(currentTaskStep);
        String actionItem = null;
        String paramKey = null;
        if (customActions != null && customActions.containsKey(actionCode)) {
            CustomAction customAction = customActions.get(actionCode);
            actionItem = customAction.getItem();
            paramKey = customAction.getStep();
        } else if (customWaits != null && customWaits.containsKey(actionCode)) {
            CustomWaitAction customWaitAction = customWaits.get(actionCode);
            actionItem = customWaitAction.getItem();
            paramKey = customWaitAction.getStep();
        }

        String stepLoad = Constant.stepLoad+"-"+paramKey;
        List<CustomLoadParam> stepLoads = ReplaceUtil.getListValue(appointTargetMap.get(stepLoad));
        if(!CollectionUtils.isEmpty(stepLoads)){
            for(CustomLoadParam customLoadParam : stepLoads){
                if(customLoadParam.getLoadId() != null && customLoadParam.getLoadId().startsWith("@")){
                    List<String> results = ReplaceUtil.getActionCodes(null,vehicleTask.getRequestParams(),appointTargetMap,customLoadParam.getLoadId());
                    if(!CollectionUtils.isEmpty(results)){
                        customLoadParam.setLoadId(results.get(0));
                    }
                }
                if(customLoadParam.getLoadCode() != null && customLoadParam.getLoadCode().startsWith("@")){
                    List<String> results = ReplaceUtil.getActionCodes(null,vehicleTask.getRequestParams(),appointTargetMap,customLoadParam.getLoadCode());
                    if(!CollectionUtils.isEmpty(results)){
                        customLoadParam.setLoadCode(results.get(0));
                    }
                }
            }
        }

        List<Object> arguments = new ArrayList<>();
        arguments.add(currentTaskStep);
        arguments.add(actionCode);
        taskService.formatTaskLog(vehicleTask.getTaskId(),vehicleCode,vehicleType.getCode(),vehicleModel,siteId,TaskProcess.EXECUTE.toString(),TaskProcess.EXECUTE.getName(), TaskProcess.EXECUTE.getDesc(), arguments);
        return stepTaskHandler(actionItem).getStepTaskTargetLocation(vehicleInfo, vehicleType, currentTaskStep, paramKey, actionCodes.get(currentTaskStep), customActions, customWaits, appointTargetMap, commonSiteMemory, vehicleTask, customTask);
    }

    @Override
    public void buildStepTaskPath(PathActionTask pathActionTask, AStarPathDTO aStarPathDTO, String vehicleId, CommonSiteMemory commonSiteMemory) {
        PathActionTask lockTask = commonSiteMemory.getPathActionTaskMap().get(vehicleId);
        if(lockTask == null || pathActionTask == null || !pathActionTask.getTaskId().equals(lockTask.getTaskId())){
            //当前不存在锁格任务，不需要动态切换路径
            return;
        }
        VehicleTask vehicleTask = commonSiteMemory.getExecuteTaskMap().get(lockTask.getTaskId());
        if(vehicleTask == null){
            return;
        }

        rmsLogService.debug(vehicleTask.getSiteId(), "任务[{}][{}]build动态路径!", vehicleTask.getTaskId(), vehicleTask.getCurrentStepId());

        String taskId = vehicleTask.getTaskId();

        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);

        Map<String, CustomAction> customActions = customTask.getCustomActions();
        Map<String, CustomWaitAction> customWaits = customTask.getCustomWaits();
        Map<String, CustomAction> customPreActions = customTask.getCustomPreActions();
        String actionItem = null;
        String actionCode = pathActionTask.getCustomCode();

        if (customActions != null && customActions.containsKey(actionCode)) {
            CustomAction customAction = customActions.get(actionCode);
            actionItem = customAction.getItem();
        } else if (customWaits != null && customWaits.containsKey(actionCode)) {
            CustomWaitAction customWaitAction = customWaits.get(actionCode);
            actionItem = customWaitAction.getItem();
        } else if (customPreActions != null && customPreActions.containsKey(actionCode)){
            CustomAction customAction = customPreActions.get(actionCode);
            actionItem = customAction.getItem();
        }
        pathActionTask = stepTaskHandler(actionItem).buildStepTaskPath(pathActionTask,aStarPathDTO,vehicleId,commonSiteMemory);
        if(pathActionTask != null){
            pathActionTask.setChangePathCanUse(true);
            commonSiteMemory.getPathActionTaskChangeMap().put(pathActionTask.getVehicleUniqueId(),pathActionTask);
        }
    }

    @Override
    public void end(VehicleTask vehicleTask, Integer currentStepId, CommonSiteMemory commonSiteMemory) {
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
        if (!currentStepId.equals(vehicleTask.getCurrentStepId())) {
            //看下任务的currentStepId是不是待命节点并且已有路径
            boolean flag = false;
            if(customTask.getCustomWaits() != null && customTask.getCustomWaits().get(vehicleTask.getCurrentActionCode()) != null){
                if(vehicleTask.getVehicleStepTasks().get(vehicleTask.getCurrentStepId()) != null && vehicleTask.getVehicleStepTasks().get(vehicleTask.getCurrentStepId()).get(vehicleTask.getCurrentActionCode()) != null){
                    flag = true;
                    currentStepId = vehicleTask.getCurrentStepId();
                }
            }
            if(!flag){
                return;
            }
        }

        String currentActionCode = vehicleTask.getCurrentActionCode();

        CustomAction customAction = customTask.getCustomActions().get(currentActionCode);
        if (customAction == null && customTask.getCustomPreActions() != null) {
            customAction = customTask.getCustomPreActions().get(currentActionCode);
        }
        CustomWaitAction customWaitAction = null;
        String actionItem = null;
        if (customAction != null) {
            actionItem = customAction.getItem();
        } else {
            if (customTask.getCustomWaits() != null) {
                customWaitAction = customTask.getCustomWaits().get(currentActionCode);
            }
            if (customWaitAction != null) {
                actionItem = customWaitAction.getItem();
            }
        }
        try {
            TaskStatus taskStatus = stepTaskHandler(actionItem).end(vehicleTask, currentStepId, commonSiteMemory);
            if (TaskStatus.Wait.equals(taskStatus)){
                taskChangeWait(vehicleTask,currentStepId,customWaitAction,commonSiteMemory);
                sendTaskStatusChange(vehicleTask, taskStatus);
            }
            if (TaskStatus.Finished.equals(taskStatus)) {
                finishTask(vehicleTask,commonSiteMemory,customTask);
            }
        } catch (Exception e) {
            rmsLogService.error(vehicleTask.getSiteId(), "任务[{}]节点[{}]结束出现异常:{}", vehicleTask.getTaskId(), currentStepId, Util.getExceptionInfo(e));
        }
    }


    /**
     * 切换资源
     *
     * @param memoryNeedLockDTO
     * @param commonSiteMemory
     */
    private boolean switchCustomResource(VehicleInfo vehicleInfo, VehicleTask vehicleTask, MemoryNeedLockDTO memoryNeedLockDTO, CommonSiteMemory commonSiteMemory, VehicleTaskPrepare vehicleTaskPrepare) {
        if (memoryNeedLockDTO.getSwitchTaskId() == null) {
            return true;
        }
        Layout layout = mapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
        String switchTaskId = memoryNeedLockDTO.getSwitchTaskId();
        VehicleTask switchTask = commonSiteMemory.getTaskFromExecute(switchTaskId);
        if (switchTask == null || TaskStatus.Wait.equals(switchTask.getTaskStatus())) {
            TaskStatus taskStatus = null;
            if (switchTask != null) {
                taskStatus = switchTask.getTaskStatus();
            }
            rmsLogService.trace(commonSiteMemory.getSiteId(), "小车[{}]准备切换等待任务[{}]状态[{}]到当前任务[{}]!", vehicleInfo.getVehicleCode(), switchTaskId, taskStatus, memoryNeedLockDTO.getTaskId());
            commonSiteMemoryService.unBindVehicle(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel(), switchTaskId, commonSiteMemory);
            targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(), vehicleInfo);
            targetLocationLockService.unlockTargetLocationLockedByTask(commonSiteMemory.getSiteId(), switchTaskId, null);
            storageLockService.unlockStoreCellsByTaskId(commonSiteMemory.getSiteId(), switchTaskId);
            commonSiteMemoryService.unLockLoadsByTaskId(switchTaskId,commonSiteMemory);
            boolean canLock = commonSiteMemory.canLockVehicle(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel(), memoryNeedLockDTO.getTaskId());
            rmsLogService.trace(commonSiteMemory.getSiteId(), "加锁vehicle,vehicleCode:{},taskId:{},result:{}", vehicleTask.getCurrentVehicleCode(), memoryNeedLockDTO.getTaskId(), canLock);
            if (canLock) {
                if (memoryNeedLockDTO.getLoads() != null && switchTask != null && switchTask.getLoads() != null) {
                    List<String> loads = memoryNeedLockDTO.getLoads().stream().filter(load -> switchTask.getLoads().contains(load)).collect(Collectors.toList());
                    boolean canLockLoad = true;
                    for (String loadId : loads) {
                        String loadUniqueId = Util.createId(commonSiteMemory.getSiteId(), memoryNeedLockDTO.getLoadType(), loadId);
                        if (!commonSiteMemory.canLockLoad(loadUniqueId, memoryNeedLockDTO.getTaskId())) {
                            //rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]无法使用等待任务[{}]的载具[{}],当前载具被其他任务[{}]绑定!",memoryNeedLockDTO.getTaskId(),switchTaskId,loadUniqueId,commonSiteMemory.getLoadLockMap().get(loadUniqueId));
                            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotLockLoad, MessageConstant.platform_task_failed_canNotLockLoad, memoryNeedLockDTO.getTaskId(), loadUniqueId, commonSiteMemory.getLoadLockMap().get(loadUniqueId));
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, memoryNeedLockDTO.getTaskId(), vehicleTaskPrepare.getVehicleUniqueId(), vehicleTaskPrepare);
                            canLockLoad = false;
                            break;
                        }
                    }
                    if (!canLockLoad) {
                        //当前有载具无法被该任务使用
                        return false;
                    }
                }
                //等待任务的目标点切换过去
                if (memoryNeedLockDTO.getTargetLocationIds() != null) {
                    List<String> switchTargetCells = new ArrayList<>();
                    if (switchTask != null && switchTask.getTargetLocationIds() != null) {
                        for (Map.Entry<String, List<String>> targetCellMap : switchTask.getTargetLocationIds().entrySet()) {
                            List<String> targetCells = targetCellMap.getValue();
                            if (!CollectionUtils.isEmpty(targetCells)) {
                                for (String targetLocationId : targetCells) {
                                    if (targetLocationId != null && !switchTargetCells.contains(targetLocationId)) {
                                        switchTargetCells.add(targetLocationId);
                                    }
                                }
                            }
                        }
                    }
                    if (!CollectionUtils.isEmpty(switchTargetCells)) {
                        boolean canLockTarget = true;
                        for (Map.Entry<String, List<String>> targetCellMap : memoryNeedLockDTO.getTargetLocationIds().entrySet()) {
                            if (!canLockTarget) {
                                break;
                            }
                            List<String> targetCells = targetCellMap.getValue();
                            if (!CollectionUtils.isEmpty(targetCells)) {
                                Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                                for (String targetLocationId : targetCells) {
                                    if (targetLocationId != null && switchTargetCells.contains(targetLocationId)) {
                                        SysCell sysCell = layout.getSysCellMap().get(targetLocationId);
                                        MatrixMap matrixMap = mapService.getVehicleLocationMap(vehicleModel, sysCell);
                                        Cell cell = sysCell.getCellMap().get(matrixMap.getId());
                                        Integer targetAngle = vehicleInfo.getDirection();
                                        boolean lockTargetArea = formTemplateService.getParamValue(commonSiteMemory.getSiteId(), "All", "lockTargetMethod", true);
                                        if (lockTargetArea) {
                                            targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(targetLocationId, matrixMap, commonSiteMemory);
                                        }
                                        ResultDTO<List<LockCell>> resultDTO = targetLocationLockService.canLockTargetCellUsingTask(cell, memoryNeedLockDTO.getTaskId(), targetAngle, vehicleInfo);
                                        if (!"0".equals(resultDTO.getCode())) {
                                            //rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]无法使用等待任务[{}]的载具[{}],当前载具被其他任务[{}]绑定!",memoryNeedLockDTO.getTaskId(),switchTaskId,loadUniqueId,commonSiteMemory.getLoadLockMap().get(loadUniqueId));
                                            vehicleTaskPrepare.setFailedReasons(targetLocationId, MessageConstant.platform_task_failed_canNotLockLocation, targetCellMap.getKey(), cell.getLocationId(), Util.GSON.toJson(resultDTO.getData()));
                                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory, vehicleTask.getTaskId(), vehicleTaskPrepare.getVehicleUniqueId(), vehicleTaskPrepare);
                                            canLockTarget = false;
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                        if (!canLockTarget) {
                            return false;
                        }
                    }
                }
                VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                if (vehicleWorkStatusDTO != null) {
                    vehicleWorkStatusDTO.setVehicleWaitTask(null);
                }
                if (switchTask != null) {
                    switchTask.setTaskStatus(TaskStatus.Finished);
                    switchTask.setFinishWaitTaskId(memoryNeedLockDTO.getTaskId());
                    switchTask.setUpdateTime(LocalDateTime.now());
                    taskService.saveTaskHistory(switchTask);
                    taskRepository.delete(switchTask);
                    sendTaskStatusChange(switchTask, TaskStatus.Finished);
                }
                taskRepository.deleteById(switchTaskId);
                commonSiteMemory.removeExecuteTaskParams(switchTaskId);
                commonSiteMemory.removePipelineTaskParams(switchTaskId);
                commonSiteMemory.fastRemoveTaskFormExecute(switchTaskId);
                commonSiteMemory.removeVehicleCustomTask(switchTaskId);
                rmsLogService.trace(commonSiteMemory.getSiteId(), "等待任务[{}]切换到当前任务[{}],等待任务完成!", switchTaskId, memoryNeedLockDTO.getTaskId());
                return true;
            } else {
                return false;
            }
        } else if (taskService.checkVehicleCanInterrupter(true, vehicleInfo, commonSiteMemory)) {
            switchTask.setFinishWaitTaskId(vehicleTask.getTaskId());
            taskRepository.save(switchTask);
            commonSiteMemory.taskCancel(switchTaskId, false);
            rmsLogService.info(vehicleTask.getSiteId(), "小车[{}]当前任务[{}]被任务[{}]取消", vehicleTask.getCurrentVehicleCode(), switchTaskId, vehicleTask.getTaskId());
            vehicleTask.setSwitchTaskId(switchTaskId);
            taskLogService.formatTaskLog(LogType.SYSTEM, switchTaskId, null, null, null, null, null,
                    commonSiteMemory.getSiteId(), TaskLogConstant.SWITCH_TASK, TaskLogConstant.SWITCH_TASK_NAME, null, vehicleTask.getTaskId(), null, null, null, LogLevel.INFO);
            GlobalMemory.deleteDeviceTaskByTaskId(switchTaskId);
            return true;
        }
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
        VehicleStatus vehicleStatus = vehicleWorkStatusDTO.getVehicleStatus();
        if (VehicleStatus.Charging.equals(vehicleStatus)) {
            //小车处于充电中
            //尝试切换
            try {
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                return finishCharger(vehicleTask.getSiteId(), vehicleInfo.getVehicleCode(), vehicleModel.getAdapterType(vehicle), vehicleInfo.getVehicleModel(), vehicleTask.getTaskId(), commonSiteMemory, vehicleTaskPrepare);
            }catch (Exception e){
                rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]使用充电小车[{}]出现异常:{}",vehicleTask.getTaskId(),vehicleInfo.getVehicleCode(),Util.getExceptionInfo(e));
            }
        }
        return false;
    }

    /**
     * 资源绑定
     *
     * @param memoryNeedLockDTO
     * @param commonSiteMemory
     */
    private void lockCustomResource(VehicleTask vehicleTask, MemoryNeedLockDTO memoryNeedLockDTO, CommonSiteMemory commonSiteMemory, VehicleInfo vehicleInfo) {
        String taskId = memoryNeedLockDTO.getTaskId();
        String vehicleCode = memoryNeedLockDTO.getVehicleCode();
        List<String> loads = memoryNeedLockDTO.getLoads();
        Map<String, List<String>> targetLocationIds = memoryNeedLockDTO.getTargetLocationIds();
        Map<String, List<String>> storeCellIds = memoryNeedLockDTO.getStoreCellIds();

        if (vehicleCode != null) {
            rmsLogService.trace(commonSiteMemory.getSiteId(), "强制加锁vehicle,vehicleCode:{},taskId:{}", vehicleCode, taskId);
            commonSiteMemory.lockVehicle(vehicleCode, vehicleInfo.getVehicleModel(), taskId);
        }
        if (!CollectionUtils.isEmpty(targetLocationIds)) {
            vehicleTask.addAllTargetCellIds(targetLocationIds);
        }
        if (!CollectionUtils.isEmpty(storeCellIds)) {
            vehicleTask.addAllStoreCellIds(storeCellIds);
        }
        if (!CollectionUtils.isEmpty(memoryNeedLockDTO.getRelyStorages())) {
            vehicleTask.addAllRelyStorage(memoryNeedLockDTO.getRelyStorages());
        }
        if (!CollectionUtils.isEmpty(loads)) {
            for (String loadId : loads) {
                String loadUniqueId = Util.createId(commonSiteMemory.getSiteId(), memoryNeedLockDTO.getLoadType(), loadId);
                commonSiteMemory.lockLoad(taskId, loadUniqueId);
            }
            vehicleTask.addLoads(memoryNeedLockDTO.getLoads());
            vehicleTask.setLoadType(memoryNeedLockDTO.getLoadType());
            vehicleTask.setLoadIds(memoryNeedLockDTO.getLoadMaps());
        }

        if (memoryNeedLockDTO.getChargerCode() != null) {
            vehicleTask.setChargerCode(memoryNeedLockDTO.getChargerCode());
            vehicleTask.setChargerId(memoryNeedLockDTO.getChargerId());
            boolean flag = commonSiteMemory.lockCharger(vehicleTask.getTaskId(),memoryNeedLockDTO.getChargerId(), memoryNeedLockDTO.getChargerCode(), vehicleCode, vehicleInfo.getVehicleModel());
            rmsLogService.info(commonSiteMemory.getSiteId(), "锁充电桩:{},vehicleCode:{},[{}]", memoryNeedLockDTO.getChargerId(), vehicleInfo.getVehicleCode(),flag);
            chargerService.updateChargerStatus(memoryNeedLockDTO.getChargerCode(), ChargerStatusEnum.ASSIGNED);
        }
    }

    /**
     * 任务执行顺序优化
     * @param customTask
     * @param vehicleTask
     */
    private void sortActionExecuteSequence(CustomTask customTask,VehicleTask vehicleTask,Layout layout,VehicleInfo vehicleInfo,CommonSiteMemory commonSiteMemory){

        if(customTask.getCustomExecuteSequenceMap() == null){
            return;
        }

        Integer currentStep = vehicleTask.getCurrentStepId();
        if(currentStep == null){
            currentStep = 0;
        }
        List<String> actionCodes = customTask.getActionCodes();
        String currentActionCode = actionCodes.get(currentStep);
        Map<String,CustomAction> customActionMap = customTask.getCustomActions();
        Map<String,Object> actualTarget = vehicleTask.getActualTarget();
        CustomAction currentAction = customActionMap.get(currentActionCode);
        if(currentAction == null || currentAction.getExecuteSequenceCode() == null){
            return;
        }
        String executeSequenceCode = currentAction.getExecuteSequenceCode();
        CustomExecuteSequence customExecuteSequence = customTask.getCustomExecuteSequenceMap().get(executeSequenceCode);
        if(customExecuteSequence == null || customExecuteSequence.isSorted()){
            return;
        }

        TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
        TaskBaseStrategyValue taskBaseStrategyValue = taskHoursStrategy.getTaskBaseStrategyValue();
        boolean computePath = taskBaseStrategyValue.isComputePath();
        String currentLocationId = vehicleInfo.getCurrentLocationId();

        boolean isEmpty = true;
        if(!CollectionUtils.isEmpty(vehicleInfo.getContainers())){
            for(Container container : vehicleInfo.getContainers()){
                if(container.getLoadCode() != null && !"0".equals(container.getLoadCode())){
                    isEmpty = false;
                    break;
                }
            }
        }

        List<String> resultCodes = new ArrayList<>();

        List<List<CustomAction>> sortAction = new ArrayList<>();
        for(int i = 0;i < actionCodes.size();i++){
            String actionCode = actionCodes.get(i);
            CustomAction customAction = customActionMap.get(actionCode);
            if(i < currentStep || customAction == null || customAction.getExecuteSequenceCode() == null || executeSequenceCode.equals(customAction.getStepExecuteSequence())){
                //已执行过的，待命节点的，任务不需要顺序优化的
                if(!CollectionUtils.isEmpty(sortAction)){
                    resultCodes.addAll(sortActions(sortAction,layout,currentLocationId,actualTarget,computePath,isEmpty,vehicleTask.getTaskId(),vehicleInfo));
                    customExecuteSequence.setSorted(true);
                    sortAction = new ArrayList<>();
                }
                resultCodes.add(actionCode);
            }else{
                if(CollectionUtils.isEmpty(sortAction)){
                    List<CustomAction> customActions = new ArrayList<>();
                    customActions.add(currentAction);
                    sortAction.add(customActions);
                }else{
                    List<CustomAction> customActions = sortAction.get(sortAction.size()-1);
                    CustomAction lastAction = customActions.get(customActions.size()-1);
                    if(lastAction.getStepExecuteSequence() != null && lastAction.getStepExecuteSequence().equals(customAction.getStepExecuteSequence())){
                        customActions.add(customAction);
                    }else{
                        List<CustomAction> current = new ArrayList<>();
                        current.add(currentAction);
                        sortAction.add(current);
                    }
                }
            }
        }
        if(!CollectionUtils.isEmpty(sortAction)){
            resultCodes.addAll(sortActions(sortAction,layout,currentLocationId,actualTarget,computePath,isEmpty,vehicleTask.getTaskId(),vehicleInfo));
            customExecuteSequence.setSorted(true);
        }
        if(resultCodes.size() == actionCodes.size()){
            customTask.setActionCodes(resultCodes);
        }
    }

    private List<String> sortActions(List<List<CustomAction>> sortAction,Layout layout,String currentLocation,Map<String,Object> actualTarget,boolean computePath,boolean isEmpty,String taskId,VehicleInfo vehicleInfo){
        List<String> actionCodes = new ArrayList<>();
        if(!CollectionUtils.isEmpty(sortAction)){
            //判断下一个节点是否是需要顺序优化或者不在一个优化序列里面
            if(sortAction.size() == 1){
                actionCodes.addAll(sortAction.get(0).stream().map(CustomAction::getCode).collect(Collectors.toList()));
            }else{

                SysCell currentCell = layout.getSysCellMap().get(currentLocation);
                while (sortAction.size()>0){
                    int index = sortAction(currentCell,sortAction,actualTarget,computePath,isEmpty,taskId,vehicleInfo,layout);
                    String paramKey = null;
                    List<CustomAction> customActions = sortAction.get(index);
                    for(int i = 0;i < customActions.size();i++){
                        CustomAction customAction = customActions.get(i);
                        actionCodes.add(customAction.getCode());
                        if(i == customActions.size()-1){
                            paramKey = customAction.getStep();
                        }
                    }

                    String locationId = String.valueOf(actualTarget.get(Constant.stepTargetLocation+"-"+paramKey));
                    currentCell = layout.getSysCellMap().get(locationId);
                    sortAction.remove(index);
                }
            }
        }
        return actionCodes;
    }

    public int sortAction(SysCell currentCell,List<List<CustomAction>> customActions,
                                      Map<String,Object> actualTarget,boolean computePath,boolean isEmpty,String taskId,
                                      VehicleInfo vehicleInfo,Layout layout){
        if(customActions.size() == 1){
            return 0;
        }
        Integer index = null;
        double min = 0;
        for(int i = 0; i < customActions.size();i++){
            CustomAction customAction = customActions.get(i).get(0);
            String locationId = String.valueOf(actualTarget.get(Constant.stepTargetLocation+"-"+customAction.getStep()));
            SysCell targetCell = layout.getSysCellMap().get(locationId);
            if(computePath){
                AStarPathDTO aStarPathDTO = null;
                if(currentCell.getAreaCode().equals(targetCell.getAreaCode()) || ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode()) || ParamType.ELEVATOR.toString().equals(targetCell.getAreaCode())){
                    String scopeCode = null;
                    if (customAction.getPathCode() != null) {
                        scopeCode = customAction.getPathCode().get(vehicleInfo.getCurrentMapId());
                    }
                    scopeCode = mapService.getScopeCode(vehicleInfo.getSiteId(), scopeCode, vehicleInfo, vehicleInfo.getCurrentMapId());
                    MatrixMap matrixMap = mapService.getMemoryMatrixMap(vehicleInfo.getCurrentMapId());
                    if(isEmpty){
                        AStarShortestPath starShortestPath = pathService.getEmptyAStarShortestPath(matrixMap, vehicleInfo, vehicleInfo.getDirection(), taskId,currentCell.getLocationId(), targetCell.getLocationId(), scopeCode, null, false, null);
                        aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), targetCell.getLocationId(), starShortestPath, taskId, vehicleInfo.getVehicleCode(), null, vehicleInfo, null, false, vehicleInfo.getDirection(), null);
                    }else{
                        AStarShortestPath starShortestPath = pathService.getHeavyAStarShortestPath(matrixMap, scopeCode,currentCell.getLocationId(), targetCell.getLocationId(), vehicleInfo,vehicleInfo.getDirection(),taskId,null,false, null);
                        aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), targetCell.getLocationId(), starShortestPath, taskId, vehicleInfo.getVehicleCode(), null, vehicleInfo, null, false, vehicleInfo.getDirection(), null);
                    }
                    if (null == aStarPathDTO || (CollectionUtils.isEmpty(aStarPathDTO.getRelations()) && CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds()))){

                    }else{
                        double distance = Util.getPathDistance(aStarPathDTO.getRelations());
                        if(min == 0 || min > distance){
                            min = distance;
                            index = i;
                        }
                    }
                }
            }else{
                double distance = Util.getDistance(currentCell, targetCell);
                if(min == 0 || min > distance){
                    min = distance;
                    index = i;
                }
            }
        }
        if(index == null){
            index = 0;
        }
        return index;
    }
}