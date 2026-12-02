package com.dao.traffic;

import com.dao.alert.AlertCenterService;
import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.common.lock.TemporaryLockCellValue;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.DaoPubCommonTopic;
import com.dao.device.adapter.DeviceAdapterDispatcher;
import com.dao.dto.adapter.vehicle.AdapterTaskStatus;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.ParamType;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.GeoModel;
import com.dao.entity.geometry.Position;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.lock.Point;
import com.dao.entity.lock.TFCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.mapc.arithmetic.NodePoint;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.matrixMap.entity.logic.ZoneType;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.model.path.LockPriority;
import com.dao.resource.service.StorageLockService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.station.StationService;
import com.dao.sysaction.PauseAction;
import com.dao.sysaction.SystemActionDispatcher;
import com.dao.task.TaskService;
import com.dao.task.entity.TaskProcess;
import com.dao.tasklog.LogLevel;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.cbs.CBSData;
import com.dao.traffic.cbs.model.CBSSolution;
import com.dao.traffic.cbs.model.NodePointDependency;
import com.dao.traffic.dto.LockNextConflictDTO;
import com.dao.traffic.dto.MarkPathLocationDTO;
import com.dao.traffic.dto.TrafficLockParam;
import com.dao.traffic.estop.EStopService;
import com.dao.traffic.estop.entity.EStop;
import com.dao.traffic.log.RunningLogService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.LockCellUtil;
import com.dao.util.Util;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleService;
import com.dao.vehicle.service.VehicleStatusService;
import com.dao.webhook.service.MessagePushDispatcher;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

@Slf4j
@Component
public class TrafficLockHandler implements TrafficLockStrategy{

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TrafficService trafficService;

    @Autowired
    private EStopService eStopService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TrafficTaskService trafficTaskService;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private RunningLogService runningLogService;

    @Autowired
    private TrafficAdapterDispatcher trafficAdapterDispatcher;

    @Autowired
    private TrafficGeometricService trafficGeometricService;

    @Autowired
    private AutoGiveWayService autoGiveWayService;

    @Autowired
    private AutoResolveConflictService autoResolveConflictService;

    @Autowired
    private SystemActionDispatcher systemActionDispatcher;

    @Autowired
    private DeviceAdapterDispatcher deviceAdapterDispatcher;

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private AlertCenterService alertCenterService;

    @Autowired
    private StationService stationService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @Autowired
    private MessagePushDispatcher messagePushDispatcher;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    @Autowired
    private StorageLockService storageLockService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    @Autowired
    private TaskService taskService;

    @Override
    public void doTrafficManagement(Integer siteId, Map<String, PathActionTask> pathActionTaskMap) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        // 没有任务的小车，位置不在原来位置上，需要重新更新位置
        updateLockForIdleVehicle(siteId, pathActionTaskMap, commonSiteMemory);

