package com.dao.webhook.service;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.entity.device.DeviceEntity;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.Container;
import com.dao.memory.ThreadType;
import com.dao.util.Constant;
import com.dao.util.ReentrantLockUtil;
import com.dao.webhook.entity.WebHookMessage;
import com.google.gson.reflect.TypeToken;
import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.*;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.entity.ChargingStrategyType;
import com.dao.charger.service.IdleHoursStrategyService;
import com.dao.dto.adapter.vehicle.AdapterTaskStatus;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.load.LoadService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.scene.charger.VehicleChargeService;
import com.dao.task.entity.VehicleTaskType;
import com.dao.task.entity.VehicleWaitTask;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.dto.VehicleDetailDTO;
import com.dao.vehicle.service.VehicleService;
import com.dao.vehicle.service.VehicleStatusService;
import com.dao.webhook.dto.*;
import com.dao.webhook.dto.AlertMessagePushDTO;
import com.dao.webhook.dto.EStopPushDTO;
import com.dao.webhook.dto.TaskStatePushDTO;
import com.dao.webhook.dto.VehicleErrorPushDTO;
import com.dao.webhook.entity.VehicleInfoChange;
import com.dao.webhook.entity.VehicleScramStatus;
import com.dao.webhook.entity.VehicleTaskChange;
import com.dao.webhook.eventhanlder.RMSEventBus;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.DaoPubCommonTopic;
import com.dao.common.topic.WebHookTopic;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.resource.service.ResourceGroupService;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.estop.entity.EStop;
import com.dao.translate.I18nService;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.entity.VehicleErrorRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.ZoneOffset;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import org.springframework.util.StringUtils;

import java.util.stream.Collectors;

@Service
@Slf4j
public class WebHookPushService {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private RMSEventBus rmsEventBus;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private I18nService i18nService;

    @LazyInjectOnce
    private VehicleService vehicleService;

    @LazyInjectOnce
    private LoadService loadService;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @LazyInjectOnce
    private IdleHoursStrategyService idleHoursStrategyService;

    @LazyInjectOnce
    private AlertCenterService alertCenterService;

    @Autowired
    private MessagePushDispatcher messagePushDispatcher;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    public static Map<String, VehicleInfo> dbVehicleInfos = new NullSafeConcurrentMap<>();

    public static Map<String, Load> dbLoads = new NullSafeConcurrentMap<>();

    public static Map<String, VehicleTaskChange> lastVehicleTaskMap = new NullSafeConcurrentMap<>();

