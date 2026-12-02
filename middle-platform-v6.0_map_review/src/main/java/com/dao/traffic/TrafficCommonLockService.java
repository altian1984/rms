package com.dao.traffic;

import com.dao.collision.util.GSONUtil;
import com.dao.common.log.RMSLogService;
import com.dao.device.adapter.DeviceAdapterDispatcher;
import com.dao.dto.base.vda5050.*;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.ParamType;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.lock.LockRes;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.station.StationService;
import com.dao.sysaction.PauseAction;
import com.dao.sysaction.SystemActionDispatcher;
import com.dao.tasklog.LogLevel;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.dto.LockNextConflictDTO;
import com.dao.traffic.dto.MarkPathLocationDTO;
import com.dao.traffic.dto.NodeActionStatus;
import com.dao.traffic.dto.TrafficLockParam;
import com.dao.traffic.lock.BatchLockNode;
import com.dao.traffic.log.RunningLogService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.JsonUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import com.dao.util.NullSafeConcurrentMap;

@Slf4j
@Component
public class TrafficCommonLockService implements TrafficLockInter{

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private StationService stationService;

    @Autowired
    private AutoGiveWayService autoGiveWayService;

    @Autowired
    private AutoResolveConflictService autoResolveConflictService;

    @Autowired
    private TrafficGeometricService trafficGeometricService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TrafficTaskService trafficTaskService;

    @Autowired
    private SystemActionDispatcher systemActionDispatcher;

    @Autowired
    private DeviceAdapterDispatcher deviceAdapterDispatcher;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private RunningLogService      runningLogService;

    @Override
    public void unlockNode(PathActionTask pathActionTask, int orderNodesSize, TrafficLockParam trafficLockParam, CommonSiteMemory commonSiteMemory) {
        int endIndex = null != pathActionTask.getEndIndex() ? pathActionTask.getEndIndex() : 0;
        int startIndex = null != pathActionTask.getStartIndex() ? pathActionTask.getStartIndex() : 0;
        int currentIndex = startIndex;
        boolean canAddStartIndex = true;
//        rmsLogService.trace(commonSiteMemory.getSiteId(),"开始任务[{}]解锁,解锁范围[{}]-[{}],路径大小[{}]!",pathActionTask.getTaskId(),startIndex,endIndex,orderNodesSize);
        if (startIndex <= endIndex && endIndex < orderNodesSize) {
            int edgeListSize = pathActionTask.getOrderEdges().size();
            List<String> continueLockCells = new ArrayList<>();
            for (int index = startIndex; index <= endIndex; index++){
                OrderNode orderNode = pathActionTask.getOrderNodes().get(index);
                if (index < pathActionTask.getOrderEdges().size()) {
                    OrderEdge orderEdge = pathActionTask.getOrderEdges().get(index);
                    if (null != orderEdge) {
                        if (!ActionState.FINISHED.equals(orderEdge.getActionState())) {
                            continueLockCells.add(orderNode.getNodeId());
                        }
                    } else {
                        rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]第[{}]个orderEdge为空不能锁格",
                                pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), index);
                        break;
                    }
                }else if(index == pathActionTask.getOrderEdges().size()){
                    continueLockCells.add(orderNode.getNodeId());
                }
            }
            for (int index = startIndex; index <= endIndex; index++) {
                OrderNode orderNode = pathActionTask.getOrderNodes().get(index);
                if (null == orderNode) {
                    rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]第[{}]个OrderNode为空不能锁格",
                            pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), index);
                    break;
                }
                if (index == orderNodesSize - 1 && ActionState.FINISHED.equals(orderNode.getActionState())) {
                    currentIndex = index;
                    if (TaskStatus.New.equals(pathActionTask.getTaskStatus()) || TaskStatus.Executing.equals(pathActionTask.getTaskStatus())) {
                        pathActionTask.setTaskStatus(TaskStatus.Finished);
                    }
                }
                /*if (index == endIndex && TaskStatus.Cancelling.equals(pathActionTask.getTaskStatus())
                        && ActionState.FINISHED.equals(orderNode.getActionState())) {
                    pathActionTask.setTaskStatus(TaskStatus.Cancelled);
                }*/
                // 发送系统动作和设备动作
                if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                    currentIndex = index;
                    if (orderNode.getSequenceId().intValue() < edgeListSize) {
                        if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                            OrderEdge orderEdge = pathActionTask.getOrderEdges().get(orderNode.getSequenceId());
                            if (CollectionUtils.isNotEmpty(orderEdge.getActions())) {
                                for (VehicleAction vehicleAction : orderEdge.getActions()) {
                                    //小车动作还没有做完，不去做后续系统还有设备动作
                                    if (vehicleAction.isReleased() && !ActionState.FINISHED.equals(vehicleAction.getActionState()) && AdapterType.VEHICLE.equals(vehicleAction.getAdapterType())){
                                        break;
                                    }
                                    if (AdapterType.SYSTEM.equals(vehicleAction.getAdapterType()) || AdapterType.DEVICE.equals(vehicleAction.getAdapterType())
                                            && vehicleAction.getActionState() == null && vehicleAction.isReleased()) {
                                        sendSystemAndDeviceActions(pathActionTask, orderNode, vehicleAction, orderNodesSize);
                                    }
                                }
                            }
                            VehicleAction arriveStationAction = orderNode.getCellEventAction().get(ActionType.ArriveStation.toString());
                            if(arriveStationAction != null){
                                stationService.arriveStation(pathActionTask.getSiteId(),arriveStationAction);
                            }
                            VehicleAction outStationAction = orderNode.getCellEventAction().get(ActionType.OutStation.toString());
                            if(outStationAction != null){
                                rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]准备出站!",pathActionTask.getTaskId());
                                stationService.outStation(pathActionTask.getSiteId(),outStationAction);
                            }
                        }
                    }
                    if (index > 0) {
                        // 解锁通道路径标记和避让点
                        if (trafficLockParam.isActiveGiveWayLock()) {
                            autoGiveWayService.unLockMarked(pathActionTask.getVehicleUniqueId(), pathActionTask.getOrderNodes().get(index - 1), orderNode);
                        } else {
                            autoResolveConflictService.unLockMarked(pathActionTask.getVehicleUniqueId(), pathActionTask.getOrderNodes().get(index - 1), orderNode, commonSiteMemory);
                        }
                    }
                    if (CollectionUtils.isNotEmpty(orderNode.getActions())) {
                        for (VehicleAction vehicleAction : orderNode.getActions()) {
                            if (vehicleAction.isReleased() && vehicleAction.getActionState() == null
                                    && (AdapterType.SYSTEM.equals(vehicleAction.getAdapterType()) || AdapterType.DEVICE.equals(vehicleAction.getAdapterType()))) {
                                sendSystemAndDeviceActions(pathActionTask, orderNode, vehicleAction, orderNodesSize);
                            }
                        }
                    }
                } else {
                    if (CollectionUtils.isNotEmpty(orderNode.getActions())) {
                        boolean sendAction = false;
                        if (orderNode.getSequenceId() > 0) {
                            OrderEdge lastOrderEdge = pathActionTask.getOrderEdges().get(orderNode.getSequenceId() - 1);
                            if (ActionState.FINISHED.equals(lastOrderEdge.getActionState())) {
                                sendAction = true;
                            }
                        } else {
                            sendAction = true;
                        }
                        if (sendAction) {
                            for (VehicleAction vehicleAction : orderNode.getActions()) {
                                //小车动作还没有做完，不去做后续系统还有设备动作
//                                rmsLogService.trace(pathActionTask.getSiteId(),"准备处理动作:{}-{}",vehicleAction.getAdapterType(),vehicleAction.getActionType());
                                if (vehicleAction.isReleased() && !ActionState.FINISHED.equals(vehicleAction.getActionState())
                                        && AdapterType.VEHICLE.equals(vehicleAction.getAdapterType()) && BlockingType.HARD.equals(vehicleAction.getBlockingType())){
                                    break;
                                }
                                //还未执行到当前node，并且动作还是hard动作，不可以执行
                                if (index != startIndex && BlockingType.HARD.equals(vehicleAction.getBlockingType())) {
                                    break;
                                }
                                if (vehicleAction.isReleased() && vehicleAction.getActionState() == null && (AdapterType.SYSTEM.equals(vehicleAction.getAdapterType()) || AdapterType.DEVICE.equals(vehicleAction.getAdapterType()))) {
                                    sendSystemAndDeviceActions(pathActionTask, orderNode, vehicleAction, orderNodesSize);
                                }
                                if (BlockingType.HARD.equals(vehicleAction.getBlockingType()) && !ActionState.FINISHED.equals(vehicleAction.getActionState())) {
                                    break;
                                }
                            }
                        }

                        boolean isNodeActionFinished = true;
                        for (VehicleAction vehicleAction : orderNode.getActions()) {
                            if (!ActionState.FINISHED.equals(vehicleAction.getActionState())) {
                                isNodeActionFinished = false;
                            }
                        }
//                        if (isNodeActionFinished) {
//                            orderNode.setActionState(ActionState.FINISHED);
//                        }
                    }
                }

                // TODO 查看是否有动作release超过120s还没有完成，发警告.有暂停除外