        if (null != pathActionTaskMap && !pathActionTaskMap.isEmpty()) {
            long start = System.currentTimeMillis();
            String key = "Site" + siteId;
            runningLogService.removeTrafficLockRunningLog(key, commonSiteMemory);

            // 紧急停止是否完成判断
            List<EStop> eStops = eStopService.getActiveEStops(siteId);
            Map<String, String> stopLockVehicles = new HashMap<>();
            List<String> stopLockCellIds = new ArrayList<>();
            if (CollectionUtils.isNotEmpty(eStops)) {
                List<EStop> safeEStops = new ArrayList<>();
                for (EStop eStop : eStops) {
                    boolean isAllAgvStopped = true;
                    stopLockCellIds.addAll(eStop.getEStopLocationIds());
                    Map<String, PathActionTask> intersectRobots = eStopService.getActiveEStopsVehicles(siteId, eStop,
                            pathActionTaskMap, commonSiteMemory);
                    if (null != intersectRobots) {
                        Iterator<Map.Entry<String, PathActionTask>> it = intersectRobots.entrySet().iterator();
                        while (it.hasNext()) {
                            Map.Entry<String, PathActionTask> entry = it.next();
                            // 如果小车进入急停区域标志为true，不需要停止锁格
                            if (null != commonSiteMemory && commonSiteMemory.getVehicleEStopFlag(entry.getKey())) {
                                continue;
                            }
                            stopLockVehicles.put(entry.getKey(), entry.getKey());
                            PathActionTask pathActionTask = entry.getValue();
                            if (null != pathActionTask && null != pathActionTask.getOrderNodes()) {
                                List<OrderNode> orderNodeList = pathActionTask.getOrderNodes();
                                if (null != pathActionTask.getEndIndex() && orderNodeList.size() > pathActionTask.getEndIndex()) {
                                    OrderNode endOrderNode = orderNodeList.get(pathActionTask.getEndIndex());
                                    if (!ActionState.FINISHED.equals(endOrderNode.getActionState())) {
                                        isAllAgvStopped = false;
                                    }
                                }
                            }
                        }
                        if (isAllAgvStopped) {
                            if (null != eStop && eStop.isActivated() && !eStop.isSendStopMsg()) {
                                eStop.setSendStopMsg(true);
                                eStop.setIsSafe(true);
                                rmsLogService.debug(siteId, "发送了急停状态改变通知{}", Util.GSON.toJson(eStop));
                                safeEStops.add(eStop);
                            }
                        }
                    } else {
                        if (null != eStop && eStop.isActivated() && !eStop.isSendStopMsg()) {
                            eStop.setSendStopMsg(true);
                            eStop.setIsSafe(true);
                            rmsLogService.debug(siteId, "发送了急停状态改变通知{}", Util.GSON.toJson(eStop));
                            safeEStops.add(eStop);
                        }
                    }
                }

                if (CollectionUtils.isNotEmpty(safeEStops)) {
                    eStopService.saveEStopList(safeEStops);
                    //转换为json 格式发送
                    messagePub.sendString(Util.GSON.toJson(safeEStops), DaoPubCommonTopic.EMERGENCY_STOP_CHANGE + Util.getMonitorPrefix(siteId));
                }
            }

//            // 地图上配置的载具旋转
//            List<Cell> rotateCells = mapService.getAllLoadRotateCell(siteId, mapService.getActiveMapBySite(siteId));
//            trafficGeometricService.forceAddCircle(pathActionTask, trafficLockParam);

            // 设置锁格需要的参数
            TrafficLockParam trafficLockParam = initTrafficLockParams(siteId, commonSiteMemory, stopLockCellIds);
            try{
//                for(GeometricSys3 geometricSys3 : GlobalMemory.geometricSysMap.values()){
//                    rmsLogService.trace(siteId,"当前逻辑区[{}]锁格内容:{}",geometricSys3.getAreaCode(),geometricSys3.getAllBriefCells());
//                }
            }catch (Exception e){
                e.printStackTrace();
            }

            // 统计时间
            long currentTimeMillis = System.currentTimeMillis();
            List<PathActionTask> sortedPathActionTasks = getCurrentPathActionTasks(siteId);
            long sortStartTime = System.currentTimeMillis();
            if (sortStartTime - currentTimeMillis >= 5) {
                rmsLogService.trace(siteId, "小车[{}]任务转List耗时[{}].", pathActionTaskMap.size(), sortStartTime - currentTimeMillis);
            }

            LockPriority lockPriority = CBSData.lockPriorityMap.get(siteId);
            if (lockPriority != null) {
                // lockPriority里面的priorityMap数据可能会被修改，所以需要深拷贝
                // 对lockPriority.getPriorityMap()进行深拷贝
                Map<String, Integer> deepCopyPriorityMap = new HashMap<>();
                deepCopyPriorityMap.putAll(lockPriority.getPriorityMap());
                // 根据优先级降序
                sortedPathActionTasks.sort(
                        (o1, o2) -> Integer.compare(TrafficLockHandler.getPriorityByPathActionTask(o2, deepCopyPriorityMap), TrafficLockHandler.getPriorityByPathActionTask(o1, deepCopyPriorityMap))
                );
            }
            long sortEndTime = System.currentTimeMillis();
            if (sortEndTime - sortStartTime >= 10) {
                rmsLogService.trace(siteId, "小车[{}]任务排序耗时[{}].", pathActionTaskMap.size(), sortEndTime - sortStartTime);
            }

            // 记录执行一轮锁格的时间
            long lockStartTime = System.currentTimeMillis();

            for (PathActionTask pathActionTask : sortedPathActionTasks) {

            }

            for (PathActionTask pathActionTask : sortedPathActionTasks) {
                if (pathActionTask == null) {
                    rmsLogService.error(siteId, "任务为Null, 不能执行锁格");
                    continue;
                }
                try {
                    List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                    if (CollectionUtils.isEmpty(orderNodes)) {
                        rmsLogService.error(siteId, "小车[{}]执行任务ID:[{}]的路径协议为空,任务不能执行锁格.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                        runningLogService.saveTrafficLockRunningLog(siteId, pathActionTask.getVehicleUniqueId(), LogLevel.ERROR, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_PATH_EMPTY,
                                Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId()), null);
                        continue;
                    }

                    String vehicleCode = pathActionTask.getVehicleCode();
                    String vehicleModel = pathActionTask.getVehicleModel();
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode, vehicleModel);

                    int orderNodesSize = orderNodes.size();
//                        long currentTimeMillis = System.currentTimeMillis();
                    unlockNode(pathActionTask, orderNodesSize, trafficLockParam, commonSiteMemory);
//                        rmsLogService.debug(siteId, "小车[{}]任务:[{}]解锁消耗时间[{}].", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), System.currentTimeMillis() - currentTimeMillis);

                    markTaskPathLocation(pathActionTask, orderNodesSize, trafficLockParam, commonSiteMemory);
//                        currentTimeMillis = System.currentTimeMillis();
                    taskStatusChange(pathActionTask, commonSiteMemory, trafficLockParam);
//                        rmsLogService.debug(siteId, "小车[{}]任务:[{}]状态变化消耗时间[{}].", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), System.currentTimeMillis() - currentTimeMillis);

                    boolean lockWhenCancelOrReload = continueLockPatWhenCancelAndReload(pathActionTask);
                    if (!TaskStatus.Executing.equals(pathActionTask.getTaskStatus()) && !lockWhenCancelOrReload) {
//                            rmsLogService.trace(siteId, "小车[{}]任务:[{}]状态[{}]不能执行锁格",
//                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), pathActionTask.getTaskStatus());
                        if (!TaskStatus.Finished.equals(pathActionTask.getTaskStatus())) {
                            runningLogService.saveTrafficLockRunningLog(siteId, pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_STATUS_MISMATCHING,
                                    Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), String.valueOf(pathActionTask.getTaskStatus())), null);
                        }
                        continue;
                    }

                    if (stopLockVehicles.containsKey(pathActionTask.getVehicleUniqueId())) {
                        rmsLogService.trace(siteId, "小车[{}]任务:[{}]停止锁格,急停区域启用.", pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                        runningLogService.saveTrafficLockRunningLog(siteId, pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_EMERGENCY_STOP,
                                Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId()), null);
                        continue;
                    }
                    VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
                    if (vehicleWorkStatusDTO == null) {
                        rmsLogService.trace(siteId, "小车[{}]任务:[{}]停止锁格因为小车无状态.", pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                        runningLogService.saveTrafficLockRunningLog(siteId, pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_VEHICLE_WORK_STATUS,
                                Arrays.asList(pathActionTask.getVehicleCode(), null), null);
                        continue;
                    }
                    if (VehicleStatus.Connecting.equals(vehicleWorkStatusDTO.getVehicleStatus()) && !lockWhenCancelOrReload) {
//                            rmsLogService.trace(siteId, "小车[{}]任务:[{}]停止锁格因为小车状态[{}].", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), "Connecting");
                        runningLogService.saveTrafficLockRunningLog(siteId, pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_VEHICLE_WORK_STATUS,
                                Arrays.asList(pathActionTask.getVehicleCode(), String.valueOf(vehicleWorkStatusDTO.getVehicleStatus())), null);
                        continue;
                    }
                    if (commonSiteMemory.getPauseTaskMap().contains(pathActionTask.getTaskId())) {
                        if (!TaskStatus.Pause.equals(pathActionTask.getTaskStatus())) {
                            pathActionTask.setTaskStatus(TaskStatus.Pause);
                        }
                        continue;
                    }

                    if (!StringUtils.isEmpty(pathActionTask.getCbsSolutionId())) { // 对下个点做校验
                        CBSSolution cbsSolution = CBSData.cbsSolutionMap.get(pathActionTask.getCbsSolutionId());
                        if (cbsSolution != null) {
                            // 校验下一个点(released为false)
                            OrderNode checkNode = null;
                            List<String> releasedAndNotFinishedNodeIds = new ArrayList<>();
                            for (OrderNode node : pathActionTask.getOrderNodes()) {
                                if (node.isReleased() && !ActionState.FINISHED.equals(node.getActionState())) {
                                    releasedAndNotFinishedNodeIds.add(node.getNodeId());
                                }
                                if (!node.isReleased()) {
                                    checkNode = node;
                                    break;
                                }
                            }

                            if (checkNode != null) {
                                if (releasedAndNotFinishedNodeIds.contains(checkNode.getNodeId())) {
                                    rmsLogService.trace(siteId, "小车[{}]任务:[{}]停止锁格因为节点[{}]和已经锁住的点位重复",
                                            pathActionTask.getVehicleCode(), pathActionTask.getTaskId() ,checkNode.getNodeId());
                                    runningLogService.saveTrafficLockRunningLog(siteId, pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_CBS_REPEATED_NODE,
                                            Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId() ,checkNode.getNodeId()), null);

                                    continue;
                                }

                                if (checkNode.getAdditional().containsKey("timeStep")) {
                                    String locationId = checkNode.getNodePosition().getLocationId();
                                    int timeStep = Integer.parseInt((String) checkNode.getAdditional().get("timeStep"));

                                    List<NodePointDependency> nodePointDependencies = cbsSolution.getDependencies().get(pathActionTask.getVehicleUniqueId());
                                    if (!CollectionUtils.isEmpty(nodePointDependencies)) {
                                        boolean isNeedWaitCBS = false;
                                        OrderNode findDependentOrderNode = null;

                                        for (NodePointDependency nodePointDependency : nodePointDependencies) {
                                            // 先查询，这个点有没有cbs依赖。
                                            NodePoint nodePoint = nodePointDependency.getNodePoint();
                                            boolean isSameLocation = org.apache.commons.lang3.StringUtils.equals(locationId, nodePoint.getNodeId());
                                            boolean isSameTimeStep = Objects.equals(nodePoint.getTime(), timeStep);

                                            if (isSameLocation && isSameTimeStep) {
                                                // 有cbs依赖的情况，查询依赖的那个点，有没有完成
                                                String dependentAgentId = nodePointDependency.getDependentAgentId();
                                                NodePoint dependentNodePoint = nodePointDependency.getDependentNodePoint();

                                                PathActionTask dependentPathActionTask = commonSiteMemory.getPathActionTaskMap().get(dependentAgentId);
                                                if (org.apache.commons.lang3.StringUtils.equals(cbsSolution.getSolutionID(), dependentPathActionTask.getCbsSolutionId())) { // 还是同一个solution的路径
                                                    for (OrderNode dependentOrderNode : dependentPathActionTask.getOrderNodes()) {
                                                        boolean isTimeStep = dependentOrderNode.getAdditional().containsKey("timeStep");
                                                        if (!isTimeStep) {
                                                            continue;
                                                        }
                                                        boolean isLocation = org.apache.commons.lang3.StringUtils.equals(dependentOrderNode.getNodePosition().getLocationId(), dependentNodePoint.getNodeId());
                                                        boolean isSameTimeStep2 = Integer.parseInt((String) dependentOrderNode.getAdditional().get("timeStep")) == dependentNodePoint.getTime();
                                                        if (isLocation && isSameTimeStep2) {
                                                            if (!ActionState.FINISHED.equals(dependentOrderNode.getActionState())) {
                                                                isNeedWaitCBS = true;
                                                                findDependentOrderNode = dependentOrderNode;
                                                            }
                                                            break;
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (isNeedWaitCBS) {
                                            rmsLogService.trace(siteId, "小车[{}]任务:[{}]停止锁格因为CBS依赖[{}].依赖的小车[{}],任务[{}],节点[{}]",
                                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), cbsSolution.getSolutionID()
                                                    ,findDependentOrderNode.getVehicleUniqueId(), findDependentOrderNode.getTaskId(), findDependentOrderNode.getNodeId());
                                            runningLogService.saveTrafficLockRunningLog(siteId, pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_CBS,
                                                    Arrays.asList(pathActionTask.getTaskId(), checkNode.getNodeId(),findDependentOrderNode.getVehicleUniqueId(), findDependentOrderNode.getNodeId()), null);

                                            continue;
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (lockPriority != null) {
                        for (OrderNode orderNode: orderNodes) {
                            if (!orderNode.isReleased()) {
                                orderNode.getAdditional().put("priority", lockPriority.getPriorityMap().get(pathActionTask.getVehicleUniqueId()));
                                break;
                            }
                        }
                    }


//                        currentTimeMillis = System.currentTimeMillis();
//                        rmsLogService.trace(siteId,"开始任务[{}]锁格,当前已有锁格内容[{}]!",pathActionTask.getTaskId(),Util.GSON.toJson(trafficGeometricService.getLockCellByvehicleCode(siteId,vehicleInfo.getAreaCode(),vehicleInfo.getId())));
                    boolean isLockUpdated = lockNodes(pathActionTask, vehicleInfo, orderNodesSize, trafficLockParam, pathActionTaskMap, commonSiteMemory);
//                        rmsLogService.debug(siteId, "小车[{}]任务:[{}]锁格消耗时间[{}].", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), System.currentTimeMillis() - currentTimeMillis);
//                        // 任务是执行状态，小车是空闲状态 再次下发任务，小车变为工作状态
//                        if (TaskStatus.Executing.equals(pathActionTask.getTaskStatus()) && (VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) || VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus()))) {
//                            if (null != pathActionTask.getStartIndex() && null != pathActionTask.getEndIndex()) {
//                                pathActionTask.setSendForLogin(true);
//                                Vehicle vehicle = GlobalMemory.vehicleMap.get(vehicleInfo.getId());
//                                VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
//                                VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(model.getAdapterType(vehicle));
//                                vehicleStatusService.goIntoVehicleStatusWorking(siteId, vehicleInfo.getVehicleCode(), vehicleModel);
//                            }
//                        }

                } catch (Exception e) {
                    rmsLogService.error(siteId, e, "锁格任务轮训抢锁出现异常:[{}]", Util.getExceptionInfo(e));
                    runningLogService.saveTrafficLockRunningLog(siteId, pathActionTask.getVehicleUniqueId(), LogLevel.ERROR, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_EXCEPTION,
                            Arrays.asList(Util.getExceptionInfo(e)), null);
                }
            }

            long lockEndTime = System.currentTimeMillis();
            if (lockEndTime - lockStartTime >= 100) {
                rmsLogService.trace(siteId, "小车[{}]辆，锁格耗时[{}].", pathActionTaskMap.size(), lockEndTime - lockStartTime);
            }

//            while (taskIterator.hasNext()) {
//                Map.Entry<String, PathActionTask> taskEntry = taskIterator.next();
//                try {
//                    if (null != taskEntry) {
//                        PathActionTask pathActionTask = taskEntry.getValue();
//                        if (null == pathActionTask) {
//                            rmsLogService.error(siteId, "小车[{}]任务为Null不能执行锁格", taskEntry.getKey());
//                            runningLogService.saveTrafficLockRunningLog(siteId, taskEntry.getKey(), LogLevel.ERROR, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_EMPTY,
//                                    Arrays.asList(String.valueOf(siteId)), null);
//                            continue;
//                        }
////                        rmsLogService.trace(siteId,"开始任务[{}]锁格流程!",pathActionTask.getTaskId());
//                        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
//                        if (CollectionUtils.isEmpty(orderNodes)) {
//                            rmsLogService.error(siteId, "小车[{}]执行任务ID:[{}]的路径协议为空,任务不能执行锁格.",
//                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
//                            runningLogService.saveTrafficLockRunningLog(siteId, taskEntry.getKey(), LogLevel.ERROR, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_PATH_EMPTY,
//                                    Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId()), null);
//                            continue;
//                        }
//
//                        String vehicleCode = pathActionTask.getVehicleCode();
//                        String vehicleModel = pathActionTask.getVehicleModel();
//                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode, vehicleModel);
//
//                        int orderNodesSize = orderNodes.size();
////                        long currentTimeMillis = System.currentTimeMillis();
//                        unlockNode(pathActionTask, orderNodesSize, trafficLockParam, commonSiteMemory);
////                        rmsLogService.debug(siteId, "小车[{}]任务:[{}]解锁消耗时间[{}].", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), System.currentTimeMillis() - currentTimeMillis);
//
////                        currentTimeMillis = System.currentTimeMillis();
//                        taskStatusChange(taskIterator, pathActionTask, commonSiteMemory, trafficLockParam);
////                        rmsLogService.debug(siteId, "小车[{}]任务:[{}]状态变化消耗时间[{}].", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), System.currentTimeMillis() - currentTimeMillis);
//
//                        boolean lockWhenCancelOrReload = continueLockPatWhenCancelAndReload(pathActionTask);
//                        if (!TaskStatus.Executing.equals(pathActionTask.getTaskStatus()) && !lockWhenCancelOrReload) {
////                            rmsLogService.trace(siteId, "小车[{}]任务:[{}]状态[{}]不能执行锁格",
////                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), pathActionTask.getTaskStatus());
//                            if (!TaskStatus.Finished.equals(pathActionTask.getTaskStatus())) {
//                                runningLogService.saveTrafficLockRunningLog(siteId, taskEntry.getKey(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_STATUS_MISMATCHING,
//                                        Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), String.valueOf(pathActionTask.getTaskStatus())), null);
//                            }
//                            continue;
//                        }
//
//                        if (stopLockVehicles.containsKey(pathActionTask.getVehicleUniqueId())) {
//                            rmsLogService.trace(siteId, "小车[{}]任务:[{}]停止锁格,急停区域启用.", pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
//                            runningLogService.saveTrafficLockRunningLog(siteId, taskEntry.getKey(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_EMERGENCY_STOP,
//                                    Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId()), null);
//                            continue;
//                        }
//                        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
//                        if (vehicleWorkStatusDTO == null) {
//                            rmsLogService.trace(siteId, "小车[{}]任务:[{}]停止锁格因为小车无状态.", pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
//                            runningLogService.saveTrafficLockRunningLog(siteId, taskEntry.getKey(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_VEHICLE_WORK_STATUS,
//                                    Arrays.asList(pathActionTask.getVehicleCode(), null), null);
//                            continue;
//                        }
//                        if (VehicleStatus.Connecting.equals(vehicleWorkStatusDTO.getVehicleStatus()) && !lockWhenCancelOrReload) {
////                            rmsLogService.trace(siteId, "小车[{}]任务:[{}]停止锁格因为小车状态[{}].", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), "Connecting");
//                            runningLogService.saveTrafficLockRunningLog(siteId, taskEntry.getKey(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_VEHICLE_WORK_STATUS,
//                                    Arrays.asList(pathActionTask.getVehicleCode(), String.valueOf(vehicleWorkStatusDTO.getVehicleStatus())), null);
//                            continue;
//                        }
//                        if (commonSiteMemory.getPauseTaskMap().contains(pathActionTask.getTaskId())){
//                            if(!TaskStatus.Pause.equals(pathActionTask.getTaskStatus())){
//                                pathActionTask.setTaskStatus(TaskStatus.Pause);
//                            }
//                            continue;
//                        }
//
////                        currentTimeMillis = System.currentTimeMillis();
////                        rmsLogService.trace(siteId,"开始任务[{}]锁格,当前已有锁格内容[{}]!",pathActionTask.getTaskId(),Util.GSON.toJson(trafficGeometricService.getLockCellByvehicleCode(siteId,vehicleInfo.getAreaCode(),vehicleInfo.getId())));
//                        boolean isLockUpdated = lockNodes(pathActionTask, vehicleInfo, orderNodesSize, trafficLockParam, pathActionTaskMap, commonSiteMemory);
////                        rmsLogService.debug(siteId, "小车[{}]任务:[{}]锁格消耗时间[{}].", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), System.currentTimeMillis() - currentTimeMillis);
////                        // 任务是执行状态，小车是空闲状态 再次下发任务，小车变为工作状态
////                        if (TaskStatus.Executing.equals(pathActionTask.getTaskStatus()) && (VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) || VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus()))) {
////                            if (null != pathActionTask.getStartIndex() && null != pathActionTask.getEndIndex()) {
////                                pathActionTask.setSendForLogin(true);
////                                Vehicle vehicle = GlobalMemory.vehicleMap.get(vehicleInfo.getId());
////                                VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
////                                VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(model.getAdapterType(vehicle));
////                                vehicleStatusService.goIntoVehicleStatusWorking(siteId, vehicleInfo.getVehicleCode(), vehicleModel);
////                            }
////                        }
//
//                    } else {
//                        runningLogService.saveTrafficLockRunningLog(siteId, taskEntry.getKey(), LogLevel.INFO, null, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_EMPTY,
//                                Arrays.asList(String.valueOf(siteId)), null);
//                    }
//                } catch (Exception e) {
//                    rmsLogService.error(siteId, e, "锁格任务轮训抢锁出现异常:[{}]", taskEntry.getKey(), taskEntry.getValue(), Util.getExceptionInfo(e));
//                    runningLogService.saveTrafficLockRunningLog(siteId, taskEntry.getKey(), LogLevel.ERROR, taskEntry.getValue(), MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_EXCEPTION,
//                            Arrays.asList(Util.getExceptionInfo(e)), null);
//                }
//            }
        } else {
            // 紧急停止
            List<EStop> eStops = eStopService.getActiveEStopsByType(siteId, null);
            if (CollectionUtils.isNotEmpty(eStops)) {
                List<EStop> safeEStops = new ArrayList<>();
                for (EStop eStop : eStops) {
                    if (null != eStop && eStop.isActivated() && !eStop.isSendStopMsg()) {
                        eStop.setSendStopMsg(true);
                        eStop.setIsSafe(true);
                        safeEStops.add(eStop);
                    }
                }
                if (CollectionUtils.isNotEmpty(safeEStops)) {
                    eStopService.saveEStopList(safeEStops);
                    //转换为json 格式发送
//                    wcsLogService.debug(siteId, "发送了急停状态改变通知{}", Util.GSON.toJson(safeEStops));
                    messagePub.sendString(Util.GSON.toJson(safeEStops), DaoPubCommonTopic.EMERGENCY_STOP_CHANGE + Util.getMonitorPrefix(siteId));
                }
            }
            String key = "Site" + siteId;
            runningLogService.saveTrafficLockRunningLog(siteId, key, LogLevel.INFO, null, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_EMPTY,
                    Arrays.asList(String.valueOf(siteId)), null);
        }
    }

    @Override
    public Boolean vehicleLogin(VehicleInfo vehicleInfo, VehicleModel vehicleModel) {
        if (null != vehicleInfo && null != vehicleModel) {
            if ("-1".equals(vehicleInfo.getVehicleCode())) {
                return false;
            }
            if(!vehicleInfo.isLoginNeedLock()){
                return true;
            }

            rmsLogService.debug(vehicleInfo.getSiteId(), "收到小车[{}]Login,当前位置[{}]逻辑区[{}]!", vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentLocationId(), vehicleInfo.getAreaCode());
            //检测小车是否存在锁格任务并且小车当前点在不在锁格范围内
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
            //登录时候看其他逻辑区有没有这个车的锁格，如果有需要删除其他逻辑区该车的锁格
            Layout layout = mapService.getCachedActiveMapBySiteId(vehicleInfo.getSiteId());
            if (null != layout && null != vehicleInfo.getAreaCode() && null != vehicleInfo.getCurrentMapId()) {
                Map<String, LogicMap> logicMaps = layout.getAreaList();
                if (null != logicMaps) {
                    for (Map.Entry<String, LogicMap> logicMapEntry : logicMaps.entrySet()) {
                        if (null != logicMapEntry) {
                            LogicMap logicMap = logicMapEntry.getValue();
                            if (null != logicMap) {
                                trafficGeometricService.initVehicleInLogics(vehicleInfo, logicMap.getAreaCode(), vehicleModel);
                                trafficGeometricService.removeVehicleLockInLogic(vehicleInfo.getSiteId(), logicMap.getAreaCode(), vehicleInfo.getId());
                            }
                        }
                    }
                    if (logicMaps.size() > 1) {
                        SysCell sysCell = layout.getSysCellMap().get(vehicleInfo.getCurrentLocationId());
                        if (null != sysCell.getElevatorCode() && !sysCell.getElevatorCode().isEmpty()) {
                            trafficGeometricService.initVehicleInLogics(vehicleInfo, sysCell.getElevatorCode(), vehicleModel);
                        }
                    }
                }
            }

            LockCell lockCell = trafficGeometricService.getVehicleCurrentLockCell(vehicleInfo.getSiteId(), vehicleInfo.getAreaCode(),
                    vehicleInfo.getCurrentNaviId(), vehicleInfo.getId());
            boolean lockStatus = true;
            if (null != lockCell) {
                trafficGeometricService.removeAllExceptCurrent(vehicleInfo.getSiteId(), vehicleInfo, vehicleInfo.getId(),
                        vehicleInfo.getCurrentNaviId(), false, commonSiteMemory);
            } else {
                lockStatus = trafficGeometricService.initVehicleInCurrentLogic(vehicleInfo, vehicleModel);
            }

            //小车在通道中登录，直接添加到通道占用车数量里
//            if (true && !tunnels.isEmpty() && null != vehicleInfo.getSiteId()) {
//                Integer cellId = vehicleInfo.getCurrentCellId();
//                Cell cell = matrixMap.getCellMap().get(String.valueOf(cellId));
//                if(cell != null){
//                    for (Tunnel tunnel : tunnels) {
//                        if (null != tunnel && null != tunnel.getLocationIds()) {
//                            if (tunnel.getLocationIds().contains(cell.getLocationId())) {
//                                autoResolveConflictService.addVehicleToTunnel(vehicleInfo.getId(), cellId,
//                                        tunnel.getCode(), commonSiteMemory.tunnelVehicleMap);
//                            } else {
//                                autoResolveConflictService.removeVehicleFromTunnel(vehicleInfo.getId(), tunnel.getCode(),
//                                        commonSiteMemory.tunnelVehicleMap);
//                            }
//                        }
//                    }
//                }
//            }

            messagePushDispatcher.pushVehicleMessage(vehicleInfo,null,null);
            GeometricSys3 geometricSys3 = trafficGeometricService.getGeometricSys(vehicleInfo.getSiteId(),vehicleInfo.getAreaCode());
            List<LockCell> lockCells = geometricSys3.getLockCellsByVehicleUniqueId(vehicleInfo.getId());
            messagePushDispatcher.pushVehicleLockCells(vehicleInfo.getSiteId(),lockCells);
            return lockStatus;
        } else {
            return false;
        }
    }

    @Override
    public Boolean removeVehicle(VehicleInfo vehicleInfo) {
        if (null != vehicleInfo) {
            //登录时候看其他逻辑区有没有这个车的锁格，如果有需要删除其他逻辑区该车的锁格
            Layout layout = mapService.getCachedActiveMapBySiteId(vehicleInfo.getSiteId());
            if (null != layout && null != vehicleInfo.getAreaCode() && layout.getAreaList() != null && layout.getAreaList().containsKey(vehicleInfo.getAreaCode())) {
                trafficGeometricService.removeVehicle(vehicleInfo.getSiteId(), vehicleInfo.getAreaCode(), vehicleInfo.getId());
            }
        }
        return true;
    }

    @Override
    public boolean resumeTask(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (taskId == null){
            PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskMap().get(vehicleUniqueId);
            if (pathActionTask != null){
                taskId = pathActionTask.getTaskId();
            }
        }
        if (null != commonSiteMemory && vehicleUniqueId != null && taskId != null) {
            Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
            if (null != pathActionTaskMap && pathActionTaskMap.containsKey(vehicleUniqueId)) {
                PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                if (null != pathActionTask) {
                    if (pathActionTask.getTaskId().equals(taskId)) {
                        pathActionTask.setTaskStatus(TaskStatus.Executing);
                        rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}]: Resume Task.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                        if (CollectionUtils.isNotEmpty(orderNodes)) {
                            int startIndex = (null == pathActionTask.getStartIndex() ? 0 : pathActionTask.getStartIndex());
                            int endIndex = (null == pathActionTask.getEndIndex() ? 0 : pathActionTask.getEndIndex());
                            if (orderNodes.size() > endIndex) {
                                for (int index = startIndex; index <= endIndex; index++) {
                                    OrderNode orderNode = orderNodes.get(index);
                                    if (null != orderNode && null != orderNode.getActions()) {
                                        for (VehicleAction vehicleAction : orderNode.getActions()) {
                                            if (null != vehicleAction && AdapterType.SYSTEM.equals(vehicleAction.getAdapterType())
                                                    && PauseAction.PAUSE_ACTION_CODE.equalsIgnoreCase(vehicleAction.getActionId())
                                                    && ActionState.RUNNING.equals(vehicleAction.getActionState())) {
                                                rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}],暂停结束",pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                                                vehicleAction.setActionState(ActionState.FINISHED);
                                                commonSiteMemoryService.deletePauseActionByVehicleUniqueId(vehicleAction.getVehicleUniqueId(),commonSiteMemory);
                                            }
                                        }
                                    }
                                }
                            }
                            return true;
                        } else {
                            return false;
                        }
                    } else {
                        return false;
                    }
                } else {
                    return true;
                }

            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    @Override
    public boolean cancelTask(Integer siteId, String vehicleUniqueId, String taskId, boolean isForce) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && vehicleUniqueId != null && taskId != null) {
            Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
            if (null != pathActionTaskMap && pathActionTaskMap.containsKey(vehicleUniqueId)) {
                PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                if (null != pathActionTask) {
                    if (pathActionTask.getTaskId().equals(taskId) && !TaskStatus.Cancel.equals(pathActionTask.getTaskStatus())
                            && !TaskStatus.Cancelling.equals(pathActionTask.getTaskStatus())
                            && !TaskStatus.Cancelled.equals(pathActionTask.getTaskStatus())) {
                        taskService.formatTaskLog(pathActionTask.getTaskId(),pathActionTask.getVehicleCode(),pathActionTask.getVehicleType(),pathActionTask.getVehicleModel(),pathActionTask.getSiteId(), TaskProcess.TRAFFIC_CANCELLING.toString(),TaskProcess.TRAFFIC_CANCELLING.getName(), TaskProcess.TRAFFIC_CANCELLING.getDesc(),null);
                        pathActionTask.setTaskStatus(TaskStatus.Cancel);
                        pathActionTask.setForce(isForce);
                        rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}]: 取消任务, 任务状态先变为Cancel.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                        return false;
                    } else {
                        return true;
                    }
                } else {
                    // 直接变为可用状态
                    goIntoIdleAfterCancel(siteId, vehicleUniqueId);
                    return true;
                }
            } else {
                // 直接变为可用状态
                goIntoIdleAfterCancel(siteId, vehicleUniqueId);
                return true;
            }
        } else {
            return true;
        }
    }

    @Override
    public boolean deleteTask(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && vehicleUniqueId != null && taskId != null) {
            Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
            if (null != pathActionTaskMap && pathActionTaskMap.containsKey(vehicleUniqueId)) {
                PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                if (null != pathActionTask) {
                    if (pathActionTask.getTaskId().equals(taskId) && TaskStatus.Finished.equals(pathActionTask.getTaskStatus())) {
                        pathActionTask.setTaskStatus(TaskStatus.Cancelled);
                        rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}]: 删除已经完成的任务,任务状态先变为Cancelled.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                        return true;
                    } else {
                        return false;
                    }
                } else {
                    return true;
                }
            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    @Override
    public boolean reExecuteTaskForLogin(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
        if(vehicle == null){
            return false;
        }
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
        if(vehicleModel == null){
            return false;
        }
        return trafficAdapterDispatcher.trafficLockInter(siteId,vehicleModel.getAdapterType(vehicle)).reExecuteTaskForLogin(siteId,vehicleUniqueId,taskId);
    }

    @Override
    public boolean goIntoIdleAfterCancel(Integer siteId, String vehicleUniqueId) {
        if (null != vehicleUniqueId) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
            if (null != vehicle) {
                if (null != commonSiteMemory) {
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                    if (null != vehicleModel) {
                        VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
                        vehicleStatusService.goIntoVehicleStatusIdle(siteId, vehicle.getVehicleCode(), vehicle.getVehicleModel());
                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicle.getVehicleCode(), vehicle.getVehicleModel());
                        if (null != vehicleInfo) {
                            // 清除所有锁系，保持当前锁格，删除改任务
//                            trafficGeometricService.removeAllExceptCurrent(siteId, vehicleInfo.getAreaCode(), vehicleUniqueId, vehicleInfo.getCurrentNaviId());
//                            trafficGeometricService.removeOtherLogic(siteId, vehicleInfo.getAreaCode(), vehicleUniqueId);
                        }
                    }
                }
            }
        }
        return true;
    }

    @Override
    public boolean lockNodes(PathActionTask pathActionTask, VehicleInfo vehicleInfo,int orderNodesSize, TrafficLockParam trafficLockParam, Map<String, PathActionTask> pathActionTaskMap, CommonSiteMemory commonSiteMemory) {
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(pathActionTask.getVehicleCode(),pathActionTask.getVehicleModel());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(pathActionTask.getVehicleModel());
        if(vehicleModel != null && vehicle != null){
            return trafficAdapterDispatcher.trafficLockInter(pathActionTask.getSiteId(),pathActionTask.getVehicleModel()).lockNodes(pathActionTask, vehicleInfo, orderNodesSize, trafficLockParam, pathActionTaskMap, commonSiteMemory);
        }
        return false;
    }

    @Override
    public void unlockNode(PathActionTask pathActionTask, int orderNodesSize, TrafficLockParam trafficLockParam, CommonSiteMemory commonSiteMemory) {
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(pathActionTask.getVehicleCode(),pathActionTask.getVehicleModel());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(pathActionTask.getVehicleModel());
        if(vehicleModel != null && vehicle != null){
            trafficAdapterDispatcher.trafficLockInter(pathActionTask.getSiteId(),vehicleModel.getAdapterType(vehicle)).unlockNode(pathActionTask, orderNodesSize, trafficLockParam, commonSiteMemory);
        }
    }

    @Override
    public boolean checkCanChangeTask(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && vehicleUniqueId != null && taskId != null) {
            TrafficStrategy trafficStrategy = commonSiteMemory.getCurrentTrafficStrategy();
            Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
            if (null != pathActionTaskMap && pathActionTaskMap.containsKey(vehicleUniqueId)) {
                PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel());
                if (null != pathActionTask && null != vehicleInfo) {
                    boolean checkChangeTask = trafficStrategy.isCheckChangeTask();
                    if (checkChangeTask) {
                        boolean canChangeTask = changeTaskValidate(pathActionTask, vehicleInfo, commonSiteMemory);
                        if (!canChangeTask) {
                            return false;
                        }
                    }

                    if (TaskStatus.ReExecuting.equals(pathActionTask.getTaskStatus())) {
                        taskService.formatTaskLog(pathActionTask.getTaskId(),pathActionTask.getVehicleCode(),pathActionTask.getVehicleType(),pathActionTask.getVehicleModel(),pathActionTask.getSiteId(), TaskProcess.TRAFFIC_CANCELLING.toString(),TaskProcess.TRAFFIC_CANCELLING.getName(), TaskProcess.TRAFFIC_CANCELLING.getDesc(),null);
                        pathActionTask.setTaskStatus(TaskStatus.ReLoad);
                        pathActionTask.setForce(true);
                        pathActionTask.setReExecuteTime(System.currentTimeMillis());
                        rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}]: 回休息区任务正在切换,取消任务,任务状态先变为Cancel.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                        return true;
                    }
                    if (pathActionTask.getTaskId().equals(taskId)) {
                        taskService.formatTaskLog(pathActionTask.getTaskId(),pathActionTask.getVehicleCode(),pathActionTask.getVehicleType(),pathActionTask.getVehicleModel(),pathActionTask.getSiteId(), TaskProcess.TRAFFIC_CANCELLING.toString(),TaskProcess.TRAFFIC_CANCELLING.getName(), TaskProcess.TRAFFIC_CANCELLING.getDesc(),null);
                        pathActionTask.setTaskStatus(TaskStatus.ReLoad);
                        pathActionTask.setForce(true);
                        pathActionTask.setReExecuteTime(System.currentTimeMillis());
                        rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}]: 回休息区任务正在切换,取消任务,任务状态先变为Cancel.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                        return false;
                    } else {
                        return true;
                    }
                } else {
                    return true;
                }

            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    @Override
    public void buildTaskLockCell(CommonSiteMemory commonSiteMemory,OrderNode orderNode, VehicleAction vehicleAction, Map<String,Object> params) {
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(orderNode.getVehicleUniqueId());
        if(vehicleInfo != null){
            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
            if(vehicleModel != null){
                Map<LockLevel, LockCell> lockCellMap = getActionLockCell(vehicleAction, vehicleModel, orderNode, commonSiteMemory);
                vehicleAction.setLockLevelMap(lockCellMap);
                if(lockCellMap != null){
                    orderNode.addTargetLockCells(lockCellMap);
                }
            }
        }
    }

    @Override
    public void buildTaskOrderLockCell(CommonSiteMemory commonSiteMemory, OrderNode lastOrderNode, OrderNode orderNode, VehicleModel vehicleModel, VehicleInfo vehicleInfo, Map<String,Object> params) {
        Map<LockLevel, LockCell> lockCellMap = orderNode.getOtherLevelLock();
        if (lockCellMap == null) {
            lockCellMap = new HashMap<>();
            Map<LockLevel, LockCell> targetLock = new HashMap<>();
            NodePosition nodePosition = orderNode.getNodePosition();
            if (lastOrderNode != null && lastOrderNode.getOtherLevelTargetLock() != null) {
                //使用上一个点的到点后锁
                Map<LockLevel, LockCell> lastLock = lastOrderNode.getOtherLevelTargetLock();
                for (Map.Entry<LockLevel, LockCell> lockCellEntry : lastLock.entrySet()) {
                    LockLevel lockLevel = lockCellEntry.getKey();
                    LockCell lockCell = lockCellEntry.getValue();
                    if (LockLevel.BODY.equals(lockLevel)) {
                        continue;
                    }
                    String clone = Util.GSON.toJson(lockCell);
                    LockCell lock = Util.GSON.fromJson(clone, LockCell.class);
                    lock.setNodeId(orderNode.getNodePosition().getNaviId());
                    lock.setLocationId(orderNode.getNodePosition().getLocationId());
                    lock.setBoxType(BoxType.Rectangle);

                    //工装
                    if (vehicleModel.getFixTureModel() != null
                            && vehicleModel.getFixTureModel().getGeoModel() != null && LockLevel.FROCK.equals(lockLevel)) {
                        GeoModel geoModel = vehicleModel.getFixTureModel().getGeoModel();
                        GeoModel lockModel = lock.getGeoModel();
                        Position position = lockModel.getPosition();
                        position.setX(nodePosition.getX().intValue() + geoModel.getPosition().getX());
                        position.setY(nodePosition.getY().intValue() + geoModel.getPosition().getY());
                        lockModel.setPosition(position);
                        lock.setGeoModel(lockModel);
                    }
                    //载具
                    if (!org.springframework.util.CollectionUtils.isEmpty(vehicleInfo.getContainers())) {
                        Container container = vehicleInfo.getContainers().get(0);
                        if (container != null) {
                            LockLevel level = LockLevel.CARGO;
                            if (level.equals(lockLevel)) {
                                GeoModel lockModel = lock.getGeoModel();
                                Position position = lockModel.getPosition();
                                position.setX(nodePosition.getX().intValue());
                                position.setY(nodePosition.getY().intValue());
                                lockModel.setPosition(position);
                                lock.setGeoModel(lockModel);
                            }
                        }
                    }
                    lockCellMap.put(lockLevel, lock);
                    targetLock.put(lockLevel, lock);
                }
            } else {
                if (vehicleModel.getFixTureModel() != null && vehicleModel.getFixTureModel().getGeoModel() != null) {
                    //小车有工装
                    GeoModel geoModel = vehicleModel.getFixTureModel().getGeoModel();
                    Position position = new Position();
                    position.setX(nodePosition.getX().intValue() + geoModel.getPosition().getX());
                    position.setY(nodePosition.getY().intValue() + geoModel.getPosition().getY());
                    LockCell lockCell = new LockCell(vehicleModel.getFixTureModel().getGeoModel().getDimension(), position, orderNode.getAngle());
                    lockCell.setUniqueId(orderNode.getVehicleUniqueId() + Constant.HYPHEN + vehicleModel.getFixTureModel().getCode());
                    lockCell.setVehicleUniqueId(vehicleInfo.getId());
                    lockCell.setBoxType(BoxType.Rectangle);
                    lockCell.setNodeId(orderNode.getNodePosition().getNaviId());
                    lockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                    lockCell.setLockLevel(LockLevel.FROCK);
                    lockCellMap.put(LockLevel.FROCK, lockCell);
                    targetLock.put(LockLevel.FROCK, lockCell);
                }

                if (!org.springframework.util.CollectionUtils.isEmpty(vehicleInfo.getContainers())) {
                    Container container = vehicleInfo.getContainers().get(0);
                    if (container != null && container.getLoadUniqueId() != null && Util.checkLoadIsTrue(container.getLoadUniqueId())) {
                        Load load = commonSiteMemory.getLoadById(container.getLoadUniqueId());
                        if(load != null){
                            Position position = new Position();
                            position.setX(nodePosition.getX().intValue());
                            position.setY(nodePosition.getY().intValue());
                            LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                            Dimension dimension = new Dimension();
                            if(loadSpecification != null){
                                dimension = loadSpecification.getDimension();
                            }
                            LockCell lockCell = new LockCell(dimension, position, container.getLoadAngle());
                            lockCell.setUniqueId(container.getLoadUniqueId());
                            lockCell.setBoxType(BoxType.Rectangle);
                            lockCell.setNodeId(orderNode.getNodePosition().getNaviId());
                            lockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                            lockCell.setVehicleUniqueId(vehicleInfo.getId());
                            LockLevel lockLevel = LockLevel.CARGO;
                            lockCell.setLockLevel(lockLevel);
                            lockCellMap.put(lockLevel, lockCell);
                            targetLock.put(lockLevel, lockCell);
                        }
                    }
                }
            }

            orderNode.setOtherLevelLock(lockCellMap);
            orderNode.setOtherLevelTargetLock(targetLock);
        }
    }

    @Override
    public List<TFCell> getLockCellsByUniqueIds(Integer siteId, TrafficLockDTO trafficLockDTO) {
        List<LockCell> lockedCells = new ArrayList<>();
        String areaCode = trafficLockDTO.getAreaCode();
        List<String> uniqueIds = trafficLockDTO.getUniqueIds();
        String locationId = trafficLockDTO.getLocationId();
        try {
            if (uniqueIds != null) {
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                for (String uniqueId : uniqueIds) {
                    if (null == areaCode) {
                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(uniqueId);
                        areaCode = vehicleInfo.getAreaCode();
                    }
                    GeometricSys3 geometricSys3 = trafficGeometricService.getGeometricSys(siteId, areaCode);
                    List<LockCell> vehicleLockedCells = geometricSys3.getLockCellsByVehicleUniqueId(uniqueId);
                    if (CollectionUtils.isNotEmpty(vehicleLockedCells)) {
                        lockedCells.addAll(vehicleLockedCells);
                    }
                    if(null != commonSiteMemory.nextLockCell){
                        Map<String,List<LockCell>> nextCellMap = commonSiteMemory.nextLockCell.get(uniqueId);
                        if(nextCellMap != null){
                            List<LockCell> nextCells = nextCellMap.get(areaCode);
                            if(!CollectionUtils.isEmpty(nextCells)){
                                for(LockCell lockCell : nextCells){
                                    lockCell.setNextLock(true);
                                    lockedCells.add(lockCell);
                                }
                            }
                        }

                    }
                }
            }else if(!StringUtils.isEmpty(locationId)){
                if(areaCode != null){
                    GeometricSys3 geometricSys3 = trafficGeometricService.getGeometricSys(siteId, areaCode);
                    lockedCells.addAll(geometricSys3.getAllLockedCells());
                }
            }else{
                if(areaCode != null){
                    GeometricSys3 geometricSys3 = trafficGeometricService.getGeometricSys(siteId, areaCode);
                    lockedCells.addAll(geometricSys3.getAllLockedCells().stream().filter(lockCell -> locationId.equals(lockCell.getLocationId())).collect(Collectors.toList()));
                }
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询锁格出现异常[]!", Util.getExceptionInfo(e));
        }
        List<TFCell> tfCells = new ArrayList<>();
        if(!CollectionUtils.isEmpty(lockedCells)){
            for(LockCell lockCell : lockedCells){
                GeoModel geoModel = lockCell.getGeoModel();
                Dimension lockDimension = geoModel.getDimension();
                Dimension dimension = null;
                if(BoxType.Circle.equals(lockCell.getBoxType()) || BoxType.GOTO_ROTATING.equals(lockCell.getBoxType())){
                    dimension = new Dimension();
                    dimension.setRadius(lockDimension.getRadius());
                }else{
                    dimension = lockDimension;
                }
                TFCell tfCell = LockCellUtil.buildPoints(geoModel.getPosition().getX(), geoModel.getPosition().getY(), dimension,(int)lockCell.getGeoModel().getAngle());
                if(tfCell != null){
                    tfCell.setTaskId(lockCell.getTaskId());
                    tfCell.setVehicleId(lockCell.getVehicleUniqueId());
                    tfCell.setOneNode(new Point(geoModel.getPosition().getX(),geoModel.getPosition().getY()));
                    if(lockCell.getNextLock() != null && lockCell.getNextLock()){
                        tfCell.setLocked(false);
                    }
                    tfCell.setAngle((int)lockCell.getGeoModel().getAngle());
                    tfCell.setDimension(lockCell.getGeoModel().getDimension());
                    tfCell.setUniqueId(lockCell.getLocationId()+Constant.HYPHEN+lockCell.getLockLevel().toString()+Constant.HYPHEN+lockCell.getBoxType().toString()+lockCell.getGeoModel().getAngle());
                    tfCells.add(tfCell);
                }
            }
        }
        return tfCells;
    }

    private void updateLockForIdleVehicle(Integer siteId, Map<String, PathActionTask> pathActionTaskMap, CommonSiteMemory commonSiteMemory) {
        try {
            boolean activeLockEdge = formTemplateService.getParamValue(siteId, "All", "activeLockEdge", true);
            Map<String,VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
            Iterator<String> vehicleIter = vehicleInfoMap.keySet().iterator();
            while (vehicleIter.hasNext()){
                String vehicleUniqueId = vehicleIter.next();
                try {
                    if (null != vehicleUniqueId) {
                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                        targetLocationLockService.unlockTargetCellPerVehicle(vehicleInfo);
                        if (vehicleInfo != null && vehicleInfo.getSiteId().equals(siteId) && !"-1".equals(vehicleInfo.getVehicleCode())) {
                            if (!vehicleInfo.isLoginNeedLock()) {
                                continue;
                            }
                            List<LockCell> lockCellList = trafficGeometricService.getLockCellByVehicleUniqueId(siteId, vehicleInfo.getAreaCode(), vehicleUniqueId);
                            String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                            if ((null == taskId || taskId.isEmpty()) && !pathActionTaskMap.containsKey(vehicleUniqueId)) {
                                boolean isCurrentLocked = false;
                                boolean hasDummyLocked = false;
                                if (CollectionUtils.isNotEmpty(lockCellList)) {
                                    Iterator<LockCell> lockCellIterator = lockCellList.iterator();
                                    while (lockCellIterator.hasNext()) {
                                        LockCell lockCell = lockCellIterator.next();
                                        if (null != lockCell && null != lockCell.getLocationId()) {
                                            if (!lockCell.getLocationId().equals(vehicleInfo.getCurrentLocationId())) {
                                                hasDummyLocked = true;
                                            } else {
                                                if (lockCell.getGeoModel().getAngle() != Float.valueOf(vehicleInfo.getDirection()).floatValue()) {
                                                    hasDummyLocked = true;
                                                } else {
                                                    isCurrentLocked = true;
                                                }
                                            }
                                        }
                                    }
                                }
                                if (hasDummyLocked) {
                                    rmsLogService.trace(siteId,"逻辑区[{}]小车[{}]当前位置[{}],删除其他位置锁格removeAllExceptCurrent", vehicleInfo.getAreaCode(),
                                            vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());
                                    trafficGeometricService.removeOtherLogic(siteId, vehicleInfo.getAreaCode(), vehicleUniqueId);
                                    trafficGeometricService.removeAllExceptCurrent(siteId, vehicleInfo, vehicleUniqueId, vehicleInfo.getCurrentNaviId(), activeLockEdge, commonSiteMemory);
                                }
                                if (!isCurrentLocked) {
                                    trafficGeometricService.removeOtherLogic(siteId, vehicleInfo.getAreaCode(), vehicleUniqueId);
                                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                                    if(vehicleModel != null){
                                        trafficGeometricService.initVehicleInCurrentLogic(vehicleInfo, vehicleModel);
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    rmsLogService.error(siteId, "锁格中没有任务的小车[{}]重新锁住当前位置:[{}]", vehicleUniqueId, Util.getExceptionInfo(e));
                }
            }
        } catch (Exception exception) {
            rmsLogService.error(siteId, "锁格中没有任务的小车重新锁住当前位置:[{}]", Util.getExceptionInfo(exception));
        }
    }

    private void taskStatusChange(PathActionTask pathActionTask,
                                  CommonSiteMemory commonSiteMemory, TrafficLockParam trafficLockParam) {

        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel());
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(pathActionTask.getVehicleCode(),pathActionTask.getVehicleModel());
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(pathActionTask.getVehicleModel());
        switch (pathActionTask.getTaskStatus()) {
            case New:
                if (null != pathActionTask.getStartIndex() && null != pathActionTask.getEndIndex() && pathActionTask.getStartIndex().intValue() > pathActionTask.getEndIndex().intValue()) {
                    pathActionTask.setStartIndex(null);
                    pathActionTask.setStartActionIndex(null);
                }
                pathActionTask.setTaskStatus(TaskStatus.Executing);
                if (null != pathActionTask && CollectionUtils.isNotEmpty(pathActionTask.getOrderNodes())) {
                    trafficGeometricService.forceAddCircle(pathActionTask, trafficLockParam);
                    OrderNode orderNode = pathActionTask.getOrderNodes().get(0);
                    if (null == orderNode.getCellEventAction() || !orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
                        if (pathActionTask.getOrderNodes().size() > 1) {
                            OrderNode secondOrderNode = pathActionTask.getOrderNodes().get(1);
                            if (null == secondOrderNode.getCellEventAction() || !secondOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
                                autoResolveConflictService.clearVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
                            }
                        }
                    }
                    //不旋转不需要圆形锁格
                    if (null != vehicleInfo && null != orderNode && (null == orderNode.getOtherLevelTargetLock() || !orderNode.getOtherLevelTargetLock().containsKey(LockLevel.BODY))) {
                        List<LockCell> lockCells = trafficGeometricService.getOrderNodeLockCells(vehicleInfo.getSiteId(), vehicleInfo.getAreaCode(), orderNode.getNodePosition().getLocationId());
                        if (CollectionUtils.isNotEmpty(lockCells) && lockCells.size() > 1) {
                            String uniqueId = null;
                            String bodyUniqueId = null;
                            for (LockCell lockCell : lockCells) {
                                if (vehicleInfo.getId().equals(lockCell.getVehicleUniqueId()) && LockLevel.BODY.equals(lockCell.getLockLevel())) {
                                    if (null != lockCell && BoxType.Circle.equals(lockCell.getBoxType())) {
                                        uniqueId = lockCell.getUniqueId();
                                    } else {
                                        bodyUniqueId = lockCell.getUniqueId();;
                                    }
                                }
                            }
                            if (null != uniqueId && null != bodyUniqueId) {
                                trafficGeometricService.removeBoxByUniqueId(vehicleInfo.getSiteId(), vehicleInfo.getAreaCode(), uniqueId);
                            }
                        }
                    }
                }
                break;
            case ReExecuting:
                if (null != vehicleInfo) {
                    // 清除所有锁系，保持当前锁格，删除改任务
                    rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务ReExecuting状态removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
                            vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());
                    trafficGeometricService.removeAllExceptCurrent(pathActionTask.getSiteId(), vehicleInfo, pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentNaviId(), false, commonSiteMemory);
                    trafficGeometricService.removeOtherLogic(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), pathActionTask.getVehicleUniqueId());
                }
                break;
            case ReLoad:

                try {
                    boolean canChangeTask = canChangeTask(pathActionTask, trafficLockParam, vehicleInfo);
                    // 可以切换任务的条件
//                    boolean canChangeTask = changeTaskValidate(pathActionTask, vehicleInfo, commonSiteMemory);
//                    canChangeTask = true;
//                    // 2. 下一个点是通道，沿途的能接
//
//                    // 3. 下一个点是通道，没有其他车标记到当前点和下一个点
//
//                    //
                    if (canChangeTask) {
                        trafficAdapterDispatcher.cancelTask(commonSiteMemory, pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel(), pathActionTask.getTaskStepId(), pathActionTask.isForce());
//                        autoResolveConflictService.clearVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
                        pathActionTask.setTaskStatus(TaskStatus.Cancelling);
                        pathActionTask.setReExecuteTime(System.currentTimeMillis());
                        pathActionTask.setUpdateTime(LocalDateTime.now());
                        rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]执行任务ID[{}]: 取消任务,任务状态Reload先变为Cancelling.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                    }
//                    } else {
//                        pathActionTask.setReExecuteTime(System.currentTimeMillis());
//                        pathActionTask.setTaskStatus(TaskStatus.Executing);
//                    }
                } catch (Exception exception) {
                    rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]调用适配器的取消任务异常[{}]",
                            pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), Util.getExceptionInfo(exception));
                }
                break;
            case Cancel:
                // TODO 发送取消消息给Dispatcher
                try {
                    boolean canChangeTask = canChangeTask(pathActionTask, trafficLockParam, vehicleInfo);
                    if (canChangeTask) {
                        trafficAdapterDispatcher.cancelTask(commonSiteMemory, pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel(), pathActionTask.getTaskStepId(), pathActionTask.isForce());
                        pathActionTask.setTaskStatus(TaskStatus.Cancelling);
                        pathActionTask.setReExecuteTime(System.currentTimeMillis());
                        pathActionTask.setUpdateTime(LocalDateTime.now());
                        rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]执行任务ID[{}]: 调用适配器的取消任务,任务状态Cancel先变为Cancelling.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                    }
                } catch (Exception exception) {
                    rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]调用适配器的取消任务异常[{}]",
                            pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), Util.getExceptionInfo(exception));
                }
                break;
            case Cancelling:
                try {
                    if (System.currentTimeMillis() - pathActionTask.getEndTime() > 60000) {
                        trafficAdapterDispatcher.cancelTask(commonSiteMemory, pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel(), pathActionTask.getTaskStepId(), pathActionTask.isForce());
                        pathActionTask.setEndTime(System.currentTimeMillis());
                        rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]: 调用适配器的取消任务,当前任务状态为Cancelling.",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                    }
                } catch (Exception exception) {
                    rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]调用适配器的取消任务异常[{}]",
                            pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), Util.getExceptionInfo(exception));
                }
                //如果小车离线了则直接回复取消成功
                boolean canCancel = false;
                if(null == pathActionTask.getEndIndex() || pathActionTask.getEndIndex().intValue() <=0 || null == pathActionTask.getOrderUpdateId()
                        || pathActionTask.getOrderUpdateId().intValue() < 1){
                    canCancel = true;
                }
                AdapterTaskStatus adapterTaskStatus = null;
                if(vehicleInfo != null){
                    adapterTaskStatus = vehicleInfo.getAdapterTaskStatus();
                }
                rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]: 调用适配器的是否有任务[{}].",
                        pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), adapterTaskStatus);
                if (null == vehicleWorkStatusDTO || VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) || VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())
                        || null == vehicleInfo || null == vehicle || (vehicle.getMaintain() != null && vehicle.getMaintain() && pathActionTask.isForce())
                        || OnlineStatus.OFFLINE.equals(vehicleWorkStatusDTO.getOnlineStatus())
                        || AdapterTaskStatus.NoTask.equals(vehicleInfo.getAdapterTaskStatus())) {
//                if (AdapterTaskStatus.NoTask.equals(vehicleInfo.getAdapterTaskStatus()) ) {
                    pathActionTask.setTaskStatus(TaskStatus.Cancelled);
                    rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]: 取消任务,任务状态先变为Cancelled.",
                            pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                    GlobalMemory.vertx.executeBlocking(f->{
                        taskService.formatTaskLog(pathActionTask.getTaskId(),pathActionTask.getVehicleCode(),pathActionTask.getVehicleType(),pathActionTask.getVehicleModel(),pathActionTask.getSiteId(), TaskProcess.TRAFFIC_CANCELLED.toString(),TaskProcess.TRAFFIC_CANCELLED.getName(), TaskProcess.TRAFFIC_CANCELLED.getDesc(),null);
                    },false);
                }

                //Vehicle vehicle  = GlobalMemory.vehicleMap.get(vehicleUniqueId);
                break;
            case Cancelled:
                // 清除所有锁系，保持当前锁格，删除改任务
                if(vehicleInfo != null){
                    rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务Cancelled状态removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
                            vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());
                    trafficGeometricService.removeAllExceptCurrent(pathActionTask.getSiteId(), vehicleInfo, pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentNaviId(), trafficLockParam.isActiveLockEdge(), commonSiteMemory);
                    trafficGeometricService.removeOtherLogic(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), pathActionTask.getVehicleUniqueId());
                    trafficGeometricService.forceUnlockElevator(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentLocationId());
                    commonSiteMemoryService.unlockTaskDevice(null,null,pathActionTask.getTaskId(),commonSiteMemory);
                }
                autoResolveConflictService.clearVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
                runningLogService.removeTrafficLockRunningLog(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
                commonSiteMemory.getPathActionTaskMap().remove(Util.createId(pathActionTask.getSiteId(), pathActionTask.getVehicleModel(), pathActionTask.getVehicleCode()));
                commonSiteMemory.nextLockCell.remove(pathActionTask.getVehicleUniqueId());
                pathActionTask.setUpdateTime(LocalDateTime.now());
                pathActionTask.setEndTime(System.currentTimeMillis());
                trafficTaskService.taskCancel(pathActionTask);
                break;
            case Charging:
                break;
            case Pause:
//                pathActionTask.setTaskStatus(TaskStatus.Pause);
//                pathActionTask.setEndTime(System.currentTimeMillis());
//                sendCurrentCellEevnt(pathActionTask, pathActionTask.getPathActions(), rcsTaskStatusDTO.getPathIndex(), rcsTaskStatusDTO);
                break;
            case Finished:
                // 清除所有锁系，保持当前锁格，删除改任务，通知任务完成事件
                // 当前点暂停，消息通知等事件处理
                // 删除这个任务
                // 通知任务完成事件
                //trafficService.sendEventMsg(pathActionTask, EventType.VEHICLE_EVENT_END, null);
                autoResolveConflictService.clearVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
                if (null != vehicleInfo) {
                    // 清除所有锁系，保持当前锁格，删除改任务
                    rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务Finished状态removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
                            vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());
                    trafficGeometricService.removeAllExceptCurrent(pathActionTask.getSiteId(), vehicleInfo, pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentNaviId(), trafficLockParam.isActiveLockEdge(), commonSiteMemory);
                    trafficGeometricService.removeOtherLogic(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), pathActionTask.getVehicleUniqueId());
                    trafficGeometricService.forceUnlockElevator(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentLocationId());
                    commonSiteMemoryService.unlockTaskDevice(null,null,pathActionTask.getTaskId(),commonSiteMemory);
                }
                runningLogService.removeTrafficLockRunningLog(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
                commonSiteMemory.getPathActionTaskMap().remove(Util.createId(pathActionTask.getSiteId(), pathActionTask.getVehicleModel(), pathActionTask.getVehicleCode()));
                commonSiteMemory.nextLockCell.remove(pathActionTask.getVehicleUniqueId());
                rmsLogService.info(pathActionTask.getSiteId(), "锁格任务[{}]已结束,清除内存数据!", pathActionTask.getTaskId());
                GlobalMemory.vertx.executeBlocking(f->{
                    List<Object> arguments = new ArrayList<>();
                    arguments.add(pathActionTask.getStep());
                    arguments.add(pathActionTask.getCustomCode());
                    taskService.formatTaskLog(pathActionTask.getTaskId(),pathActionTask.getVehicleCode(),pathActionTask.getVehicleType(),pathActionTask.getVehicleModel(),pathActionTask.getSiteId(), TaskProcess.TRAFFIC_FINISHED.toString(),TaskProcess.TRAFFIC_FINISHED.getName(), TaskProcess.TRAFFIC_FINISHED.getDesc(),arguments);
                },false);
                pathActionTask.setTaskStatus(TaskStatus.Finished);
                pathActionTask.setUpdateTime(LocalDateTime.now());
                pathActionTask.setEndTime(System.currentTimeMillis());
                trafficTaskService.taskFinish(pathActionTask);
                break;
            default:
                // 什么都不用处理
                break;
        }
    }

    public boolean canChangeTask(PathActionTask pathActionTask, TrafficLockParam trafficLockParam, VehicleInfo vehicleInfo) {
        boolean canChangeTask = true;
        try {
            if (trafficLockParam.isChangeTaskWaitLock()) {
                canChangeTask = false;
                if (null == pathActionTask.getEndIndex()) {
                    canChangeTask = true;
                } else {
                    if (null != pathActionTask.getOrderNodes() && CollectionUtils.isNotEmpty(pathActionTask.getOrderNodes())) {
                        boolean noparking = false;
                        boolean tunnel = false;
                        boolean pause = false;
                        if (null != pathActionTask.getStartIndex() && null != pathActionTask.getEndIndex() && null != vehicleInfo) {
                            boolean inPath = false;
                            for (int index = pathActionTask.getStartIndex(); index <= pathActionTask.getEndIndex(); index ++) {
                                OrderNode orderNode = pathActionTask.getOrderNodes().get(index);
                                if (null != orderNode && null != orderNode.getNodePosition()) {
                                    if (orderNode.getNodePosition().getLocationId().equalsIgnoreCase(vehicleInfo.getCurrentLocationId())) {
                                        inPath = true;
                                        if(!CollectionUtils.isEmpty(orderNode.getActions())){
                                            for(VehicleAction vehicleAction : orderNode.getActions()){
                                                if(vehicleAction.getActionId().contains(PauseAction.PAUSE_ACTION_CODE) && !ActionState.FINISHED.equals(vehicleAction.getActionState())){
                                                    pause = true;
                                                    break;
                                                }
                                            }
                                        }
                                    }
                                    if (orderNode.getCellEventAction().containsKey(ActionType.NoParking.toString())) {
                                        noparking = true;
                                    }
                                    if (orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
                                        tunnel = true;
                                    }
                                }
                            }
                            if (!inPath) {
                                return true;
                            }
                        }
                        if (pathActionTask.getOrderNodes().size() > pathActionTask.getEndIndex().intValue()) {
                            OrderNode orderNode = pathActionTask.getOrderNodes().get(pathActionTask.getEndIndex());
                            if (null != orderNode && ActionState.FINISHED.equals(orderNode.getActionState())) {
                                if (orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
                                    canChangeTask = false;
                                } else {
                                    canChangeTask = true;
                                }
                            }
                        }
                        if (noparking) {
                            canChangeTask = false;
                        }
                        if (!noparking && !tunnel) {
                            canChangeTask = true;
                        }
                        if (pause) {
                            canChangeTask = true;
                        }
                    }
                }
                if (null == vehicleInfo || null == vehicleInfo.getAdapterTaskStatus() || AdapterTaskStatus.NoTask.equals(vehicleInfo.getAdapterTaskStatus())) {
                    canChangeTask = true;
                }
            }else{
                //看下小车当前是否处在暂停点上
                if(CollectionUtils.isEmpty(pathActionTask.getOrderNodes())){
                    canChangeTask = true;
                }else{
                    Integer startIndex = pathActionTask.getStartIndex();
                    if(startIndex == null){
                        startIndex = 0;
                    }
                    Integer endIndex = pathActionTask.getEndIndex();
                    if(endIndex == null){
                        endIndex = 0;
                    }
                    for(int i = startIndex;i <= endIndex;i++){
                        if(i < pathActionTask.getOrderNodes().size()){
                            OrderNode orderNode = pathActionTask.getOrderNodes().get(i);
                            if(orderNode.getNodePosition().getLocationId().equals(vehicleInfo.getCurrentLocationId())){

                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            rmsLogService.error(pathActionTask.getSiteId(), e, "任务[{}]判断是否能取消任务出现异常[{}]!", pathActionTask.getTaskId(), Util.getExceptionInfo(e));
        }

        return canChangeTask;
    }

    private boolean continueLockPatWhenCancelAndReload(PathActionTask pathActionTask) {
        boolean continueLock = false;
        try {
            if (TaskStatus.Cancel.equals(pathActionTask.getTaskStatus()) || TaskStatus.ReLoad.equals(pathActionTask.getTaskStatus())) {
                if (null == pathActionTask.getEndIndex()) {
                    continueLock = false;
                } else {
                    if (null != pathActionTask.getOrderNodes() && CollectionUtils.isNotEmpty(pathActionTask.getOrderNodes())) {
                        OrderNode orderNode = pathActionTask.getOrderNodes().get(pathActionTask.getEndIndex());
                        if (orderNode.getCellEventAction().containsKey(ActionType.NoParking.toString()) || orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
                            continueLock = true;
                            rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]执行任务ID:[{}]的任务状态[{}], 锁格最后一个点位[{}]是通道或者不可逗留需要继续锁格",
                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), pathActionTask.getTaskStatus(), orderNode.getNodePosition().getLocationId());
                        }
                    }
                }
            }
        } catch (Exception e) {
            rmsLogService.error(pathActionTask.getSiteId(), e, "任务[{}]判断是否能取消任务出现异常[{}]!", pathActionTask.getTaskId(), Util.getExceptionInfo(e));
        }

        return continueLock;
    }

    /**
     * 设置锁格需要的参数
     *
     * @param siteId
     * @param commonSiteMemory
     * @Return TrafficLockParam
     */
    public TrafficLockParam initTrafficLockParams(Integer siteId, CommonSiteMemory commonSiteMemory, List<String> stopLockLocationIds) {
        TrafficStrategy trafficStrategy = commonSiteMemory.getCurrentTrafficStrategy();
        TrafficLockParam trafficLockParam = new TrafficLockParam();
        Map<String, LockNextConflictDTO> lockNextConflictVehicleMap = new NullSafeConcurrentMap<>();
        Map<String, TemporaryLockCellValue> tempLockCellIds = commonSiteMemory.getTemporaryLockCellValueMap();
        Map<String, LockCell> targetLockedCells = commonSiteMemory.getAllVehicleCellValue();
        Map<String, LockStoreCellValue> storeCellLockeMap = storageLockService.getLoadStoreCellLocks(commonSiteMemory.getSiteId());
        trafficLockParam.setLockNextConflictVehicleMap(lockNextConflictVehicleMap);
        trafficLockParam.setTempLockLocationIds(tempLockCellIds);
        trafficLockParam.setTargetLockedLocations(targetLockedCells);
        trafficLockParam.setStoreLocationLockeMap(storeCellLockeMap);
        trafficLockParam.setLAreaList(commonSiteMemory.getLAreaMap().values().stream().filter(area->area != null && ZoneType.TrafficLock.equals(area.getAreaMode())
                && area.getAreaLocationIds() != null).collect(Collectors.toList()));
        trafficLockParam.setCheckConflictWithCircle(trafficStrategy.getCheckConflictWithCircle());
        trafficLockParam.setNoChangeTimeout(trafficStrategy.getNoChangeTimeout());
        trafficLockParam.setMaxLockDistance(trafficStrategy.getMaxLockDistance());
        trafficLockParam.setEStopDistance(trafficStrategy.getEStopDistance());
        trafficLockParam.setActiveGiveWayLock(trafficStrategy.isActiveGiveWayLock());
        trafficLockParam.setActiveLockEdge(trafficStrategy.isActiveLockEdge());
        trafficLockParam.setVehicleWidthOffset(trafficStrategy.getVehicleWidthOffset() * 2);
        trafficLockParam.setDriveAway(trafficStrategy.isDriveAway());
        trafficLockParam.setChangeTaskWaitLock(trafficStrategy.isChangeTaskWaitLock());
        trafficLockParam.setCanReExecuteInTunnel(trafficStrategy.isCanReExecuteInTunnel());
        trafficLockParam.setCanReExecute(trafficStrategy.isCanReExecute());

        if(CollectionUtils.isNotEmpty(stopLockLocationIds)){
            Map<String,String> map = new HashMap<>();
            for (String stopLockLocationId : stopLockLocationIds){
                map.put(stopLockLocationId,  stopLockLocationId);
            }
            trafficLockParam.setEStopLocationIdMap(map);
        }
        boolean crossLevelComparison = formTemplateService.getParamValue(siteId, "All", "crossLevelComparison", true);
        Integer bezierCoefficient = formTemplateService.getParamValue(siteId, "All", "bezierCoefficient", 1);
        String skey = siteId + Constant.HYPHEN;
        Iterator<String> keys = GlobalMemory.geometricSysMap.keySet().iterator();
        while (keys.hasNext()){
            String key = keys.next();
            if(key.startsWith(skey)){
                GeometricSys3 geometricSys3 = GlobalMemory.geometricSysMap.get(key);
                geometricSys3.setCrossLevelComparison(crossLevelComparison);
                geometricSys3.setBezierCoefficient(bezierCoefficient);
            }
        }
        Iterator<String> circleKeys = GlobalMemory.geometricCircleMap.keySet().iterator();
        while (circleKeys.hasNext()){
            String circleKey = circleKeys.next();
            if(circleKey.startsWith(skey)){
                GeometricSys3 geometricCircle = GlobalMemory.geometricCircleMap.get(circleKey);
                geometricCircle.setCrossLevelComparison(crossLevelComparison);
                geometricCircle.setBezierCoefficient(bezierCoefficient);
            }
        }
        return trafficLockParam;
    }


    /**
     * 检查是否可以切换任务
     *
     * @param pathActionTask
     * @param vehicleInfo
     * @param commonSiteMemory
     * @return
     */
    private boolean changeTaskValidate(PathActionTask pathActionTask, VehicleInfo vehicleInfo, CommonSiteMemory commonSiteMemory) {
        boolean canChangeTask = false;
//        boolean isCurrentTunnel = false;
        // 1. 当前点不是通道，下一个点也不是通道
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        if (null != pathActionTask.getStartIndex() && null != pathActionTask.getEndIndex() && orderNodes.size() > pathActionTask.getEndIndex().intValue()) {
            OrderNode endOrderNode = orderNodes.get(pathActionTask.getEndIndex());
            if (endOrderNode.isReleased() && !endOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())
                    && !endOrderNode.getCellEventAction().containsKey(ActionType.NoParking.toString())) {
                int next = pathActionTask.getEndIndex() + 1;
                if (orderNodes.size() > next) {
                    OrderNode nextOrderNode = orderNodes.get(next);
                    if (!nextOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString()) || !nextOrderNode.isReleased()) {
                        return true;
                    }
                } else {
                    return true;
                }
            }

//            Integer changeTargetCellId = trafficService.getSwitchTaskTargetCell(pathActionTask.getSiteId(), pathActionTask.getTaskId());
//            if (null != changeTargetCellId) {
//                MatrixMap matrixMap = mapService.getActiveMapBySite(pathActionTask.getSiteId());
//                Map<Integer, Relation> relatedCellIds = MatrixMapUtil.getRelatedCellIds(matrixMap, changeTargetCellId);
//
//                boolean isNextTunnel = false;
//                if (null != vehicleInfo && null != vehicleInfo.getCurrentCellId()) {
//                    for (int index = pathActionTask.getStartIndex(); index < orderNodes.size(); index++) {
//                        OrderNode orderNode = orderNodes.get(index);
//                        if (vehicleInfo.getCurrentCellId().equals(orderNode.getNodePosition().getCellId())) {
//                            if (orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
//                                isCurrentTunnel = true;
//                            }
//                            OrderNode nextOrderNode = orderNodes.get(index + 1);
//                            if (nextOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
//                                isNextTunnel = true;
//                                continue;
//                            } else {
//                                break;
//                            }
//                        }
//                        if (isCurrentTunnel && isNextTunnel && !ActionState.FINISHED.equals(orderNode.getActionState()) && relatedCellIds.containsKey(orderNode.getNodePosition().getCellId())) {
//                            canChangeTask = true;
//                        }
//                    }
//                    if (!isCurrentTunnel && !isNextTunnel) {
//                        canChangeTask = true;
//                    }
//                }
//
//
//            }
        }
        if (TaskStatus.ReExecuting.equals(pathActionTask.getTaskStatus())) {
            canChangeTask = true;
        }

//        if (!autoResolveConflictService.isVehicleInTunnel(pathActionTask.getVehicleUniqueId(), commonSiteMemory)
//                && !autoResolveConflictService.isVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory)
//                && !isCurrentTunnel) {
//            canChangeTask = true;
//        }
//
//        if(!autoResolveConflictService.hasOtherVehicleInTunnel(pathActionTask.getVehicleUniqueId(), commonSiteMemory) && !isCurrentTunnel) {
//            canChangeTask = true;
//        }
//        Integer startIndex = pathActionTask.getStartIndex();
//        if(startIndex == null){
//            startIndex = 0;
//        }
//        Integer endIndex = pathActionTask.getEndIndex();
//        if(endIndex == null){
//            endIndex = 0;
//        }
//        //查看锁格的范围内，是否有不可逗留点
//        if (!"KC_LATENT_ADAPTER".equalsIgnoreCase(vehicleInfo.getAdapterType())) {
//            for(int index = startIndex;index <= endIndex;index++){
//                OrderNode orderNode = orderNodes.get(index);
//                if(isNeedLockNext(pathActionTask,index,orderNode)){
//                    //小车当前就在不可逗留点或者还有不可逗留点未走
//                    if((vehicleInfo != null && orderNode.getNodePosition().getCellId().equals(vehicleInfo.getCurrentCellId()))
//                            || (orderNode.isReleased() && !ActionState.FINISHED.equals(orderNode.getActionState()))){
//                        canChangeTask = false;
//                    }
//                }
//            }
//        } else {
//            for(int index = 0; index <= endIndex; index++){
//                OrderNode orderNode = orderNodes.get(index);
//                if (null != orderNode && null != orderNode.getNodePosition() && null != orderNode.getNodePosition().getLocationId()
//                        && orderNode.getNodePosition().getLocationId().equals(vehicleInfo.getCurrentLocationId())) {
//                    //不可逗留点需要批量锁，确保下次可以行走到下一个普通点位（防冲突也需要批量锁，确保走到没有冲突的点位）
//                    if (orderNode.getCellEventAction().containsKey(ActionType.NoParking.toString())) {
//                        canChangeTask = false;
//                    }
//                }
//            }
//        }

        return canChangeTask;
    }

    /**
     * 动作编辑锁格
     * @param action
     * @param vehicleModel
     * @param orderNode
     * @param commonSiteMemory
     * @return
     */
    public Map<LockLevel, LockCell> getActionLockCell(VehicleAction action, VehicleModel vehicleModel, OrderNode orderNode, CommonSiteMemory commonSiteMemory) {
        Map<LockLevel, LockCell> needLockCell = new HashMap<>();
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(action.getVehicleUniqueId());
        if (vehicle != null) {
            if (vehicleModel != null) {
                if (ActionType.Turn.toString().equals(action.getActionType())) {
                    NodePosition nodePosition = orderNode.getNodePosition();
                    Position position = new Position();
                    position.setX(nodePosition.getX().intValue());
                    position.setY(nodePosition.getY().intValue());
                    Integer angle = null;
                    if(action.getActionParameters() != null){
                        for(ActionParameter actionParameter : action.getActionParameters()){
                            if(actionParameter.getKey() != null && ParamType.ANGLE.toString().equals(actionParameter.getKey()) && actionParameter.getValue() != null){
                                angle = Integer.parseInt(actionParameter.getValue());
                                break;
                            }
                        }
                    }
                    if(angle != null){
                        LockCell lockCell = new LockCell(vehicleModel.getGeoModel().getDimension(), position, orderNode.getTargetAngle());
                        lockCell.setVehicleUniqueId(orderNode.getVehicleUniqueId());
                        lockCell.setBoxType(BoxType.Circle);
                        lockCell.setNodeId(orderNode.getNodePosition().getNaviId());
                        lockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                        lockCell.setLockLevel(LockLevel.BODY);
                        needLockCell.put(LockLevel.BODY, lockCell);

                        LockCell arriveCell = new LockCell(vehicleModel.getGeoModel().getDimension(), position, orderNode.getTargetAngle());
                        arriveCell.setVehicleUniqueId(orderNode.getVehicleUniqueId());
                        arriveCell.setBoxType(BoxType.GOTO_ROTATING);
                        arriveCell.setNodeId(orderNode.getNodePosition().getNaviId());
                        arriveCell.setLocationId(orderNode.getNodePosition().getLocationId());
                        arriveCell.setLockLevel(LockLevel.BODY);
                        orderNode.addLockCell(arriveCell);
                    }
                } else if (ActionType.Fetch.toString().equals(action.getActionType())) {
                    if (!org.springframework.util.CollectionUtils.isEmpty(action.getLevels())) {
                        String loadUniqueId = action.getActionParameters().get(0).getUniqueId();
                        Load load = commonSiteMemory.getLoadById(loadUniqueId);
                        if (load != null) {

                            NodePosition nodePosition = orderNode.getNodePosition();
                            Position position = new Position();
                            position.setX(nodePosition.getX().intValue());
                            position.setY(nodePosition.getY().intValue());
                            LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                            Dimension dimension = new Dimension();
                            if(loadSpecification != null){
                                dimension = loadSpecification.getDimension();
                            }
                            LockCell lockCell = new LockCell(dimension, position, load.getAngle().floatValue());
                            lockCell.setVehicleUniqueId(orderNode.getVehicleUniqueId());
                            lockCell.setUniqueId(load.getId());
                            lockCell.setBoxType(BoxType.Rectangle);
                            lockCell.setNodeId(orderNode.getNodePosition().getNaviId());
                            lockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                            lockCell.setLockLevel(LockLevel.CARGO);
                            needLockCell.put(LockLevel.CARGO, lockCell);
                        }
                    }
                } else if (ActionType.LoadTurn.toString().equals(action.getActionType())) {
                    String rotateAngle = action.getActionParameters().get(0).getValue();
                    if (rotateAngle != null) {
                        for (Map.Entry<LockLevel, LockCell> lockCellEntry : orderNode.getOtherLevelTargetLock().entrySet()) {
                            LockLevel lockLevel = lockCellEntry.getKey();
                            LockCell lock = lockCellEntry.getValue();
                            if (lockLevel.equals(LockLevel.CARGO)) {

                                lock.getGeoModel().setAngle(Float.parseFloat(rotateAngle));
                                lock.setBoxType(BoxType.Circle);
                                needLockCell.put(lockLevel, lock);
                                String clone = Util.GSON.toJson(lock);
                                LockCell arriveLock = Util.GSON.fromJson(clone, LockCell.class);
                                arriveLock.setBoxType(BoxType.GOTO_ROTATING);
                                arriveLock.setOpenAngle(Float.parseFloat(rotateAngle));
                                orderNode.addLockCell(arriveLock);
                                break;
                            }
                        }
                    }
                }
            }
        }
        action.setLockLevelMap(needLockCell);
        action.setLevels(new ArrayList<>(needLockCell.keySet()));
        action.setLevelAngleByLockCells(needLockCell);
        return needLockCell;
    }

    private static Integer getPriorityByPathActionTask(PathActionTask pathActionTask, Map<String, Integer> deepCopyPriorityMap) {
        Integer priority = 0;
        if (deepCopyPriorityMap!= null && pathActionTask != null) {
            priority = deepCopyPriorityMap.getOrDefault(pathActionTask.getVehicleUniqueId(), 0);
        }
        return priority;
    }

    private List<PathActionTask> getCurrentPathActionTasks(Integer siteId){
        List<PathActionTask> pathActionTasks = new ArrayList<>();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(!commonSiteMemory.getPathActionTaskMap().isEmpty()){
            for(PathActionTask pathActionTask : commonSiteMemory.getPathActionTaskMap().values()){
                PathActionTask changePath = commonSiteMemory.getPathActionTaskChangeMap().get(pathActionTask.getVehicleUniqueId());
                if(changePath != null && changePath.isChangePathCanUse()){
                    Integer endIndex = pathActionTask.getEndIndex();
                    if(endIndex == null){
                        endIndex = 0;
                    }
                    List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                    List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
                    if(endIndex < orderNodes.size() && endIndex + 1 < orderNodes.size()){
                        OrderNode lockNode = orderNodes.get(endIndex);
                        OrderNode nextNode = orderNodes.get(endIndex+1);
                        if(lockNode.isReleased() && !nextNode.isReleased()){
                            //判断change的路径起始点是否是锁中点前后的点位
                            OrderNode changeNode = changePath.getOrderNodes().get(0);
                            String locationId = changeNode.getNodePosition().getLocationId();
                            if(locationId.equals(nextNode.getNodePosition().getLocationId())){
                                List<OrderNode> newNodes = new ArrayList<>();
                                List<OrderEdge> newEdges = new ArrayList<>();
                                for(int index = 0;index <= endIndex;index++){
                                    newNodes.add(orderNodes.get(index));
                                    newEdges.add(orderEdges.get(index));
                                }
                                for(int index = 0;index < changePath.getOrderNodes().size();index++){
                                    int sequenceId = endIndex+index+1;
                                    OrderNode orderNode = changePath.getOrderNodes().get(index);
                                    orderNode.setSequenceId(sequenceId);
                                    newNodes.add(orderNode);
                                    if(index < changePath.getOrderEdges().size()){
                                        OrderEdge orderEdge = changePath.getOrderEdges().get(index);
                                        orderEdge.setSequenceId(sequenceId);
                                        newEdges.add(orderEdge);
                                    }
                                }
                                pathActionTask.setOrderNodes(newNodes);
                                pathActionTask.setOrderEdges(newEdges);
                            }else if(locationId.equals(lockNode.getNodePosition().getLocationId())){
                                List<OrderNode> newNodes = new ArrayList<>();
                                List<OrderEdge> newEdges = new ArrayList<>();
                                for(int index = 0;index < endIndex;index++){
                                    newNodes.add(orderNodes.get(index));
                                    newEdges.add(orderEdges.get(index));
                                }
                                for(int index = 0;index < changePath.getOrderNodes().size();index++){
                                    int sequenceId = endIndex+index;
                                    OrderNode orderNode = changePath.getOrderNodes().get(index);
                                    orderNode.setSequenceId(sequenceId);
                                    newNodes.add(orderNode);
                                    if(index < changePath.getOrderEdges().size()){
                                        OrderEdge orderEdge = changePath.getOrderEdges().get(index);
                                        orderEdge.setSequenceId(sequenceId);
                                        newEdges.add(orderEdge);
                                    }
                                }
                                pathActionTask.setOrderNodes(newNodes);
                                pathActionTask.setOrderEdges(newEdges);
                            }
                        }
                    }

                }
                commonSiteMemory.getPathActionTaskChangeMap().remove(pathActionTask.getVehicleUniqueId());
                pathActionTasks.add(pathActionTask);
            }
        }

        return pathActionTasks;
    }

    /**
     * 标记所有任务没有完成的路径
     *
     * @param pathActionTask
     * @param orderNodesSize
     * @param trafficLockParam
     * @param commonSiteMemory
     */
    private void markTaskPathLocation(PathActionTask pathActionTask, int orderNodesSize, TrafficLockParam trafficLockParam, CommonSiteMemory commonSiteMemory) {
        int startIndex = null != pathActionTask.getStartIndex() ? pathActionTask.getStartIndex() : 0;
        Map<String, Map<String, MarkPathLocationDTO>> markPathLocationMap = commonSiteMemory.getMarkPathLocationMap();
        for (Map.Entry<String, Map<String, MarkPathLocationDTO>>  entry : markPathLocationMap.entrySet()) {
            Map<String, MarkPathLocationDTO> locationDTOMap = entry.getValue();
            if (null != locationDTOMap) {
                locationDTOMap.remove(pathActionTask.getVehicleUniqueId());
            }
        }
        for (int index = startIndex; index < orderNodesSize; index++) {
            OrderNode orderNode = pathActionTask.getOrderNodes().get(index);
            if (null != orderNode) {
                MarkPathLocationDTO markPathLocationDTO = new MarkPathLocationDTO();
                String locationId = orderNode.getNodePosition().getLocationId();
                Integer targetAngle = orderNode.getTargetAngle();
                markPathLocationDTO.setLocationId(locationId);
                markPathLocationDTO.setTargetAngle(targetAngle);
                if (index > 0) {
                    OrderNode lastOrderNode = pathActionTask.getOrderNodes().get(index - 1);
                    String lastLocationId = lastOrderNode.getNodePosition().getLocationId();
                    markPathLocationDTO.setLastLocationId(lastLocationId);
                }
                if (index < orderNodesSize - 1) {
                    OrderNode nextOrderNode = pathActionTask.getOrderNodes().get(index + 1);
                    String nextLocationId = nextOrderNode.getNodePosition().getLocationId();
                    markPathLocationDTO.setNextLocationId(nextLocationId);
                }
                Map<String, MarkPathLocationDTO> locationDTOMap = markPathLocationMap.get(locationId);
                if (null == locationDTOMap) {
                    locationDTOMap = new HashMap<>();
                }
                locationDTOMap.put(pathActionTask.getVehicleUniqueId(), markPathLocationDTO);

                markPathLocationMap.put(locationId, locationDTOMap);
            }
        }
    }
}