    public static Map<String, VehicleInfoChange> lastVehicleInfoMap = new NullSafeConcurrentMap<>();
    /**
     * 判断当前site的小车信息是否改变，并推送出去
     *
     * @param siteId
     */
    public void judgeVehicleInfoIsChangedAndPush(Integer siteId) {
        if (commonSiteMemoryManager.isSystemLock()) {
            try {
                //小车锁格推送
                Iterator<Map.Entry<String, GeometricSys3>> entryIterator = GlobalMemory.geometricSysMap.entrySet().iterator();
                while (entryIterator.hasNext()) {
                    try {
                        Map.Entry<String, GeometricSys3> entry = entryIterator.next();
                        String siteKey = siteId + Constant.HYPHEN;
                        if (null != entry.getKey() && entry.getKey().contains(siteKey)) {
                            GeometricSys3 geometricSys3 = entry.getValue();
                            messagePushDispatcher.pushVehicleLockCells(siteId, geometricSys3.getAllLockedCells());
                        }
                    } catch (Exception e) {
                        rmsLogService.error(siteId, "锁格推送异常:{}", Util.getExceptionInfo(e));
                    }
                }
            } catch (Exception e) {
                rmsLogService.error(siteId, "锁格推送异常:{}", Util.getExceptionInfo(e));
            }
            try {
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                if(!CollectionUtils.isEmpty(GlobalMemory.deleteVehicleInfoMap)){
                    for(VehicleInfo vehicleInfo : GlobalMemory.deleteVehicleInfoMap.values()){
                        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
                        if(siteMemory.getVehicleInfoMap().get(vehicleInfo.getId()) == null){
                            GlobalMemory.deleteVehicleInfoMap.remove(vehicleInfo.getId());
                        }
                    }
                }
                if (!CollectionUtils.isEmpty(commonSiteMemory.getVehicleInfoMap())) {
                    Map<String, VehicleInfo> saveVehicleInfos = new HashMap<>();
                    List<VehicleDetailDTO> vehicleDetailDTOS = new ArrayList<>();
                    List<String> deleteVehicles = new ArrayList<>();
                    for (VehicleInfo vehicleInfo : commonSiteMemory.getVehicleInfoMap().values()) {
                        if (vehicleInfo != null && siteId.equals(vehicleInfo.getSiteId())) {
                            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                            VehicleInfo dbVehicleInfo = dbVehicleInfos.get(vehicleInfo.getId());
                            if (dbVehicleInfo == null) {
                                saveVehicleInfos.put(vehicleInfo.getId(), Util.GSON.fromJson(Util.GSON.toJson(vehicleInfo), VehicleInfo.class));
                                VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                                vehicleDetailDTO.setVehicleInfo(vehicleInfo);
                                vehicleDetailDTO.setVehicleWorkStatusDTO(vehicleWorkStatusDTO);
                                vehicleDetailDTO.setTaskId(commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel()));
                                vehicleDetailDTOS.add(vehicleDetailDTO);
                            } else {
                                VehicleInfo saveInfo = Util.vehicleInfoIsChange(vehicleInfo, dbVehicleInfo);
                                if (saveInfo != null) {
                                    saveVehicleInfos.put(vehicleInfo.getId(), Util.GSON.fromJson(Util.GSON.toJson(vehicleInfo), VehicleInfo.class));
                                    VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                                    vehicleDetailDTO.setVehicleInfo(vehicleInfo);
                                    vehicleDetailDTO.setVehicleWorkStatusDTO(vehicleWorkStatusDTO);
                                    vehicleDetailDTO.setTaskId(commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel()));
                                    vehicleDetailDTOS.add(vehicleDetailDTO);
                                }
                            }
                            if (GlobalMemory.deleteVehicleInfoMap.containsKey(vehicleInfo.getId())) {
                                deleteVehicles.add(vehicleInfo.getId());
                                GlobalMemory.deleteVehicleInfoMap.remove(vehicleInfo.getId());
                                VehicleInfo deleteVehicleInfo = new VehicleInfo();
                                deleteVehicleInfo.setSiteId(vehicleInfo.getSiteId());
                                deleteVehicleInfo.setVehicleCode(vehicleInfo.getVehicleCode());
                                deleteVehicleInfo.setVehicleType(vehicleInfo.getVehicleType());
                                deleteVehicleInfo.setVehicleModel(vehicleInfo.getVehicleModel());
                                deleteVehicleInfo.setCurrentLocationId("-1");
                                deleteVehicleInfo.setCurrentNaviId("-1");
                                VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                                vehicleDetailDTO.setVehicleInfo(deleteVehicleInfo);
                                vehicleDetailDTO.setVehicleWorkStatusDTO(vehicleWorkStatusDTO);
                                vehicleDetailDTO.setTaskId(commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel()));
                                vehicleDetailDTOS.add(vehicleDetailDTO);
                            }
                            try {
                                Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                                if (vehicle != null && vehicle.getRegister()) {
                                    //commonSiteMemory.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentCellId(),vehicleInfo);
                                    targetLocationLockService.unlockTargetCellPerVehicle(vehicleInfo);
                                    String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                                    VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
                                    //判断小车如果能收到实时消息把拍急停的告警清除,拍急停错误 需要根据不同小车确定code
                                    if (vehicleWorkStatusDTO != null && vehicleWorkStatusDTO.getAlertItemLevel() != null) {
                                        AlertCenter patAlert = alertCenterService.deleteAlertCenterItem(AlertType.VEHICLE_ALERT, vehicle.getVehicleCode(), null, "", vehicle.getVehicleType(), "3010",commonSiteMemory);
                                        if (patAlert != null) {
                                            alertCenterRepository.save(patAlert);
                                        }
                                        AlertCenter offlineAlert1 = alertCenterService.deleteAlertCenterItem(AlertType.VEHICLE_ALERT, vehicle.getVehicleCode(), null, "", vehicle.getVehicleType(), "warnTimeout",commonSiteMemory);
                                        if (offlineAlert1 != null) {
                                            alertCenterRepository.save(offlineAlert1);
                                        }
                                        AlertCenter offlineAlert2 = alertCenterService.deleteAlertCenterItem(AlertType.VEHICLE_ALERT, vehicle.getVehicleCode(), null, "", vehicle.getVehicleType(), "errorTimeout",commonSiteMemory);
                                        if (offlineAlert2 != null) {
                                            alertCenterRepository.save(offlineAlert2);
                                        }
                                    }
                                    alertCenterService.removeLocationAlert(vehicleInfo, vehicleInfo.getSiteId());
                                    if (taskId != null) {
                                        if (vehicleWorkStatusDTO == null) {
                                            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                                            if (vehicleTask == null) {
                                                vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                                            }
                                            if (vehicleTask == null) {
                                                //小车绑定任务却在内存没找到
                                                //告警
                                                rmsLogService.debug(siteId, "小车[{}]存在任务锁,但未找到任务[{}]", vehicle.getVehicleCode(), taskId);
                                            } else {
                                                if (TaskStatus.Wait.equals(vehicleTask.getTaskStatus())) {
                                                    rmsLogService.info(vehicleInfo.getSiteId(), "小车[{}]收到信息时任务[{}]处于等待状态!", vehicleInfo.getVehicleCode(), vehicleTask.getTaskId());
                                                    VehicleWaitTask vehicleWaitTask = vehicleTask.getVehicleWaitTask();
                                                    vehicleStatusService.goIntoVehicleStatusStandBy(siteId, vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel(), vehicleWaitTask);
                                                } else if (VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())) {
                                                    rmsLogService.info(vehicleInfo.getSiteId(), "小车[{}]收到信息时执行充电任务[{}]!", vehicleInfo.getVehicleCode(), vehicleTask.getTaskId());
                                                    vehicleStatusService.goIntoVehicleStatusCharging(siteId, vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                                                } else {
                                                    rmsLogService.info(vehicleInfo.getSiteId(), "小车[{}]收到信息时存在任务,转为工作状态!", vehicleInfo.getVehicleCode());
                                                    vehicleStatusService.goIntoVehicleStatusWorking(siteId, vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                                                }
                                            }
                                        }
//                                        PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
//                                        if (pathActionTask != null && pathActionTask.getTaskId().equals(taskId)) {
//                                            VehicleOrder vehicleOrder = new VehicleOrder();
//                                            vehicleOrder.setSerialNumber(pathActionTask.getVehicleCode());
//                                            vehicleOrder.setOrderId(pathActionTask.getTaskStepId());
//                                            vehicleOrder.setOrderUpdateId(pathActionTask.getOrderUpdateId());
//                                            if (!CollectionUtils.isEmpty(pathActionTask.getOrderNodes())) {
//                                                List<OrderNode> orderNodes = pathActionTask.getOrderNodes().stream().filter(orderNode -> !ActionState.FINISHED.equals(orderNode.getActionState())).collect(Collectors.toList());
//                                                vehicleOrder.setNodes(orderNodes);
//                                            }
//                                            if (!CollectionUtils.isEmpty(pathActionTask.getOrderEdges())) {
//                                                List<OrderEdge> orderEdges = pathActionTask.getOrderEdges().stream().filter(orderEdge -> !ActionState.FINISHED.equals(orderEdge.getActionState())).collect(Collectors.toList());
//                                                vehicleOrder.setEdges(orderEdges);
//                                            }
//                                            SimulatorService simulatorService = adapterVehicleService.getSimulatorService(vehicleModel.getAdapterType(vehicle));
//                                            long time = simulatorService.getOrderTimeCost(siteId, vehicleModel.getCode(), vehicle.getVehicleCode(), vehicleOrder);
//                                            vehicleInfo.setTaskTime(time);
//                                        }
                                    } else {
                                        if (vehicleWorkStatusDTO != null) {
                                            if (AlertItemLevel.ERROR.equals(vehicleWorkStatusDTO.getAlertItemLevel()) && !VehicleStatus.Error.equals(vehicleWorkStatusDTO.getVehicleStatus())) {
                                                rmsLogService.info(vehicleInfo.getSiteId(), "小车[{}]当前存在error告警,同时小车不是非可用状态,转为非可用状态!", vehicleInfo.getVehicleCode());
                                                vehicleStatusService.goIntoVehicleStatusError(siteId, vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel(), null,
                                                        "wcs.vehicleErrorReason.idleWithAlert");
                                            }
                                        } else {
                                            vehicleStatusService.goIntoVehicleStatusIdle(vehicle.getSiteId(), vehicle.getVehicleCode(), vehicle.getVehicleModel());
                                        }
                                        //收到小车实时消息时未有任务则强制锁当前目标点锁
                                        if (vehicleInfo.getAdapterTaskStatus() == null || AdapterTaskStatus.NoTask.equals(vehicleInfo.getAdapterTaskStatus())) {
                                            if (vehicleInfo.getCurrentLocationId() != null) {
                                                VehicleInfo targetVehicle = commonSiteMemory.getVehicleInfoByLocationId(vehicleInfo.getCurrentLocationId());
                                                if (targetVehicle == null || !vehicleInfo.getId().equals(targetVehicle.getVehicleCode())) {
                                                    targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(), vehicleInfo);
                                                }
                                            }
                                            if (vehicleWorkStatusDTO == null || (OnlineStatus.ONLINE.equals(vehicleWorkStatusDTO.getOnlineStatus()) && VehicleStatus.Connecting.equals(vehicleWorkStatusDTO.getVehicleStatus()))) {
                                                //vehicleStatus = VehicleStatus.Idle;
                                                vehicleStatusService.goIntoVehicleStatusIdle(vehicle.getSiteId(), vehicle.getVehicleCode(), vehicle.getVehicleModel());
                                            }
                                        }

                                    }
                                    //尝试进行加锁
                                    GlobalMemory.vertx.executeBlocking(f -> handleVehicleBattery(siteId, commonSiteMemory), false);
                                }
                            } catch (Exception e) {
                                rmsLogService.error(siteId, "处理小车[{}}信息异常:{}", vehicleInfo.getVehicleCode(), Util.getExceptionInfo(e));
                            }
                        }
                    }
                    vehicleService.deleteVehicleInfoById(deleteVehicles);
                    if (!CollectionUtils.isEmpty(saveVehicleInfos)) {
                        vehicleService.saveVehicleInfos(new ArrayList<>(saveVehicleInfos.values()));
                        dbVehicleInfos.putAll(saveVehicleInfos);
                    }
                    messagePushDispatcher.pushVehicleMessage(siteId, vehicleDetailDTOS);
                }
            } catch (Exception e) {
                rmsLogService.error(siteId, "保存小车信息异常[{}]!", Util.getExceptionInfo(e));
            }
            try {
                pushVehicleInfo(siteId);
                pushVehicleTask(siteId);

            } catch (Exception exception) {
                rmsLogService.error(siteId, "推送小车信息线程异常[{}]!", Util.getExceptionInfo(exception));
            }
        }
    }

    /**
     * 推送小车实时信息
     *
     * @param siteId
     */
    public void pushVehicleInfo(Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, VehicleInfo> vehicleInfoMap = siteMemory.getVehicleInfoMap();
        Iterator<String> iterator = vehicleInfoMap.keySet().iterator();
        while (iterator.hasNext()) {
            String vehicleUniqueId = iterator.next();
            VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicleUniqueId);
            String json = Util.GSON.toJson(vehicleInfo);
            VehicleInfoChange vehicleInfoChange = Util.GSON.fromJson(json, VehicleInfoChange.class);

            VehicleInfoChange lastVehicleInfo = lastVehicleInfoMap.get(vehicleUniqueId);
            if (lastVehicleInfo == null || !lastVehicleInfo.equals(vehicleInfoChange)) {
                VehicleTask task = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                if (task == null) {
                    task = siteMemory.getTaskFromPipelineByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                }
                String taskId = null;
                if (task != null) {
                    taskId = task.getTaskId();
                }
                rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_VEHICLE_REALTIME_INFO.toString(), new WebHookMessage(vehicleInfoChange), taskId,
                        vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleType(), vehicleInfo.getVehicleModel());
                lastVehicleInfoMap.put(vehicleUniqueId, vehicleInfoChange);
            }
        }
    }

    /**
     * 推送小车任务状态信息
     *
     * @param siteId
     */
    public void pushVehicleTask(Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, VehicleInfo> vehicleInfoMap = siteMemory.getVehicleInfoMap();
        Iterator<String> iterator = vehicleInfoMap.keySet().iterator();
        while (iterator.hasNext()) {
            String vehicleUniqueId = iterator.next();
            VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicleUniqueId);
            String vehicleCode = vehicleInfo.getVehicleCode();
            String vehicleModel = vehicleInfo.getVehicleModel();
            VehicleWorkStatusDTO vehicleWorkStatus = siteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
            VehicleTask currentTask = siteMemory.getTaskFromPipelineByVehicleCode(vehicleCode, vehicleModel);
            if (currentTask == null) {
                currentTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleCode, vehicleModel);
            }

            //塞新的任务信息
            VehicleTaskChange newVehicleTaskChange = new VehicleTaskChange();
            if (vehicleWorkStatus == null) {
                rmsLogService.debug(siteId, "查不到小车[{}]的VehicleWorkStatusDTO实体", vehicleCode);
                break;
            }
            newVehicleTaskChange.setVehicleStatus(vehicleWorkStatus.getVehicleStatus());
            newVehicleTaskChange.setVehicleCode(vehicleWorkStatus.getVehicleCode());
            newVehicleTaskChange.setVehicleType(vehicleInfo.getVehicleType());
            newVehicleTaskChange.setVehicleModel(vehicleInfo.getVehicleModel());
            String taskId = null;
            if (currentTask != null) {
                taskId = currentTask.getTaskId();
                newVehicleTaskChange.setTaskId(currentTask.getTaskId());
            }
            newVehicleTaskChange.setContainers(vehicleInfo.getContainers());
            List<ResourceGroup> resourceGroupByCode = resourceGroupService.getResourceGroupByCode(ParamType.VEHICLE.toString(), vehicleUniqueId, siteId);
            List<String> groupNames = resourceGroupByCode.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
            newVehicleTaskChange.setResourceGroupNames(groupNames);

            VehicleTaskChange lastVehicleTaskChange = lastVehicleTaskMap.get(vehicleUniqueId);
            //判断老信息和新的是否相同
            if (lastVehicleTaskChange == null || !lastVehicleTaskChange.equals(newVehicleTaskChange)) {
                rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_VEHICLE_COLOUR_CHANGE.toString(), new WebHookMessage(newVehicleTaskChange), taskId,
                        vehicleWorkStatus.getVehicleCode(), vehicleWorkStatus.getVehicleType(), vehicleWorkStatus.getVehicleModel());
                lastVehicleTaskMap.put(vehicleUniqueId, newVehicleTaskChange);
            }

        }
    }

    /**
     * 推送小车紧急状态变化
     *
     * @param siteId
     * @param vehicleScramStatus
     */
    public void pushVehicleScram(Integer siteId, VehicleScramStatus vehicleScramStatus) {
        rmsLogService.debug(siteId, "小车[{}]的急停状态变化[{}]", vehicleScramStatus.getVehicleCode(), vehicleScramStatus.getVehicleScram());
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String taskId = null;
        VehicleTask vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleScramStatus.getVehicleCode(), vehicleScramStatus.getVehicleModel());
        if (vehicleTask == null) {
            vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleScramStatus.getVehicleCode(), vehicleScramStatus.getVehicleModel());
        }
        if (vehicleTask != null) {
            taskId = vehicleTask.getTaskId();
        }
        rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_VEHICLE_SCRAM.toString(), new WebHookMessage(vehicleScramStatus), taskId,
                vehicleScramStatus.getVehicleCode(), vehicleScramStatus.getVehicleType(), vehicleScramStatus.getVehicleModel());
    }

    /**
     * 推送小车紧急状态变化
     *
     * @param siteId
     * @param customMessage
     */
    public void pushCustomMessage(Integer siteId, CustomMessage customMessage) {
        rmsLogService.debug(siteId, "推送自定义消息内容[{}]", customMessage);
        rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_CUSTOM_MESSAGE.toString(), new WebHookMessage(customMessage), null, null, null, null);
    }

    /**
     * 推送任务状态改变
     *
     * @param vehicleTask
     * @param taskStatus
     */
    public void pushTaskStatusChange(VehicleTask vehicleTask, TaskStatus taskStatus) {
        try {
            TaskStatePushDTO taskStatePushDTO = new TaskStatePushDTO();
            taskStatePushDTO.setTaskStatus(taskStatus);
            taskStatePushDTO.setVehicleCode(vehicleTask.getCurrentVehicleCode());
            taskStatePushDTO.setTaskId(vehicleTask.getTaskId());
            taskStatePushDTO.setCustomOrderCode(vehicleTask.getCustomOrderCode());
            taskStatePushDTO.setCustomCode(vehicleTask.getCustomCode());
//            Map<String, List<String>> targetLocationIds = vehicleTask.getTargetLocationIds();
//            List<String> targetCells = new ArrayList<>();
//            for (String key : targetLocationIds.keySet()){
//                List<String> targets = targetLocationIds.get(key);
//                targetCells.addAll(targets);
//            }
            //taskStatePushDTO.setTargetCell(targetCells);
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
            Vehicle vehicle = siteMemory.getVehicleByVehicleCode(vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel());
            String vehicleCode = null;
            String vehicleType = null;
            String vehicleModel = null;
            if (vehicle != null) {
                vehicleCode = vehicle.getVehicleCode();
                vehicleType = vehicle.getVehicleType();
                vehicleModel = vehicle.getVehicleModel();
            }
            rmsEventBus.pubEvent(vehicleTask.getSiteId(), WebHookTopic.PLATFORM_TASK_STATUS_CHANGE.toString(), new WebHookMessage(taskStatePushDTO),
                    vehicleTask.getTaskId(), vehicleCode, vehicleType, vehicleModel);
        } catch (Exception exception) {
            rmsLogService.error(vehicleTask.getSiteId(), "任务状态推送出现异常[{}]!", Util.getExceptionInfo(exception));
        }
    }

    /**
     * 推送小车错误状态
     *
     * @param siteId
     * @param vehicleErrorRecord
     */
    public void pushVehicleError(Integer siteId, VehicleErrorRecord vehicleErrorRecord) {
        try {
            VehicleErrorPushDTO vehicleErrorPushDTO = new VehicleErrorPushDTO();
            vehicleErrorPushDTO.setSiteId(siteId);
            vehicleErrorPushDTO.setTaskId(vehicleErrorRecord.getTaskId());
            vehicleErrorPushDTO.setErrorCode(vehicleErrorRecord.getErrorCode());
            vehicleErrorPushDTO.setErrorName(vehicleErrorRecord.getErrorName());
            vehicleErrorPushDTO.setErrorContent(vehicleErrorRecord.getErrorContent());
            vehicleErrorPushDTO.setErrorTime(vehicleErrorRecord.getCreateTime().toInstant(ZoneOffset.ofHours(8)).toEpochMilli());
            vehicleErrorPushDTO.setVehicleCode(vehicleErrorRecord.getVehicleCode());
            rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_VEHICLE_ERROR_REPORT.toString(), new WebHookMessage(vehicleErrorPushDTO),
                    vehicleErrorRecord.getTaskId(), vehicleErrorRecord.getVehicleCode(), null, null);
        } catch (Exception exception) {
            rmsLogService.error(siteId, "推送小车错误状态出现异常[{}]!", Util.getExceptionInfo(exception));
        }
    }

    /**
     * 告警信息推送
     *
     * @param alertItem
     * @param alertCenter
     */
    public void pushAlertCenter(AlertItem alertItem, AlertCenter alertCenter) {
        if (alertCenter == null) {
            return;
        }
        Integer siteId = alertCenter.getSiteId();
        try {
            AlertMessagePushDTO alertMessagePushDTO = new AlertMessagePushDTO();
            alertMessagePushDTO.setAlertType(alertCenter.getAlertType());
            if (alertItem != null) {
                alertMessagePushDTO.setErrorCode(alertItem.getAlertCode());
                alertMessagePushDTO.setErrorName(i18nService.getValueFromI18n(alertItem.getAlertNameI18NKey()));
                alertMessagePushDTO.setErrorContent(alertItem.getAlertContentI18NKey());
            }

            alertMessagePushDTO.setReportTime(System.currentTimeMillis());
            alertMessagePushDTO.setSiteId(siteId);
            alertMessagePushDTO.setTaskId(alertCenter.getTaskId());
            alertMessagePushDTO.setVehicleCode(alertCenter.getVehicleCode());
            rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_PROBLEM_CHANGE.toString(), new WebHookMessage(alertMessagePushDTO),
                    alertCenter.getTaskId(), alertCenter.getVehicleCode(), alertCenter.getVehicleType(), alertCenter.getVehicleModel());
            messagePushDispatcher.pushAlertCenter(alertItem, alertCenter);
        } catch (Exception exception) {
            rmsLogService.error(siteId, "推送告警信息出现异常[{}]!", Util.getExceptionInfo(exception));
        }
    }

    public void pushDeviceStatus(DeviceEntity device) {
        if (device == null) {
            return;
        }
        Integer siteId = device.getSiteId();
        try {
            DeviceMessagePushDTO deviceMessagePushDTO = new DeviceMessagePushDTO();
            deviceMessagePushDTO.setDeviceId(device.getId());
            deviceMessagePushDTO.setDeviceStatus(device.getDeviceStatus());
            deviceMessagePushDTO.setReportTime(System.currentTimeMillis());
            deviceMessagePushDTO.setSiteId(siteId);
            deviceMessagePushDTO.setStatusMap(device.getDeviceStatusMap());
            
            rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_DEVICE_STATUS_CHANGE.toString(), new WebHookMessage(deviceMessagePushDTO), null, null, null, null);
//            messagePushDispatcher.pushAlertCenter(alertItem, alertCenter);
        } catch (Exception exception) {
            rmsLogService.error(siteId, "推送设备状态信息出现异常[{}]!", Util.getExceptionInfo(exception));
        }
    }

    /**
     * 推送急停区消息
     *
     * @param eStopJson
     * @param routeKey
     */
    public void pushEStop(String eStopJson, String routeKey) {
        Integer siteId = null;
        try {
            String topic = routeKey.split("s")[0];
            if (DaoPubCommonTopic.EMERGENCY_STOP_CHANGE.equals(topic)) {
                List<EStop> eStopList = Util.GSON.fromJson(eStopJson, new TypeToken<List<EStop>>() {
                }.getType());
                List<EStopPushDTO> eStopPushDTOList = new ArrayList<>();
                EStopPushDTO eStopPushDTO;
                for (EStop eStop : eStopList) {
                    siteId = eStop.getSiteId();
                    eStopPushDTO = new EStopPushDTO();
                    eStopPushDTO.setEstopType(eStop.getEstopType());
                    eStopPushDTO.setName(eStop.getName());
                    eStopPushDTO.setCode(eStop.getCode());
                    eStopPushDTO.setGroup(eStop.getGroup());
                    eStopPushDTO.setAreaCode(eStop.getAreaCode());
                    eStopPushDTO.setActivated(eStop.isActivated());
                    eStopPushDTO.setMapId(eStop.getMapId());
                    eStopPushDTO.setSiteId(eStop.getSiteId());
                    eStopPushDTOList.add(eStopPushDTO);
                }
                rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_PARTITION_ESTOP.toString(), new WebHookMessage(eStopPushDTOList),
                        null, null, null, null);
                messagePushDispatcher.pushEStop(siteId, eStopPushDTOList);
            }
        } catch (Exception exception) {
            rmsLogService.error(siteId, "推送急停区信息出现异常[{}]!", Util.getExceptionInfo(exception));
        }
    }


    private void handleVehicleBattery(Integer siteId, CommonSiteMemory commonSiteMemory, VehicleInfo vehicleInfo,
                                      Vehicle vehicle, VehicleModel vehicleModel, VehicleWorkStatusDTO vehicleWorkStatusDTO) {
        Integer batteryWarningValue = 0;
        //检测小车电量低电量上报错误
        //=查找小车充电策略，如果没有绑定充电策略，选择默认充电策略，如果有多个充电策略 选择设定的最大值报警。
        List<ChargingStrategy> chargingStrategyList = new ArrayList<>();
        List<ResourceGroup> resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),
                vehicleInfo.getId(), ParamType.CHARGE_STRATEGY.toString());
        if (CollectionUtils.isEmpty(resourceGroups)) {
            String strategyId = Util.createId(siteId, "GLOBAL");
            ChargingStrategy chargingStrategy = commonSiteMemory.getChargingStrategyById(strategyId);
            if (chargingStrategy != null) {
                chargingStrategyList.add(chargingStrategy);
            }
        } else {
//                    resourceGroups.forEach(item->{
//                        if(!CollectionUtils.isEmpty(item.getMembers())){
//                            item.getMembers().forEach(member->{
//                                chargingStrategyList.add(chargingStrategyRepository.getById(member));
//                            });
//                        }
//                    });
            resourceGroups.forEach(item -> {
                ChargingStrategy chargingStrategy = commonSiteMemory.getChargingStrategyById(item.getId());
                if (chargingStrategy != null) {
                    chargingStrategyList.add(chargingStrategy);
                }
            });
        }
        if (!CollectionUtils.isEmpty(chargingStrategyList)) {
            for (ChargingStrategy chargingStrategy : chargingStrategyList) {
                Integer itemValue = null;
                ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategy.getId());
                if (chargingStrategyType != null && !CollectionUtils.isEmpty(chargingStrategy.getStrategyValue())) {
                    if (chargingStrategy.getStrategyValue().get(chargingStrategyType) != null) {
                        itemValue = chargingStrategy.getStrategyValue().get(chargingStrategyType).getVehicleChargingBatteryWarningValue();
                    }
                }
                if (itemValue != null) {
                    if (itemValue > batteryWarningValue) {
                        batteryWarningValue = itemValue;
                    }
                }
            }
        }
        //如果电池电量和电压为0则不判断
        if (vehicleInfo.getBatteryVoltage() != null && vehicleInfo.getBatteryVoltage() > 0) {
            //电量低于告警电量则告警电量过低  超过了清除小车的低电量告警
            if (vehicleInfo.getBattery() <= batteryWarningValue) {
                boolean isRecord = commonSiteMemory.checkAlert(AlertType.VEHICLE_ALERT, vehicleInfo.getVehicleCode(),
                        "", vehicleInfo.getVehicleType(), AlertErrorCode.LOW_BATTERY);
                if (!isRecord) {
                    rmsLogService.vehicleWarningNotification(siteId, null, vehicleInfo.getVehicleCode(),
                            vehicleInfo.getVehicleType(), vehicleInfo.getVehicleModel(),
                            "platform.errorNotification.title.vehicle.lowBattery",
                            "platform.errorNotification.detail.vehicle.lowBattery",
                            siteId, vehicleInfo.getVehicleCode(), batteryWarningValue);
                }
            } else {
                if (vehicleWorkStatusDTO != null && vehicleWorkStatusDTO.getAlertItemLevel() != null) {
                    AlertCenter batteryAlert = alertCenterService.deleteAlertCenterItem(AlertType.VEHICLE_ALERT,
                            vehicleInfo.getVehicleCode(), null, "", vehicleInfo.getVehicleType(), AlertErrorCode.LOW_BATTERY,commonSiteMemory);
                    if (batteryAlert != null) {
                        alertCenterRepository.save(batteryAlert);
                    }
                }
            }
            VehicleChargeService vehicleChargeService = adapterVehicleService.getVehicleChargeService(vehicleModel.getAdapterType(vehicle));
            //检查电池是否需要充电
            vehicleChargeService.checkBattery(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel(), siteId);
        }
    }

    private void handleVehicleBattery(Integer siteId, CommonSiteMemory commonSiteMemory) {
        String key = Util.createId(siteId, ThreadType.VEHICLE_BATTERY_CHECK);
        boolean lockFlag = ReentrantLockUtil.tryLock(key);
        if (lockFlag) {
            try {
                List<VehicleInfo> vehicleInfos = vehicleService.getVehicleSortBattery(siteId, true, true);
                for (VehicleInfo vehicleInfo : vehicleInfos) {
                    try {
                        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                        if (vehicleModel != null && vehicleModel.needCheckCharge()) {
                            handleVehicleBattery(siteId, commonSiteMemory, vehicleInfo, vehicle, vehicleModel,
                                    commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel()));
                        }
                    } catch (Exception e) {
                        rmsLogService.error(siteId, "处理小车[{}]电量信息异常:{}", vehicleInfo.getVehicleCode(), Util.getExceptionInfo(e));
                    }
                }
            } catch (Exception e) {
                rmsLogService.error(siteId, "检测小车电量异常:{}", Util.getExceptionInfo(e));
            } finally {
                ReentrantLockUtil.unLock(key);
            }
        }
    }
}