//                if (index == endIndex) {
//                    if (!ActionState.FINISHED.equals(orderNode.getActionState()) && orderNode.isReleased()){
//                        long costTime = System.currentTimeMillis() - orderNode.getReleaseTime();
//                        if (costTime > trafficLockParam.getVehicleNochangeLockTimeout()) {
//                            boolean needAlert = commonSiteMemory.checkAlert(AlertType.TASK_ALERT, pathActionTask.getVehicleCode(),
//                                    pathActionTask.getTaskId(), pathActionTask.getVehicleType(), AlertErrorCode.TASK_PATH_CALCULATION_FAILED);
//                            if (!needAlert) {
//                                alertCenterService.recordAlertCenter(AlertType.TASK_ALERT, ErrorLevel.WARN, pathActionTask.getTaskId(),
//                                        pathActionTask.getVehicleCode(), pathActionTask.getVehicleType(), pathActionTask.getAdapterType(), pathActionTask.getSiteId(),
//                                        AlertErrorCode.TASK_PATH_ACTION_EXECUTING_OVERTIME,MessageConstant.TASK_PATH_ACTION_EXECUTING_OVERTIME_NAME,
//                                        MessageConstant.TASK_PATH_ACTION_EXECUTING_OVERTIME_CONTENT, AlertItemType.SYSTEM, orderNode.getNodePosition().getLocationId(), costTime);
//                            }
//                        }
//                    }
//                }

                //之前锁住的格子需要看能不能解锁
                if (index < pathActionTask.getOrderEdges().size()) {
                    OrderEdge orderEdge = pathActionTask.getOrderEdges().get(index);
                    if (null != orderEdge) {
                        if (ActionState.FINISHED.equals(orderEdge.getActionState()) && !continueLockCells.contains(orderNode.getNodeId())) {
                            trafficGeometricService.unlockOrderNode(pathActionTask.getSiteId(), orderNode.getAreaCode(),
                                    pathActionTask.getVehicleUniqueId(), orderNode, pathActionTask.getTaskId());
                            String targetAreaCode = pathActionTask.getOrderNodes().get(pathActionTask.getOrderNodes().size()-1).getAreaCode();
                            if(!targetAreaCode.equals(orderNode.getAreaCode())){
                                trafficGeometricService.unlockElevatorOrderNode(pathActionTask.getSiteId(), targetAreaCode, pathActionTask.getVehicleUniqueId(), orderNode.getNodeId());
                            }
                            trafficGeometricService.unlockElevator(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), orderNode);
                            trafficGeometricService.removeBoxByVehicleUniqueIdAndEdgeId(pathActionTask.getSiteId(), orderNode.getAreaCode(), pathActionTask.getVehicleUniqueId(), orderEdge);
                            if (!orderNode.getAreaCode().equals(pathActionTask.getOrderNodes().get(0).getAreaCode())) {
                                trafficGeometricService.removeVehicleLockInLogic(pathActionTask.getSiteId(), pathActionTask.getOrderNodes().get(0).getAreaCode(), pathActionTask.getVehicleUniqueId());
                            }
                            rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]任务[{}]第[{}]个OrderNode[{}]解锁路径锁格",
                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), index, orderNode.getNodeId());
                            if (canAddStartIndex) {
                                pathActionTask.setStartIndex(index + 1);
                            }
                            // 解锁通道路径标记和避让点
                            if (trafficLockParam.isActiveGiveWayLock()) {
                                if (endIndex != index + 1) {
                                    autoGiveWayService.unLockMarked(pathActionTask.getVehicleUniqueId(), orderNode, pathActionTask.getOrderNodes().get(index + 1));
                                }
                            } else {
                                autoResolveConflictService.unLockMarked(pathActionTask.getVehicleUniqueId(), orderNode, pathActionTask.getOrderNodes().get(index + 1), commonSiteMemory);
//                                rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]第[{}]个orderEdge完成，解锁个orderNode[{}]-[{}]锁格",
//                                        pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), index, orderNode.getNodeId(), pathActionTask.getOrderNodes().get(index + 1).getNodeId());
                            }
//                            rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]任务[{}]第[{}]个orderEdge完成，解锁第[{}]个orderNode[{}]锁格",
//                                    pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), index, index, orderNode.getNodeId());
                        } else {
                            canAddStartIndex = false;
                            if (ActionState.FINISHED.equals(orderNode.getActionState())) {
//                                rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]解锁，路径[{}]未执行，保留当前锁格!",pathActionTask.getTaskId(),orderEdge.getEdgeId());
                                trafficGeometricService.lockOrderNode(pathActionTask.getSiteId(), orderNode.getAreaCode(), pathActionTask, orderNode, trafficLockParam.getLockNextConflictVehicleMap(), trafficLockParam);
                            }
                        }
                    } else {
                        rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]第[{}]个orderEdge为空不能锁格",
                                pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), index);
                        break;
                    }
                } else if (index == pathActionTask.getOrderEdges().size()) {
                    if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                        rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]已完成，保留当前锁格!",pathActionTask.getTaskId());
                        trafficGeometricService.lockOrderNode(pathActionTask.getSiteId(), orderNode.getAreaCode(), pathActionTask, orderNode, trafficLockParam.getLockNextConflictVehicleMap(), trafficLockParam);
                    }
                }
            }
            unlockPathMark(pathActionTask, commonSiteMemory, trafficLockParam, startIndex, currentIndex, endIndex);
        } else {
            if (TaskStatus.New.equals(pathActionTask.getTaskStatus())) {
                pathActionTask.refreshIndex();
            }else if(TaskStatus.Executing.equals(pathActionTask.getTaskStatus()) || TaskStatus.ReExecuting.equals(pathActionTask.getTaskStatus())){
                rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]的startIndex[{}], endIndex[{}]. startIndex大于endIndex或endIndex超过路径数组的大小[{}]，不能锁格.",
                        pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), startIndex, endIndex, orderNodesSize);
                reExecuteTaskForLogin(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId());
            }
        }
    }

    @Override
    public boolean lockNodes(PathActionTask pathActionTask, VehicleInfo vehicleInfo, int orderNodesSize, TrafficLockParam trafficLockParam, Map<String, PathActionTask> pathActionTaskMap, CommonSiteMemory commonSiteMemory) {
        int endIndex = null != pathActionTask.getEndIndex() ? pathActionTask.getEndIndex() : 0;
        int startIndex = null != pathActionTask.getStartIndex() ? pathActionTask.getStartIndex() : 0;
        rmsLogService.trace(pathActionTask.getSiteId(),"当前任务[{}]开始锁格,startIndex[{}],endIndex[{}]",pathActionTask.getTaskId(),startIndex,endIndex);
        if (startIndex <= endIndex && endIndex < orderNodesSize) {
            //已经锁住的格子中有未完成的Soft或Hard可以等完成再锁格
            int beginCheckIndex = startIndex;
            for (; beginCheckIndex < endIndex; beginCheckIndex++) {
                OrderNode beginCheckOrderNode = pathActionTask.getOrderNodes().get(beginCheckIndex);
                NodeActionStatus beginCheckActionStatus = getNodeActionStatus(beginCheckOrderNode);
                if (NodeActionStatus.UNFINISHED_SOFT_OR_HARD.equals(beginCheckActionStatus)) {
//                    rmsLogService.trace(pathActionTask.getSiteId(), "任务[{}]第[{}]个orderNode慢动作未完成.",
//                            pathActionTask.getTaskId(), beginCheckIndex);
                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                            MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_ORDERNODE_SLOWACTION,
                            Arrays.asList(pathActionTask.getTaskId(), String.valueOf(beginCheckIndex)), null);
                    return false;
                }
            }

            // TODO 锁路径的第一个点位时候，看看下一个点位能不能锁住
//            boolean preLockFlag = CollisionDetection.preLockVehiclePath(pathActionTask.getVehicleUniqueId(), pathActionTask.getOrderNodes(), endIndex);
//            if (!preLockFlag){
//                return preLockFlag;
//            }

            OrderNode orderNode = pathActionTask.getOrderNodes().get(endIndex);
            NodeActionStatus nodeActionStatus = getNodeActionStatus(orderNode);
            //当前路径点SOFT，HARD已经完成
            //当前路径点SOFT，HARD还没有全部锁格Release
            //继续锁一次当前点位
            if (NodeActionStatus.UNFINISHED_SOFT_OR_HARD.equals(nodeActionStatus)) {
//                rmsLogService.trace(pathActionTask.getSiteId(), "任务[{}]第[{}]个orderNode已经全部Release，但是动作没有完成.",
//                        pathActionTask.getTaskId(), endIndex);
                runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                        MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_ORDERNODE_SLOWACTION,
                        Arrays.asList(pathActionTask.getTaskId(), String.valueOf(endIndex)), null);
                return false;
            } else if (NodeActionStatus.UNRELEASED_SOFT_OR_HARD.equals(nodeActionStatus) && (!orderNode.getCellEventAction().containsKey(ActionType.NoParking.toString()) || endIndex == orderNodesSize - 1)) {
//                rmsLogService.trace(pathActionTask.getSiteId(), "任务[{}]第[{}]个orderNode还有动作没有Release的动作: [{}]",
//                        pathActionTask.getTaskId(), endIndex);
                int isLockUpdate = trafficGeometricService.lockOrderNode(pathActionTask.getSiteId(), orderNode.getAreaCode(),
                        pathActionTask, orderNode, trafficLockParam.getLockNextConflictVehicleMap(), trafficLockParam);
                if (isLockUpdate == 0) {
                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_UPDATE,
                            Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), String.valueOf(pathActionTask.getEndIndex()), String.valueOf(pathActionTask.getEndActionIndex())), null);
                    return true;
                } else {
//                    rmsLogService.trace(pathActionTask.getSiteId(), "任务[{}]第[{}]个orderNode还有动作没有Release的动作: [{}]",
//                            pathActionTask.getTaskId(), endIndex);
//                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
//                            MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_NO_PATH_UPDATE,
//                            Arrays.asList(pathActionTask.getTaskId(), String.valueOf(endIndex)), null);
                    return false;
                }
            } else {
                if (endIndex == orderNodesSize - 1 && orderNode.isReleased()) {
//                    pathActionTask.setTaskStatus(TaskStatus.Finished);
                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LAST_NODE,
                            Arrays.asList(pathActionTask.getTaskId(), String.valueOf(endIndex), String.valueOf(orderNodesSize - 1)), null);
                    return false;
                } else {
                    int lockedDistance = lockedDistance(pathActionTask, startIndex, endIndex);
                    if (lockedDistance > trafficLockParam.getMaxLockDistance()) {
                        runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_MAX_LOCKED_DISTANCE,
                                Arrays.asList(pathActionTask.getTaskId(), String.valueOf(lockedDistance), String.valueOf(trafficLockParam.getMaxLockDistance())), null);
                        return false;
                    }
                    boolean isOrderNodeLockUpdate = false;
                    int lockFailedOrderNodeSequence = -1;
                    boolean isBlockNext = false;
                    int index = endIndex;
                    //批量的情况可能会出现跨区域批量锁
                    List<BatchLockNode> batchLockNodes = null;
                    String currentLockAreaCode = null;
                    for (; index < orderNodesSize; index++) {
                        OrderNode lockOrderNode = pathActionTask.getOrderNodes().get(index);
                        if (index == endIndex && ActionState.FINISHED.equals(lockOrderNode.getActionState())) {
                            lockFailedOrderNodeSequence = -1;
                            continue;
                        }
                        if (!trafficGeometricService.canLockOrderNode(lockOrderNode, vehicleInfo, trafficLockParam, pathActionTask)) {
                            if(!CollectionUtils.isEmpty(batchLockNodes)){
                                lockFailedOrderNodeSequence = batchLockNodes.get(0).getOrderNodeList().get(0).getSequenceId();
                            }else{
                                lockFailedOrderNodeSequence = index;
                            }
                            isBlockNext = true;
                            lockFailedCheckFinish(pathActionTask,lockOrderNode);
                            break;
                        }

                        // 通道避让点切换为不需要避让方向
                        if (trafficLockParam.isActiveGiveWayLock()) {
                            if (!autoGiveWayService.preLockTunnelPath(pathActionTask, lockOrderNode, pathActionTaskMap)) {
                                if(!CollectionUtils.isEmpty(batchLockNodes)){
                                    lockFailedOrderNodeSequence = batchLockNodes.get(0).getOrderNodeList().get(0).getSequenceId();
                                }else{
                                    lockFailedOrderNodeSequence = index;
                                }
                                lockFailedCheckFinish(pathActionTask,lockOrderNode);
                                rmsLogService.debug(pathActionTask.getSiteId(), "任务[{}]提前标记通道锁失败,当前准备锁[{}]",
                                        pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), lockOrderNode.getNodePosition().getLocationId());
                                runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                        MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_PRELOCK_TUNNEL,
                                        Arrays.asList(pathActionTask.getTaskId(), JsonUtils.toJson(lockOrderNode)), null);
                                break;
                            }
                        } else {
                            if (!autoResolveConflictService.markVehiclePath(pathActionTask, lockOrderNode, pathActionTaskMap, commonSiteMemory, trafficLockParam)) {
                                if(!CollectionUtils.isEmpty(batchLockNodes)){
                                    lockFailedOrderNodeSequence = batchLockNodes.get(0).getOrderNodeList().get(0).getSequenceId();
                                }else{
                                    lockFailedOrderNodeSequence = index;
                                }
                                rmsLogService.debug(pathActionTask.getSiteId(), "任务[{}]标记通道markVehiclePath失败,当前准备锁[{}]",
                                        pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), lockOrderNode.getNodePosition().getLocationId());
                                lockFailedCheckFinish(pathActionTask,lockOrderNode);
                                break;
                            }
                            // 通道锁功能: 标记通道成功，添加通道占用
                            VehicleAction tunnelVehicleAction = lockOrderNode.getCellEventAction().get(ActionType.Tunnel.toString());
                            if (null != tunnelVehicleAction) {
                                String tunnel = tunnelVehicleAction.getActionId();
                                autoResolveConflictService.addVehicleToTunnel(pathActionTask.getVehicleUniqueId(), lockOrderNode.getNodePosition().getLocationId(),
                                        tunnel, commonSiteMemory.tunnelVehicleMap);
                            }
                        }

                        boolean needLockNext = trafficGeometricService.isNeedLockNext(pathActionTask, index, lockOrderNode, vehicleInfo);
                        if (!"Skip".equalsIgnoreCase(trafficLockParam.getCheckConflictWithCircle())) {
                            if (trafficGeometricService.isOrderNodeConflictWithCircle(lockOrderNode, pathActionTask)) {
                                needLockNext = true;
                            }
                        }
                        // 有其他车标记，且标记会带来冲突，那么就要连续锁

                        Map<String, Map<String, MarkPathLocationDTO>> markPathLocationMap = commonSiteMemory.getMarkPathLocationMap();
//                        if (markPathLocationMap.containsKey(lockOrderNode.getNodePosition().getLocationId())) {
//                            Map<String, MarkPathLocationDTO> locationDTOMap = markPathLocationMap.get(lockOrderNode.getNodePosition().getLocationId());
//                            if (null != locationDTOMap) {
//                                for (Map.Entry<String, MarkPathLocationDTO> entry : locationDTOMap.entrySet()) {
//                                    if (pathActionTask.getVehicleUniqueId().equals(entry.getKey())) {
//                                        continue;
//                                    }
//                                    MarkPathLocationDTO markPathLocationDTO = entry.getValue();
//                                    if (lockOrderNode.getTargetAngle().equals(markPathLocationDTO.getTargetAngle())) {
//                                    } else {
//                                        if (null != markPathLocationDTO.getNextLocationId()) {
//                                            Map<String, MarkPathLocationDTO> nextLocationDTOMap = markPathLocationMap.get(markPathLocationDTO.getNextLocationId());
//                                            if (null != nextLocationDTOMap && nextLocationDTOMap.containsKey(pathActionTask.getVehicleUniqueId())) {
//                                                needLockNext = true;
//                                                break;
//                                            }
//                                        }
//                                        if (null != markPathLocationDTO.getLastLocationId()) {
//                                            Map<String, MarkPathLocationDTO> lastLocationDTOMap = markPathLocationMap.get(markPathLocationDTO.getLastLocationId());
//                                            if (null != lastLocationDTOMap && lastLocationDTOMap.containsKey(pathActionTask.getVehicleUniqueId())) {
//                                                needLockNext = true;
//                                                break;
//                                            }
//                                        }
//                                    }
//                                }
//                            }
//                        }


                        if (index == orderNodesSize - 1) {
                            needLockNext = false;
                        }
                        if (needLockNext) {
                            BatchLockNode batchLockNode = null;
                            if (null == batchLockNodes) {
                                batchLockNodes = new ArrayList<>();
                                lockFailedOrderNodeSequence = index;
                                currentLockAreaCode = lockOrderNode.getAreaCode();
                                batchLockNode = new BatchLockNode();
                                batchLockNode.addOrderNode(lockOrderNode);
                                batchLockNodes.add(batchLockNode);
                            }else{
                                if(lockOrderNode.getAreaCode().equals(currentLockAreaCode)){
                                    batchLockNode = batchLockNodes.get(batchLockNodes.size()-1);
                                    batchLockNode.addOrderNode(lockOrderNode);
                                }else{
                                    batchLockNode = new BatchLockNode();
                                    batchLockNode.addOrderNode(lockOrderNode);
                                    batchLockNodes.add(batchLockNode);
                                    currentLockAreaCode = lockOrderNode.getAreaCode();
                                }
                            }
                        } else {
                            int isLockUpdate;
                            // 锁格没有更新
                            if (null == batchLockNodes) {
                                lockFailedOrderNodeSequence = index;
                                isLockUpdate = trafficGeometricService.lockOrderNode(pathActionTask.getSiteId(), lockOrderNode.getAreaCode(),
                                        pathActionTask, lockOrderNode, trafficLockParam.getLockNextConflictVehicleMap(), trafficLockParam);
                            } else {
                                if(lockOrderNode.getAreaCode().equals(currentLockAreaCode)){
                                    BatchLockNode batchLockNode = batchLockNodes.get(batchLockNodes.size()-1);
                                    batchLockNode.addOrderNode(lockOrderNode);
                                }else{
                                    BatchLockNode batchLockNode = new BatchLockNode();
                                    batchLockNode.addOrderNode(lockOrderNode);
                                    batchLockNodes.add(batchLockNode);
                                    currentLockAreaCode = lockOrderNode.getAreaCode();
                                }
                                isLockUpdate = batchLockOrderNodes(batchLockNodes,pathActionTask,trafficLockParam,vehicleInfo,commonSiteMemory);


                                batchLockNodes = null;
                            }
                            if (isLockUpdate >= 0) {
                                // 通道锁功能: 锁格成功，锁格的点位如果不是通道解除通道占用，如果是通道，解除除当前通道以外的其他通道占用
                                VehicleAction tunnelVehicleAction = lockOrderNode.getCellEventAction().get(ActionType.Tunnel.toString());
                                String tunnel = null;
                                if (null != tunnelVehicleAction) {
                                    tunnel = tunnelVehicleAction.getActionId();
                                }
                                autoResolveConflictService.removeVehicleFromTunnel(pathActionTask.getVehicleUniqueId(), tunnel, commonSiteMemory.tunnelVehicleMap);

                                lockFailedOrderNodeSequence = -1;
                                if (isLockUpdate == 0) {
                                    isOrderNodeLockUpdate = true;
                                }
                                if (isLockUpdate == 1) {
                                    isOrderNodeLockUpdate = false;
                                }
                                lockedDistance = lockedDistance(pathActionTask, startIndex, index);
                                if (lockedDistance > trafficLockParam.getMaxLockDistance()) {
                                    break;
                                }
                                NodeActionStatus lockedActionStatus = getNodeActionStatus(lockOrderNode);
                                if (NodeActionStatus.UNRELEASED_SOFT_OR_HARD.equals(lockedActionStatus) || NodeActionStatus.UNFINISHED_SOFT_OR_HARD.equals(lockedActionStatus)) {
                                    break;
                                }

                            } else {
                                boolean isVehicleInTunnel = false;
                                for (int seq = startIndex; seq <= endIndex ; seq++) {
                                    OrderNode seqOrderNode = pathActionTask.getOrderNodes().get(seq);
                                    if (null != seqOrderNode.getCellEventAction() && seqOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
                                        isVehicleInTunnel = true;
                                    }
                                }
                                if (!isVehicleInTunnel) {
                                    autoResolveConflictService.clearVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
                                }
                                lockFailedCheckFinish(pathActionTask,lockOrderNode);
                                break;
                            }
                        }
                    }

                    // 环形堵车需要去掉当前方向重新计算
                    List<LockNextConflictDTO> cycle = getCycle(trafficLockParam.getLockNextConflictVehicleMap(), pathActionTask.getVehicleUniqueId());
                    if (CollectionUtils.isNotEmpty(cycle)) {
                        if (cycle.size() == 2) {
                            isBlockNext = true;
                        } else if (cycle.size() > 2) {
                            LockNextConflictDTO lockNextConflictDTO = trafficLockParam.getLockNextConflictVehicleMap().get(pathActionTask.getVehicleUniqueId());
                            if (null != lockNextConflictDTO && null != lockNextConflictDTO.getLockFailedOrderNode()
                                    && !lockNextConflictDTO.getLockFailedOrderNode().getAngle().equals(lockNextConflictDTO.getLockFailedOrderNode().getTargetAngle())) {
                                isBlockNext = true;
                            }
                        }
                    }

                    doReExecuteEvent(pathActionTask, trafficLockParam, lockFailedOrderNodeSequence, isBlockNext, vehicleInfo, commonSiteMemory);
                    return isOrderNodeLockUpdate;
                }
            }
        } else {
            rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]的startIndex[{}], endIndex[{}]. startIndex大于endIndex或endIndex超过路径数组的大小[{}]，不能锁格.",
                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), startIndex, endIndex, orderNodesSize);
            runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.ERROR, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_PATH_OUTOFSIZE,
                    Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), String.valueOf(startIndex), String.valueOf(endIndex), String.valueOf(orderNodesSize)), null);
            reExecuteTaskForLogin(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId());
            return false;
        }
    }

    @Override
    public boolean reExecuteTaskForLogin(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && vehicleUniqueId != null && taskId != null) {
            Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
            if (null != pathActionTaskMap && pathActionTaskMap.containsKey(vehicleUniqueId)) {
                PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                if (null != pathActionTask) {
                    if (pathActionTask.getTaskId().equals(taskId)) {
                        pathActionTask.setTaskStatus(TaskStatus.ReExecuting);
                        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
                        VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
                        vehicleNoChangeDTO.setTaskId(pathActionTask.getTaskId());
                        vehicleNoChangeDTO.setSiteId(vehicle.getSiteId());
                        vehicleNoChangeDTO.setVehicleCode(vehicle.getVehicleCode());
                        vehicleNoChangeDTO.setVehicleUniqueId(vehicleUniqueId);
                        vehicleNoChangeDTO.setVehicleModel(vehicle.getVehicleModel());
                        trafficTaskService.reExecuting(vehicleNoChangeDTO);
                        // 解除已经走完的锁格和通道锁
                        unlockNodeForLogin(pathActionTask, commonSiteMemory);

                        rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}]: 急停按钮触发需要重新计算路径, 发送Nochange [{}].",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), JsonUtils.toJson(vehicleNoChangeDTO));
                        return true;
                    } else {
                        return false;
                    }
                } else {
                    sendNoChange(siteId, vehicleUniqueId, taskId);
                    return true;
                }
            } else {
                sendNoChange(siteId, vehicleUniqueId, taskId);
                return true;
            }
        } else {
            return true;
        }
    }

    /**
     * 系统动作，设备动作下发
     *
     * @param pathActionTask
     * @param orderNode
     * @param vehicleAction
     * @param orderNodesSize
     */
    private void sendSystemAndDeviceActions(PathActionTask pathActionTask, OrderNode orderNode, VehicleAction vehicleAction, int orderNodesSize) {
        try {
            if (null == vehicleAction.getActionState()) {
                // 点位上一个Hard动作是否完成
                boolean flag =true;
                int sequenceId = vehicleAction.getSequenceId();
                if (sequenceId >0){
                    VehicleAction lastAction = orderNode.getActions().get(sequenceId - 1);
                    if (null != lastAction && BlockingType.HARD.equals(lastAction.getBlockingType()) && !ActionState.FINISHED.equals(lastAction.getActionState())){
                        rmsLogService.debug(pathActionTask.getSiteId(),"系统动作[{}]上一个动作是HARD并且未完成!", Util.GSON.toJson(vehicleAction));
                        flag = false;
                    }
                }
                if(vehicleAction.getActionType().contains("LockFinishAction")){
                    vehicleAction.setActionState(ActionState.FINISHED);
                    vehicleAction.setStartTime(System.currentTimeMillis());
                    vehicleAction.setFinishTime(System.currentTimeMillis());
                    flag = false;
                }
                if (flag){
                    if (AdapterType.SYSTEM.equals(vehicleAction.getAdapterType())) {
                        if (null == vehicleAction.getOtherInfo()) {
                            vehicleAction.setOtherInfo(new HashMap<>());
                        }
                        String areaCode = orderNode.getAreaCode();

                        if (null != areaCode) {
                            //TODO  elevatorCell floor
//                            if (logicId.intValue() >= 0) {
//                                vehicleAction.getOtherInfo().put("floor", String.valueOf(orderNode.getAreaCode() + 1));
//                                if (CollectionUtils.isNotEmpty(pathActionTask.getOrderNodes())) {
//                                    OrderNode lastNode = pathActionTask.getOrderNodes().get(orderNodesSize-1);
//                                    OrderNode firstNode = pathActionTask.getOrderNodes().get(0);
//                                    if (null != lastNode && null != lastNode.getNodePosition() && null != lastNode.getNodePosition().getLocationId()) {
//                                        Cell lCell = matrixMap.getCellMap().get(String.valueOf(lastNode.getNodePosition().getCellId()));
//                                        if (null != lCell && null != lCell.getAreaCode() && lCell.getAreaCode().intValue() < 0) {
//                                            vehicleAction.getOtherInfo().put("elevatorCell", lastNode.getNodePosition().getLocationId());
//                                        }
//                                    }
//                                    if (null != firstNode && null != firstNode.getNodePosition() && null != firstNode.getNodePosition().getLocationId()) {
//                                        Cell fCell = matrixMap.getCellMap().get(String.valueOf(firstNode.getNodePosition().getLocationId()));
//                                        if (null != fCell && null != fCell.getAreaCode() && fCell.getAreaCode().intValue() < 0) {
//                                            vehicleAction.getOtherInfo().put("elevatorCell", firstNode.getNodePosition().getLocationId());
//                                        }
//                                    }
//                                }
//                            } else {
//                                vehicleAction.getOtherInfo().put("elevatorCell", orderNode.getNodePosition().getLocationId());
//                                if (CollectionUtils.isNotEmpty(pathActionTask.getOrderNodes())) {
//                                    OrderNode lastNode = pathActionTask.getOrderNodes().get(orderNodesSize-1);
//                                    if (null != lastNode) {
//                                        vehicleAction.getOtherInfo().put("floor", String.valueOf(lastNode.getAreaCode() + 1));
//                                    }
//                                }
//                            }
                        }

                        rmsLogService.trace(pathActionTask.getSiteId(),"系统动作[{}]下发!",Util.GSON.toJson(vehicleAction));
                        vehicleAction.setActionState(ActionState.INITIALIZING);
                        systemActionDispatcher.sysHandler(pathActionTask.getSiteId(), vehicleAction.getActionType(), vehicleAction);
                        if (null != vehicleAction.getActionType() && vehicleAction.getActionType().contains(PauseAction.class.getSimpleName())) {
                            List<ActionParameter> parameters = vehicleAction.getActionParameters();
                            boolean isNeedRelease = false;
                            if (null != parameters) {
                                for (ActionParameter actionParameter : parameters) {
                                    if (null != actionParameter && "TIME".equalsIgnoreCase(actionParameter.getCode())) {
                                        if (null != actionParameter.getValue()) {
                                            int time = Integer.valueOf(actionParameter.getValue());
                                            if (time < 0) {
                                                isNeedRelease = true;
                                            }
                                        } else {
                                            isNeedRelease = true;
                                        }
                                    }
                                }
                            }
                            if (isNeedRelease) {
                                pathActionTask.setTaskStatus(TaskStatus.Pause);
                            }
                        }
                    } else if (AdapterType.DEVICE.equals(vehicleAction.getAdapterType())) {
                        vehicleAction.setActionState(ActionState.INITIALIZING);
                        deviceAdapterDispatcher.actionHandle(pathActionTask.getSiteId(), vehicleAction, pathActionTask.getTaskId());
                    } else {

                    }
                }
            }
        } catch (Exception e) {

        }
    }

    /**
     * 解锁路径标记
     *
     * @param pathActionTask
     * @param commonSiteMemory
     */
    private void unlockPathMark(PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory, TrafficLockParam trafficLockParam, int startIndex, int currentIndex, int endIndex) {
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        int orderNodesSize = orderNodes.size();
        if (startIndex > 0 && currentIndex >= startIndex && currentIndex < orderNodesSize) {
            for (int index = startIndex; index <= currentIndex; index++) {
                int edgeListSize = pathActionTask.getOrderEdges().size();
                OrderNode orderNode = pathActionTask.getOrderNodes().get(index);
                if (null == orderNode) {
                    rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]第[{}]个OrderNode为空不能锁格",
                            pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), index);
                    break;
                }

                if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                    // 解锁通道路径标记和避让点
                    if (trafficLockParam.isActiveGiveWayLock()) {
                        autoGiveWayService.unLockMarked(pathActionTask.getVehicleUniqueId(), pathActionTask.getOrderNodes().get(index - 1), orderNode);
                    } else {
                        autoResolveConflictService.unLockMarked(pathActionTask.getVehicleUniqueId(), pathActionTask.getOrderNodes().get(index - 1), orderNode, commonSiteMemory);
                    }
                } else {
                    break;
                }
            }
            boolean isInTunnel = false;
            for (int index = startIndex; index <= endIndex; index++) {
                OrderNode orderNode = orderNodes.get(index);
                if(null != orderNode && null != orderNode.getCellEventAction() && orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
                    isInTunnel = true;
                    break;
                }
            }
            if (!isInTunnel) {
                autoResolveConflictService.clearVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
            }
        }

    }

    /**
     * 登录时候解开之前的通道标记
     *
     * @param pathActionTask
     * @param commonSiteMemory
     */
    private void unlockNodeForLogin(PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory) {
        try {
            int endIndex = null != pathActionTask.getEndIndex() ? pathActionTask.getEndIndex() : 0;
            int startIndex = null != pathActionTask.getStartIndex() ? pathActionTask.getStartIndex() : 0;
            int orderNodesSize = pathActionTask.getOrderNodes().size();
            boolean activeGiveWayLock = formTemplateService.getParamValue(pathActionTask.getSiteId(), "All", "activeGiveWayLock", false);
            if (startIndex <= endIndex && endIndex < orderNodesSize) {
                for (int index = 0; index <= endIndex; index++) {
                    OrderNode orderNode = pathActionTask.getOrderNodes().get(index);
                    if (null == orderNode) {
                        rmsLogService.error(pathActionTask.getSiteId(), "小车[{}]任务[{}]第[{}]个OrderNode为空不能锁格",
                                pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), index);
                        break;
                    }

                    //之前锁住的格子需要看能不能解锁
                    if (index > 0) {
                        int lastIndex = index - 1;
                        OrderNode lastOrderNode = pathActionTask.getOrderNodes().get(lastIndex);
                        // 解锁通道路径标记和避让点
                        if (activeGiveWayLock) {
                            autoGiveWayService.unLockMarked(pathActionTask.getVehicleUniqueId(), lastOrderNode, orderNode);
                        } else {
                            autoResolveConflictService.unLockMarked(pathActionTask.getVehicleUniqueId(), lastOrderNode, orderNode, commonSiteMemory);
                        }
                        rmsLogService.debug(commonSiteMemory.getSiteId(),"任务[{}]小车[{}]拍急停登录解锁通道标记,解锁范围[{}]-[{}].",pathActionTask.getTaskId(), pathActionTask.getVehicleCode(),
                                lastOrderNode.getNodeId(), orderNode.getNodeId());
                    }
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel());
                    if (null != vehicleInfo && vehicleInfo.getCurrentNaviId().equals(orderNode.getNodeId())) {
                        break;
                    }
                }
            } else {
                autoResolveConflictService.clearVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory);
                rmsLogService.debug(commonSiteMemory.getSiteId(),"任务[{}]小车[{}]拍急停登录解锁通道标记,解锁所有通道标记.",pathActionTask.getTaskId(), pathActionTask.getVehicleCode());
            }
        } catch (Exception e) {
            rmsLogService.error(pathActionTask.getSiteId(), "任务[{}]小车[{}]拍急停登录解锁通道标记出现异常:{}", pathActionTask.getTaskId(), pathActionTask.getVehicleCode(), Util.getExceptionInfo(e));
        }
    }

    private void sendNoChange(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
        VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
        vehicleNoChangeDTO.setTaskId(taskId);
        vehicleNoChangeDTO.setSiteId(siteId);
        vehicleNoChangeDTO.setVehicleCode(vehicle.getVehicleCode());
        vehicleNoChangeDTO.setVehicleUniqueId(vehicleUniqueId);
        vehicleNoChangeDTO.setVehicleModel(vehicle.getVehicleModel());
        trafficTaskService.reExecuting(vehicleNoChangeDTO);
        rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}]: 锁格系统无任务需要重新计算路径, 发送Nochange [{}].",
                vehicle.getVehicleCode(), taskId, JsonUtils.toJson(vehicleNoChangeDTO));
    }

    /**
     * Node上所有Soft和Hard状态判断
     *
     * @param orderNode
     * @return 存在
     */
    private NodeActionStatus getNodeActionStatus(OrderNode orderNode) {
        if (null != orderNode && CollectionUtils.isNotEmpty(orderNode.getActions())) {
            boolean isAllFinished = true;
            for (VehicleAction vehicleAction : orderNode.getActions()) {
                if (!BlockingType.NONE.equals(vehicleAction.getBlockingType()) && !vehicleAction.isReleased()) {
                    return NodeActionStatus.UNRELEASED_SOFT_OR_HARD;
                }
                if (!BlockingType.NONE.equals(vehicleAction.getBlockingType()) && !ActionState.FINISHED.equals(vehicleAction.getActionState())) {
                    isAllFinished = false;
                }
            }
            if (!isAllFinished) {
                return NodeActionStatus.UNFINISHED_SOFT_OR_HARD;
            }
            return NodeActionStatus.FINISHED;
        } else {
            return NodeActionStatus.NO_ACTION;
        }
    }

    /**
     * 当前小车剩余的路径长度
     *
     * @param pathActionTask
     * @param startIndex
     * @param endNodeIndex
     * @return
     */
    private int lockedDistance(PathActionTask pathActionTask, int startIndex, int endNodeIndex) {
        int lockedDistance = 0;
        if (endNodeIndex > startIndex) {
            List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
            if (CollectionUtils.isNotEmpty(orderEdges)) {
                if (endNodeIndex < orderEdges.size()) {
                    for (int edgeIndex = startIndex; edgeIndex <= endNodeIndex; edgeIndex++) {
                        OrderEdge orderEdge = orderEdges.get(edgeIndex);
                        if (null != orderEdge && !ActionState.FINISHED.equals(orderEdge.getActionState()) && null != orderEdge.getDistance()) {
                            if(edgeIndex == startIndex) {
                                continue;
                            }
                            lockedDistance = lockedDistance + orderEdge.getDistance().intValue();
                        }
                    }
                }
            }
        }
        return lockedDistance;
    }

    /**
     * 当前vehicle开始寻找环形锁（包括头对头）
     *
     * @param lockNextConflictVehicleMap
     * @param vehicleUniqueId
     * @return
     */
    private List<LockNextConflictDTO> getCycle(Map<String, LockNextConflictDTO> lockNextConflictVehicleMap, String vehicleUniqueId) {
        List<LockNextConflictDTO> cycle = null;
        LockNextConflictDTO lockNextConflictDTO = lockNextConflictVehicleMap.get(vehicleUniqueId);
        if (null != lockNextConflictDTO) {
            cycle = new ArrayList<>();
            cycle.add(lockNextConflictDTO);

            String conflictVehicleUniqueId = lockNextConflictDTO.getConflictVehicleUniqueId();
            Map<String, String> vehicles = new NullSafeConcurrentMap<>();
            vehicles.put(vehicleUniqueId, conflictVehicleUniqueId);

            int size = lockNextConflictVehicleMap.size();
            for (int i = 0; i < size; i++) {
                LockNextConflictDTO lockNextConflict = lockNextConflictVehicleMap.get(conflictVehicleUniqueId);
                if (null != lockNextConflict) {
                    vehicles.put(conflictVehicleUniqueId, lockNextConflict.getConflictVehicleUniqueId());
                    if (vehicleUniqueId.equals(lockNextConflict.getConflictVehicleUniqueId())) {
                        cycle.add(lockNextConflict);
                        return cycle;
                    } else {
                        cycle.add(lockNextConflict);
                        conflictVehicleUniqueId = lockNextConflict.getConflictVehicleUniqueId();
                    }
                } else {
                    return null;
                }
            }
            return null;
        } else {
            return cycle;
        }
    }

    /**
     * 锁不住下一个点位时，尝试重新计算路径
     *
     * @param pathActionTask
     * @param trafficLockParam
     * @param lockFailedOrderNodeSequence
     * @param isBlockNext
     */
    private void doReExecuteEvent(PathActionTask pathActionTask, TrafficLockParam trafficLockParam, int lockFailedOrderNodeSequence, boolean isBlockNext, VehicleInfo vehicleInfo,
                                  CommonSiteMemory commonSiteMemory) {
        if (!trafficLockParam.isCanReExecute()){
            return;
        }
        if (lockFailedOrderNodeSequence > 0 && !pathActionTask.isAdapterReloadPath()) {
            OrderNode lastOrderNode = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence - 1);
            OrderNode lockFailed = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence);
            // 锁格没有锁住,尝试重算
            long currentTime = System.currentTimeMillis();
            boolean needReExecute = false;
            String avoidLocationId = null;
            if (ActionState.FINISHED.equals(lastOrderNode.getActionState()) && !lockFailed.isReleased()) {
                if (null == pathActionTask.getReExecuteSequence() || pathActionTask.getReExecuteTime() < 1) {
                    pathActionTask.setReExecuteSequence(lockFailedOrderNodeSequence - 1);
                    pathActionTask.setReExecuteTime(currentTime);
                    needReExecute = false;
                } else {
                    if (lockFailedOrderNodeSequence - 1 == pathActionTask.getReExecuteSequence().intValue()) {
                        if (currentTime - pathActionTask.getReExecuteTime() > trafficLockParam.getNoChangeTimeout()) {
                            needReExecute = true;
                        }
                    } else {
                        pathActionTask.setReExecuteSequence(lockFailedOrderNodeSequence - 1);
                        pathActionTask.setReExecuteTime(currentTime);
                        needReExecute = false;
                    }
                }
                if (null != lastOrderNode.getCellEventAction()) {
                    if (lastOrderNode.getCellEventAction().containsKey(ActionType.NoReExecute.toString())) {
                        needReExecute = false;
                    }
                    if (lastOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString()) && pathActionTask.getOrderNodes().size() > lockFailedOrderNodeSequence + 1) {
                        needReExecute = false;
                        if (trafficLockParam.isCanReExecuteInTunnel()) {
                            needReExecute = trafficGeometricService.tunnelCanReExecute(pathActionTask.getSiteId(), lastOrderNode, pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence));
                        }
                        // 无需避让方向
                        OrderNode lockOrderNode = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence);
                        OrderNode nextOrderNode = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence + 1);
                        if (null != lockOrderNode.getCellEventAction()) {
                            VehicleAction vehicleAction = lockOrderNode.getCellEventAction().get(ActionType.GiveWay.toString());
//                            VehicleAction lastVehicleAction = lastOrderNode.getCellEventAction().get(ActionType.GiveWay.toString());
                            if ((null != vehicleAction && null != vehicleAction.getActionId())) {
//                                    || (null != lastVehicleAction && null != lastVehicleAction.getActionId())) {
                                if (trafficLockParam.isActiveGiveWayLock()) {
                                    avoidLocationId = autoGiveWayService.getAvoidCellId(pathActionTask.getVehicleUniqueId(), lockOrderNode, lastOrderNode, nextOrderNode);
                                } else {
                                    avoidLocationId = autoResolveConflictService.getAvoidLocationId(pathActionTask.getVehicleUniqueId(), lockOrderNode, lastOrderNode, nextOrderNode, commonSiteMemory);
                                    rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]获取避让点[{}]",
                                            pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), avoidLocationId);
                                }
//                                if (null != lastVehicleAction && null != lastVehicleAction.getActionId()) {
//                                    avoidCellId = autoResolveConflictService.getAvoidCellIdAtAvoidCell(pathActionTask.getVehicleUniqueId(), lastOrderNode, lockOrderNode, commonSiteMemory);
//                                }
                                if (null == avoidLocationId) {
                                    needReExecute = false;
                                } else {
                                    needReExecute = true;
                                    isBlockNext = false;
                                }
                            }
                        }
                    }
                }
                if (null == lastOrderNode.getCellEventAction() || (!lastOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())
                        && !lastOrderNode.getCellEventAction().containsKey(ActionType.NoReExecute.toString()))) {
                    if (!autoResolveConflictService.isVehicleInTunnel(pathActionTask.getVehicleUniqueId(), commonSiteMemory)
                            && !autoResolveConflictService.isVehicleMarked(pathActionTask.getVehicleUniqueId(), commonSiteMemory)) {
                        needReExecute = true;
                    }
                }
            }
            if (!isBlockNext && pathActionTask.getReExecuteTime() < 1 && null == avoidLocationId) {
                pathActionTask.setReExecuteTime(currentTime);
            }
            if (currentTime - pathActionTask.getReExecuteTime() <= trafficLockParam.getNoChangeTimeout()) {
                needReExecute = false;

            }

            if (needReExecute) {
                if (null != vehicleInfo) {
                    LockCell lockCell= trafficGeometricService.getVehicleCurrentLockCell(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), vehicleInfo.getCurrentNaviId(), vehicleInfo.getId());
                    if (null != lockCell) {
                        LockCell circleLockCell = GSONUtil.GSON_C.fromJson(GSONUtil.GSON_C.toJson(lockCell), LockCell.class);
                        circleLockCell.setBoxType(BoxType.Circle);
                        circleLockCell.setLockLevel(LockLevel.BODY);
                        if (trafficGeometricService.canLockCircle(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), circleLockCell)) {
                        } else  {
                            return;
                        }
                    }
                }
                pathActionTask.setReExecuteSequence(lockFailedOrderNodeSequence - 1);
                pathActionTask.setReExecuteTime(System.currentTimeMillis());
                pathActionTask.setTaskStatus(TaskStatus.ReExecuting);
                OrderNode lockFailedOrderNode = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence);
                VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
                vehicleNoChangeDTO.setTaskId(pathActionTask.getTaskId());
                vehicleNoChangeDTO.setSiteId(pathActionTask.getSiteId());
                vehicleNoChangeDTO.setVehicleCode(pathActionTask.getVehicleCode());
                vehicleNoChangeDTO.setAvoidLocationId(avoidLocationId);
                vehicleNoChangeDTO.setCurrentLocationId(lastOrderNode.getNodePosition().getLocationId());
                vehicleNoChangeDTO.setNodeSequenceId(lastOrderNode.getSequenceId());
                vehicleNoChangeDTO.setNextLocationId(lockFailedOrderNode.getNodePosition().getLocationId());
                vehicleNoChangeDTO.setCurrentDirection(lastOrderNode.getTargetAngle());
                vehicleNoChangeDTO.setCurrentNDirection(lastOrderNode.getTargetNAngle());
                vehicleNoChangeDTO.setVehicleModel(pathActionTask.getVehicleModel());
                vehicleNoChangeDTO.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
                vehicleNoChangeDTO.setIsBlockNextCell(isBlockNext);
                vehicleNoChangeDTO.setOrderUpdateId(pathActionTask.getOrderUpdateId());
                if (null != vehicleInfo) {
                    // 清除所有锁系，保持当前锁格，删除改任务
                    rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务状态vehicleNoChangeDTO 删除其他位置锁格removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
                            vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());
                    trafficGeometricService.removeAllExceptCurrent(pathActionTask.getSiteId(), vehicleInfo, pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentNaviId(), false, commonSiteMemory);
                    trafficGeometricService.removeOtherLogic(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), pathActionTask.getVehicleUniqueId());
                }
                trafficTaskService.reExecuting(vehicleNoChangeDTO);
            }
        } else {
            if (lockFailedOrderNodeSequence == 0) {
                OrderNode failedOrderNode = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence);
                if (lockFailedOrderNodeSequence == 0 && null != failedOrderNode && failedOrderNode.getCellEventAction().containsKey(ActionType.NoParking.toString())
                        && pathActionTask.getOrderNodes().size() > lockFailedOrderNodeSequence + 1) {
                    boolean needReExecute = true;
                    long currentTime = System.currentTimeMillis();
                    if (pathActionTask.getReExecuteTime() < 1) {
                        pathActionTask.setReExecuteTime(currentTime);
                    }
                    if (currentTime - pathActionTask.getReExecuteTime() <= trafficLockParam.getNoChangeTimeout()) {
                        needReExecute = false;
                    }
                    if(needReExecute){
                        pathActionTask.setReExecuteSequence(lockFailedOrderNodeSequence - 1);
                        pathActionTask.setReExecuteTime(System.currentTimeMillis());
                        pathActionTask.setTaskStatus(TaskStatus.ReExecuting);
                        OrderNode lockFailedOrderNode = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence);
                        VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
                        vehicleNoChangeDTO.setTaskId(pathActionTask.getTaskId());
                        vehicleNoChangeDTO.setSiteId(pathActionTask.getSiteId());
                        vehicleNoChangeDTO.setVehicleCode(pathActionTask.getVehicleCode());
                        vehicleNoChangeDTO.setCurrentLocationId(vehicleInfo.getCurrentLocationId());
                        vehicleNoChangeDTO.setNodeSequenceId(0);
                        vehicleNoChangeDTO.setNextLocationId(lockFailedOrderNode.getNodePosition().getLocationId());
                        vehicleNoChangeDTO.setCurrentDirection(vehicleInfo.getDirection());
                        vehicleNoChangeDTO.setCurrentNDirection(vehicleInfo.getNaviDirection());
                        vehicleNoChangeDTO.setVehicleModel(pathActionTask.getVehicleModel());
                        vehicleNoChangeDTO.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
                        vehicleNoChangeDTO.setIsBlockNextCell(isBlockNext);
                        vehicleNoChangeDTO.setOrderUpdateId(pathActionTask.getOrderUpdateId());
                        if (null != vehicleInfo) {
                            // 清除所有锁系，保持当前锁格，删除改任务
                            rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务状态vehicleNoChangeDTO 删除其他位置锁格removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
                                    vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());
                            trafficGeometricService.removeAllExceptCurrent(pathActionTask.getSiteId(), vehicleInfo, pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentNaviId(), false, commonSiteMemory);
                            trafficGeometricService.removeOtherLogic(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), pathActionTask.getVehicleUniqueId());
                        }
                        trafficTaskService.reExecuting(vehicleNoChangeDTO);
                        return;
                    }
                }
            }
            if (lockFailedOrderNodeSequence == 0) {
                OrderNode failedOrderNode = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence);
                if (lockFailedOrderNodeSequence == 0 && null != failedOrderNode && failedOrderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString())
                        && pathActionTask.getOrderNodes().size() > lockFailedOrderNodeSequence + 1) {

                    OrderNode nextOrderNode = pathActionTask.getOrderNodes().get(lockFailedOrderNodeSequence + 1);
                    // 锁格没有锁住,尝试重算
                    long currentTime = System.currentTimeMillis();
                    boolean needReExecute = true;
                    String avoidLocationId = null;
                    if (ActionState.FINISHED.equals(failedOrderNode.getActionState()) || !failedOrderNode.isReleased()) {
                        VehicleAction failedVehicleAction = failedOrderNode.getCellEventAction().get(ActionType.GiveWay.toString());
                        if (null != failedVehicleAction && null != failedVehicleAction.getActionId()) {
                            avoidLocationId = autoResolveConflictService.getAvoidLocationIdAtAvoidCell(pathActionTask.getVehicleUniqueId(), failedOrderNode, nextOrderNode, commonSiteMemory);
                            rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]在GiveWay点[{}]重算获取避让点[{}]",
                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), failedOrderNode.getNodePosition().getLocationId(), avoidLocationId);
                        }
                    }
                    if (pathActionTask.getReExecuteTime() < 1) {
                        pathActionTask.setReExecuteTime(currentTime);
                    }
                    if (currentTime - pathActionTask.getReExecuteTime() <= trafficLockParam.getNoChangeTimeout()) {
                        needReExecute = false;

                    }

                    if (needReExecute && avoidLocationId != null) {
                        pathActionTask.setReExecuteSequence(lockFailedOrderNodeSequence - 1);
                        pathActionTask.setReExecuteTime(System.currentTimeMillis());
                        pathActionTask.setTaskStatus(TaskStatus.ReExecuting);
                        VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
                        vehicleNoChangeDTO.setTaskId(pathActionTask.getTaskId());
                        vehicleNoChangeDTO.setSiteId(pathActionTask.getSiteId());
                        vehicleNoChangeDTO.setVehicleCode(pathActionTask.getVehicleCode());
                        vehicleNoChangeDTO.setAvoidLocationId(avoidLocationId);
                        vehicleNoChangeDTO.setCurrentLocationId(failedOrderNode.getNodePosition().getLocationId());
                        vehicleNoChangeDTO.setNodeSequenceId(failedOrderNode.getSequenceId());
                        vehicleNoChangeDTO.setNextLocationId(nextOrderNode.getNodePosition().getLocationId());
                        vehicleNoChangeDTO.setCurrentDirection(failedOrderNode.getTargetAngle());
                        vehicleNoChangeDTO.setCurrentNDirection(failedOrderNode.getTargetNAngle());
                        vehicleNoChangeDTO.setVehicleModel(pathActionTask.getVehicleModel());
                        vehicleNoChangeDTO.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
                        vehicleNoChangeDTO.setIsBlockNextCell(isBlockNext);
                        vehicleNoChangeDTO.setOrderUpdateId(pathActionTask.getOrderUpdateId());
                        if (null != vehicleInfo) {
                            // 清除所有锁系，保持当前锁格，删除改任务
                            rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务状态lockFailedOrderNodeSequence 删除其他位置锁格removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
                                    vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());
                            trafficGeometricService.removeAllExceptCurrent(pathActionTask.getSiteId(), vehicleInfo, pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentNaviId(), false, commonSiteMemory);
                            trafficGeometricService.removeOtherLogic(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), pathActionTask.getVehicleUniqueId());
                        }
                        trafficTaskService.reExecuting(vehicleNoChangeDTO);
                    }
                }
            }
        }
    }

    /**
     * 锁格失败判断是否需要在上一个完成任务
     * @param pathActionTask
     * @param lockFailedNode
     */
    public void lockFailedCheckFinish(PathActionTask pathActionTask,OrderNode lockFailedNode){
        if(lockFailedNode.getSequenceId() > 0 && !CollectionUtils.isEmpty(lockFailedNode.getActions()) && pathActionTask.getOrderNodes() != null && lockFailedNode.getSequenceId().intValue() == pathActionTask.getOrderNodes().size()-1){
            int lastSequence = lockFailedNode.getSequenceId()-1;
            OrderNode orderNode = pathActionTask.getOrderNodes().get(lastSequence);
            if(orderNode.isReleased()){
                boolean flag = false;
                List<VehicleAction> vehicleActions = lockFailedNode.getActions();
                for(VehicleAction vehicleAction : vehicleActions){
                    if(vehicleAction.getActionType().contains("LockFinishAction")){
                        flag = true;
                        vehicleAction.setActionParameters(Collections.singletonList(new ActionParameter("finishLocation", lockFailedNode.getNodePosition().getLocationId())));
                    }
                }
                if(flag){
                    for(VehicleAction vehicleAction : vehicleActions){
                        if(vehicleAction.getLockLevelMap() != null){
                            //锁格position需要切换
                            for(LockCell lockCell : vehicleAction.getLockLevelMap().values()){
                                lockCell.setNodeId(orderNode.getNodeId());
                                lockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                                lockCell.getGeoModel().setPosition(new Position(orderNode.getNodePosition()));
                            }
                        }
                    }
                    if(CollectionUtils.isEmpty(orderNode.getActions())){
                        orderNode.setActions(vehicleActions);
                    }else{
                        orderNode.getActions().addAll(vehicleActions);
                    }
                    orderNode.setActionState(null);
                    orderNode.setFinishTime(0);
                    pathActionTask.getOrderNodes().remove(lockFailedNode.getSequenceId().intValue());
                }
            }
        }
    }

    /**
     * 批量锁格，可能会出现跨楼层的批量锁格
     * @param batchLockNodes
     * @param pathActionTask
     * @param trafficLockParam
     * @param vehicleInfo
     * @param commonSiteMemory
     * @return
     */
    public int batchLockOrderNodes(List<BatchLockNode> batchLockNodes,PathActionTask pathActionTask,TrafficLockParam trafficLockParam,VehicleInfo vehicleInfo,CommonSiteMemory commonSiteMemory){
        LockRes lockRes = null;
        int isLockUpdate = -1;
        for(int i = 0;i <  batchLockNodes.size();i++){
            BatchLockNode batchLockNode = batchLockNodes.get(i);
            lockRes = trafficGeometricService.lockOrderNodes(pathActionTask.getSiteId(), batchLockNode.getAreaCode(),
                    pathActionTask, batchLockNode.getOrderNodeList(), trafficLockParam.getLockNextConflictVehicleMap(), trafficLockParam);
            isLockUpdate = lockRes.getCode();
            if(isLockUpdate == 0){
                if(i < batchLockNodes.size()-1){
                    OrderNode batchNode = batchLockNode.getOrderNodeList().get(batchLockNode.getOrderNodeList().size()-1);
                    int nodeSequenceId = lockRes.getOrderStep().getSequenceId();
                    int lockActionSequenceId = lockRes.getOrderStep().getActionSequenceId();
                    if(nodeSequenceId < batchNode.getSequenceId()){
                        //批量锁格未锁到最后一个点位
                        isLockUpdate = -1;
                    }else{
                        if(batchNode.getActions() != null && batchNode.getActions().size() - 1 > lockActionSequenceId){
                            //动作未锁中
                            isLockUpdate = -1;
                        }
                    }
                }
            }
            if(isLockUpdate != 0){
                //解除之前的orderNode
                for(int j = 0;j <= i;j++){
                    BatchLockNode batchRemoveNode = batchLockNodes.get(j);
                    trafficGeometricService.unlockOrderNodes(pathActionTask.getSiteId(), vehicleInfo.getId(), vehicleInfo.getCurrentLocationId(), batchRemoveNode.getOrderNodeList(), pathActionTask.getTaskId());
                }
                break;
            }
        }
        if(isLockUpdate == 0){
            commonSiteMemory.nextLockCell.remove(pathActionTask.getVehicleUniqueId());
            if (null != lockRes.getOrderStep()) {
                int nodeSequenceId = lockRes.getOrderStep().getSequenceId();
                int lockActionSequenceId = lockRes.getOrderStep().getActionSequenceId();
                rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]任务[{}]:批量锁成功 NodeSequence [{}] ActionSequence [{}]锁格成功: [{}]",
                        pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), nodeSequenceId, lockActionSequenceId, Util.GSON.toJson(lockRes));
                for(int j = batchLockNodes.get(0).getOrderNodeList().get(0).getSequenceId();j <= nodeSequenceId;j++){
                    OrderNode batchNode = pathActionTask.getOrderNodes().get(j);
                    if (null != batchNode && batchNode.getSequenceId().intValue() <= nodeSequenceId) {
                        batchNode.setReleased(true);
                        batchNode.setReleaseTime(System.currentTimeMillis());
                        if (null != batchNode.getActions()) {
                            int actionSize = batchNode.getActions().size();
                            int lockSize = actionSize - 1;
                            if (batchNode.getSequenceId().intValue() == nodeSequenceId) {
                                lockSize = lockActionSequenceId;
                            }
                            boolean isLastActionReleased = false;
                            for (int i = 0; i < actionSize; i++) {
                                VehicleAction vehicleAction = batchNode.getActions().get(i);
                                if (i <= lockSize) {
                                    vehicleAction.setReleased(true);
                                    vehicleAction.setReleaseTime(System.currentTimeMillis());
                                    isLastActionReleased = true;
                                } else {
                                    if (CollectionUtils.isNotEmpty(vehicleAction.getLevels())
                                            && AdapterType.VEHICLE.equals(vehicleAction.getAdapterType())
                                            && !ActionType.Finish.toString().equalsIgnoreCase(vehicleAction.getActionType())
                                            && !ActionType.Charge.toString().equalsIgnoreCase(vehicleAction.getActionType())
                                            && !ActionType.Fetch.toString().equalsIgnoreCase(vehicleAction.getActionType())
                                            && !ActionType.Put.toString().equalsIgnoreCase(vehicleAction.getActionType())) {
                                        if (null == vehicleAction.getLockLevelMap() || vehicleAction.getLockLevelMap().isEmpty()) {
                                        } else {
                                            break;
                                        }
                                    }
                                    vehicleAction.setReleased(true);
                                    vehicleAction.setReleaseTime(System.currentTimeMillis());
                                    isLastActionReleased = true;
                                }
                            }
                        }
                        if (nodeSequenceId > 0) {
                            List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
                            int edgeIndex = batchNode.getSequenceId() - 1;
                            if (CollectionUtils.isNotEmpty(orderEdges) && edgeIndex < orderEdges.size() && edgeIndex >= 0) {
                                orderEdges.get(edgeIndex).setReleased(true);
                                if (null != orderEdges.get(edgeIndex).getActions()) {
                                    for (VehicleAction vehicleAction : orderEdges.get(edgeIndex).getActions()) {
                                        vehicleAction.setReleased(true);
                                        vehicleAction.setReleaseTime(System.currentTimeMillis());
                                    }
                                }
                            }
                        }
                    }
                }

                if (null != pathActionTask.getEndIndex() && null != pathActionTask.getEndActionIndex()) {
                    boolean isNeedUpdateEnd = false;
                    if (pathActionTask.getEndIndex().intValue() < nodeSequenceId) {
                        isNeedUpdateEnd = true;
                    } else if (pathActionTask.getEndIndex().intValue() == nodeSequenceId) {
                        if (pathActionTask.getEndActionIndex().intValue() < lockActionSequenceId) {
                            isNeedUpdateEnd = true;
                        } else {
                            isNeedUpdateEnd = false;
                        }
                    } else {
                        isNeedUpdateEnd = false;
                    }
                    if (isNeedUpdateEnd) {
                        pathActionTask.setEndIndex(lockRes.getOrderStep().getSequenceId());
                        pathActionTask.setEndActionIndex(lockRes.getOrderStep().getActionSequenceId());
                    }
                } else {
                    pathActionTask.setEndIndex(lockRes.getOrderStep().getSequenceId());
                    pathActionTask.setEndActionIndex(lockRes.getOrderStep().getActionSequenceId());
                }
            } else {
            }
        }else{
            isLockUpdate = -1;
        }
        return isLockUpdate;
    }
}
