package com.dao.traffic;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ActionType;
import com.dao.entity.lock.LockCell;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.memory.CommonSiteMemory;
import com.dao.scene.custom.AbstractResourceService;
import com.dao.tasklog.LogLevel;
import com.dao.traffic.dto.MarkedRelation;
import com.dao.traffic.dto.TrafficLockParam;
import com.dao.traffic.log.RunningLogService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.JsonUtils;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 路径锁格通道标记服务
 *
 * @author：AlexTian
 * @date: 2022/08/04
 */
@Slf4j
@Service
public class AutoResolveConflictService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TrafficGeometricService trafficGeometricService;

    @Autowired
    private RunningLogService runningLogService;

    @Autowired
    private AbstractResourceService abstractResourceService;
//
//    public static Map<String, Map<String, MarkedRelation>> vehiclePreLockedMap = new NullSafeConcurrentMap<>();

    public boolean markVehiclePath(PathActionTask pathActionTask, OrderNode lockOrderNode, Map<String, PathActionTask> pathActionTaskMap, CommonSiteMemory commonSiteMemory, TrafficLockParam trafficLockParam) {
        if (null != lockOrderNode.getCellEventAction() && lockOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
            List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
            if (CollectionUtils.isNotEmpty(orderNodes)) {
                int orderNodeSize = orderNodes.size();
                int sequenceId = lockOrderNode.getSequenceId();
                String lockLocationId = lockOrderNode.getNodePosition().getLocationId();
                String vehicleUniqueId = pathActionTask.getVehicleUniqueId();

                // 通道锁功能: 判断通道锁是否可以用，可用就继续锁格
                VehicleAction tunnelVehicleAction = lockOrderNode.getCellEventAction().get(ActionType.Tunnel.toString());
                String tunnel = tunnelVehicleAction.getActionId();
                boolean canUseTunnel = checkTunnelVehicleCount(vehicleUniqueId, pathActionTask, tunnel,
                        lockOrderNode, commonSiteMemory.tunnelVehicleMap);
                if (!canUseTunnel) {
                    return false;
                }

                Map<String, MarkedRelation> pathDTOMap = commonSiteMemory.vehiclePreLockedMap.get(vehicleUniqueId);
                if (null == pathDTOMap) {
                    pathDTOMap = new HashMap<>();
                    commonSiteMemory.vehiclePreLockedMap.put(vehicleUniqueId, pathDTOMap);
                }

                Map<String, MarkedRelation> needMarkPathDTOMap = new HashMap<>();
                Map<String, MarkedRelation> giveWayMarkPathDTOMap = new HashMap<>();

                String useGiveWayLocationId =  null;
                String useAvoidLocationId =  null;
                String giveWayRelation =  null;
                for (int index = sequenceId; index < orderNodeSize; index++) {
                    OrderNode orderNode = orderNodes.get(index);
                    String lastLocationId = null;
                    OrderNode lastOrderNode = null;
                    if (index > 0) {
                        lastOrderNode = orderNodes.get(index - 1);
                        lastLocationId = lastOrderNode.getNodePosition().getLocationId();
                    } else {
                        continue;
                    }

                    boolean isTargetCell = false;
                    if (index + 1 == orderNodeSize) {
                        isTargetCell = true;
                    }

                    String locationId = orderNode.getNodePosition().getLocationId();

                    String nextLocationId = null;
                    if (index + 1 < orderNodeSize) {
                        OrderNode nextOrderNode = orderNodes.get(index + 1);
                        nextLocationId = nextOrderNode.getNodePosition().getLocationId();

                        if (null != nextOrderNode.getCellEventAction() && nextOrderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString())
                                && sequenceId == nextOrderNode.getSequenceId()) {
                            MarkedRelation pathDTO = new MarkedRelation(orderNode.getSequenceId(), locationId, null, null, nextLocationId,
                                    lastLocationId, null, isTargetCell);
                            giveWayMarkPathDTOMap.put(getRelation(locationId, nextLocationId), pathDTO);
                            if (!pathDTOMap.containsKey(getRelation(locationId, nextLocationId)) && (ActionState.FINISHED.equals(orderNode.getActionState()) || index == 0)) {
                                pathDTOMap.putAll(giveWayMarkPathDTOMap);
                            }
                        }
                    }

                    String avoidRelation = null;
                    if (null != orderNode.getCellEventAction() && orderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString())) {
                        VehicleAction vehicleAction = orderNode.getCellEventAction().get(ActionType.GiveWay.toString());
                        String avoidLocationId = vehicleAction.getActionId();
                        if (null != avoidLocationId && avoidLocationId.equals(nextLocationId)) {
                            useGiveWayLocationId = locationId;
                            useAvoidLocationId = avoidLocationId;
                        }
                        giveWayRelation = getRelation(locationId, nextLocationId);
                        if (null != avoidLocationId && null != locationId) {
                            avoidRelation = getRelation(avoidLocationId, locationId);
                        }

                        if (sequenceId == orderNode.getSequenceId()) {
                            MarkedRelation pathDTO = new MarkedRelation(orderNode.getSequenceId(), lastLocationId, null, null, nextLocationId,
                                    null, null, isTargetCell);
                            giveWayMarkPathDTOMap.put(getRelation(lastLocationId, locationId), pathDTO);
                            if (!pathDTOMap.containsKey(getRelation(lastLocationId, locationId)) && null != lastOrderNode && ActionState.FINISHED.equals(lastOrderNode.getActionState())) {
                                pathDTOMap.putAll(giveWayMarkPathDTOMap);
                            }
                        }
                    }
                    if (!locationId.equals(useGiveWayLocationId) && !locationId.equals(useAvoidLocationId)) {
                        useGiveWayLocationId = null;
                        useAvoidLocationId = null;
                        giveWayRelation = null;
                    }
                    MarkedRelation pathDTO = new MarkedRelation(orderNode.getSequenceId(), locationId, useAvoidLocationId, useGiveWayLocationId, nextLocationId,
                            lastLocationId, giveWayRelation, isTargetCell);
                    List<String> vehicleUniqueIds = lockCellWithDirection(vehicleUniqueId, pathDTO, pathActionTask, orderNode,
                            pathActionTaskMap, avoidRelation, commonSiteMemory);
                    if (CollectionUtils.isNotEmpty(vehicleUniqueIds)) {
                        needMarkPathDTOMap = new HashMap<>();
                        rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]提前标记通道锁失败,通道[{}]冲突小车[{}]",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), tunnel, JsonUtils.toJson(vehicleUniqueIds));
                        runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_PRELOCK_TUNNEL_CONFLICT,
                                Arrays.asList(pathActionTask.getTaskId(), tunnel, JsonUtils.toJson(vehicleUniqueIds)), null);
                        if (trafficLockParam.isDriveAway()) {
                            for (String vId : vehicleUniqueIds) {
                                VehicleInfo confVehicle = commonSiteMemory.getVehicleInfoMap().get(vId);
                                if (null != confVehicle) {
                                    VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(confVehicle.getVehicleCode(), confVehicle.getVehicleModel());
                                    if (null == commonSiteMemory.getVehicleCurrentTaskId(confVehicle.getVehicleCode(), confVehicle.getVehicleModel()) && null != vehicleWorkStatusDTO && VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus())) {
                                        abstractResourceService.driveAway(commonSiteMemory,pathActionTask.getVehicleCode(), orderNode.getNodePosition().getLocationId(), commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId()),null);
                                    }
                                }
                            }
                        }
                        break;
                    } else {
                        needMarkPathDTOMap.put(getRelation(lastLocationId, locationId), pathDTO);
                    }
                    if (null == orderNode.getCellEventAction()) {
                        break;
                    } else {
                        if (!orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
                            break;
                        } else {
                            if (orderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString()) && index >= sequenceId + 1) {
                                break;
                            } else {

                            }
                        }
                    }
                }

                // 标记成功的直接返回可以锁格, 如果已经标记的是避让点，则下一个点位也要标记过才能锁格
                if (lockOrderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString())) {
                    if (sequenceId + 1 < orderNodeSize) {
                        OrderNode nextLockOrderNode = orderNodes.get(sequenceId + 1);
                        String nextLockLocationId = nextLockOrderNode.getNodePosition().getLocationId();
                        if (pathDTOMap.containsKey(getRelation(lockLocationId, nextLockLocationId))
                                || needMarkPathDTOMap.containsKey(getRelation(lockLocationId, nextLockLocationId))
                                || giveWayMarkPathDTOMap.containsKey(getRelation(lockLocationId, nextLockLocationId))) {
                            pathDTOMap.putAll(needMarkPathDTOMap);
                            pathDTOMap.putAll(giveWayMarkPathDTOMap);
                            return true;
                        } else {
                            rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]标记通道锁失败,当前准备锁[{}]",
                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), lockOrderNode.getNodePosition().getLocationId());
//                            runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
//                                    MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_PRELOCK_TUNNEL,
//                                    Arrays.asList(pathActionTask.getTaskId(), JsonUtils.toJson(lockOrderNode)), null);
                            return false;
                        }
                    } else {
                        //TODO 目标点就是避让点 先标记成功，有问题后面再解决冲突
                        pathDTOMap.putAll(needMarkPathDTOMap);
                        pathDTOMap.putAll(giveWayMarkPathDTOMap);
                        return true;
                    }
                } else {
                    if (sequenceId > 0) {
                        OrderNode beforeLockOrderNode = orderNodes.get(sequenceId - 1);
                        String beforeLockLocationId = beforeLockOrderNode.getNodePosition().getLocationId();
                        if (pathDTOMap.containsKey(getRelation(beforeLockLocationId, lockLocationId))
                                || needMarkPathDTOMap.containsKey(getRelation(beforeLockLocationId, lockLocationId))
                                || giveWayMarkPathDTOMap.containsKey(getRelation(beforeLockLocationId, lockLocationId))) {
                            pathDTOMap.putAll(needMarkPathDTOMap);
                            pathDTOMap.putAll(giveWayMarkPathDTOMap);
                            return true;
                        } else {
                            rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]标记通道锁失败,当前准备锁[{}]",
                                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), lockOrderNode.getNodePosition().getLocationId());
//                            runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
//                                    MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_PRELOCK_TUNNEL,
//                                    Arrays.asList(pathActionTask.getTaskId(), JsonUtils.toJson(lockOrderNode)), null);
                            return false;
                        }
                    } else {
                        pathDTOMap.putAll(needMarkPathDTOMap);
                        pathDTOMap.putAll(giveWayMarkPathDTOMap);
                        return true;
                    }
                }
            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    /**
     * 标记小车路径，如果有路径冲突的车辆则返回冲突车辆列表
     *
     * @param vehicleUniqueId
     * @param pathDTO
     * @return
     */
    private List<String> lockCellWithDirection(String vehicleUniqueId, MarkedRelation pathDTO, PathActionTask pathActionTask,
                                               OrderNode orderNode, Map<String, PathActionTask> pathActionTaskMap, String avoidRelation,
                                               CommonSiteMemory commonSiteMemory) {
        String nextRelation = pathDTO.getNextRelation();
        String nextConflictRelation = pathDTO.getNextConflictRelation();
        String beforeRelation = pathDTO.getBeforeRelation();
        String beforeConflictRelation = pathDTO.getBeforeConflictRelation();

        Iterator<Map.Entry<String, Map<String, MarkedRelation>>> entryIterator = commonSiteMemory.vehiclePreLockedMap.entrySet().iterator();
        List<String> conflictVehicles = new ArrayList<>();
        List<String> conflictRelations = new ArrayList<>();
        List<String> sameRelations = new ArrayList<>();
        while (entryIterator.hasNext()) {
            Map.Entry<String, Map<String, MarkedRelation>> entry = entryIterator.next();
            Map<String, MarkedRelation> vehicleLockedCellMap = entry.getValue();
            if (null != vehicleLockedCellMap ) {
                if (vehicleUniqueId.equals(entry.getKey())) {
                    if (!sameRelations.contains(entry.getKey())) {
                        sameRelations.add(entry.getKey());
                    }
                } else {
                    if (vehicleLockedCellMap.containsKey(beforeRelation) || vehicleLockedCellMap.containsKey(nextRelation)) {
                        if (!sameRelations.contains(entry.getKey())) {
                            sameRelations.add(entry.getKey());
                        }

                        MarkedRelation beforeMarkedRelation = vehicleLockedCellMap.get(beforeRelation);
                        if (null != beforeMarkedRelation && null != beforeMarkedRelation.getIsTargetCell() && beforeMarkedRelation.getIsTargetCell()) {
                            if (!conflictVehicles.contains(entry.getKey())) {
                                conflictVehicles.add(entry.getKey());
                            }
                        }
                        MarkedRelation nextMarkedRelation = vehicleLockedCellMap.get(nextRelation);
                        if (null != nextMarkedRelation && null != nextMarkedRelation.getIsTargetCell() && nextMarkedRelation.getIsTargetCell()) {
                            if (!conflictVehicles.contains(entry.getKey())) {
                                conflictVehicles.add(entry.getKey());
                            }
                        }
                    }

                    if (vehicleLockedCellMap.containsKey(beforeConflictRelation)) {
                        if (!conflictVehicles.contains(entry.getKey())) {
                            conflictVehicles.add(entry.getKey());
                        }
                    }
                    if (vehicleLockedCellMap.containsKey(nextConflictRelation)) {
                        if (null != orderNode.getCellEventAction() && orderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString())) {
                            if (!conflictRelations.contains(entry.getKey())) {
                                conflictRelations.add(entry.getKey());
                            }
                        } else {
                            if (!conflictVehicles.contains(entry.getKey())) {
                                conflictVehicles.add(entry.getKey());
                            }
                        }

                    }
                    if (null != avoidRelation && vehicleLockedCellMap.containsKey(avoidRelation)) {
                        MarkedRelation sameMarkedRelation = vehicleLockedCellMap.get(avoidRelation);
                        if (null != sameMarkedRelation && nextRelation.equals(sameMarkedRelation.getGiveWayRelation())) {
                            if (!sameRelations.contains(entry.getKey())) {
                                sameRelations.add(entry.getKey());
                            }
                            if (!conflictVehicles.contains(entry.getKey())) {
                                conflictVehicles.add(entry.getKey());
                            }
                        }
                    }
                }
            }
        }
        if (conflictRelations.size() > 1 && sameRelations.size() > 1) {
            conflictVehicles.addAll(conflictRelations);
        }
        canMarkLockedCellId(pathActionTask.getSiteId(), vehicleUniqueId, orderNode, pathActionTaskMap, pathDTO.getLastLocationId(), conflictVehicles, sameRelations, commonSiteMemory.vehiclePreLockedMap);
        return conflictVehicles;
    }

    /**
     * 标记小车通道已分配的cellId
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param orderNode
     * @param pathActionTaskMap
     * @param lastLocationId
     * @param conflictVehicles
     * @param sameRelations
     */
    private void canMarkLockedCellId(Integer siteId, String vehicleUniqueId, OrderNode orderNode,
                                      Map<String, PathActionTask> pathActionTaskMap, String lastLocationId,
                                     List<String> conflictVehicles, List<String> sameRelations, Map<String, Map<String, MarkedRelation>> vehiclePreLockedMap) {
        LockCell lockCell = trafficGeometricService.getLockVehicleUniqueId(siteId, orderNode.getAreaCode(), orderNode.getNodeId(), vehicleUniqueId);
        if (null != lockCell) {
            String lockVehicleUniqueId = lockCell.getVehicleUniqueId();
            // 标记的点位被其他车锁，需要等待其他车先标记
            if (!vehiclePreLockedMap.containsKey(lockVehicleUniqueId)) {
                conflictVehicles.add(lockVehicleUniqueId);
            } else {
                Map<String, MarkedRelation> map = vehiclePreLockedMap.get(lockVehicleUniqueId);
                if (null == map || map.isEmpty()) {
                    conflictVehicles.add(lockVehicleUniqueId);
                }
            }

            if (!sameRelations.contains(lockVehicleUniqueId)) {
                PathActionTask lockPathActionTask = pathActionTaskMap.get(lockVehicleUniqueId);
                if (null != lockPathActionTask && null != lockPathActionTask.getOrderNodes()) {
                    if (!TaskStatus.New.equals(lockPathActionTask.getTaskStatus()) && !TaskStatus.Executing.equals(lockPathActionTask.getTaskStatus())) {
                        conflictVehicles.add(lockVehicleUniqueId);
                    }
                    List<OrderNode> orderNodes = lockPathActionTask.getOrderNodes();
                    if (CollectionUtils.isNotEmpty(orderNodes) && null != lockCell.getNodeSequence() && orderNodes.size() > lockCell.getNodeSequence()) {
                        if (orderNodes.size() > lockCell.getNodeSequence() + 1) {
                            OrderNode nextNode = orderNodes.get(lockCell.getNodeSequence() + 1);
                            if (nextNode.getNodePosition().getLocationId().equals(lastLocationId)) {
                                conflictVehicles.add(lockVehicleUniqueId);
                            }
                        } else {
                            conflictVehicles.add(lockVehicleUniqueId);
                        }
                    } else {
                        conflictVehicles.add(lockVehicleUniqueId);
                    }
                } else {
                    conflictVehicles.add(lockVehicleUniqueId);
                }
            }
        }
    }

    /**
     *
     * 根据当前避让点标记情况获取避让路径，寻找适合避让的车辆进行避让
     *
     * @param vehicleUniqueId
     * @param giveWayOrderNode
     * @param lastOrderNode
     * @param nextOrderNode
     * @return
     */
    public String getAvoidLocationId(String vehicleUniqueId, OrderNode giveWayOrderNode, OrderNode lastOrderNode, OrderNode nextOrderNode,
                                  CommonSiteMemory commonSiteMemory) {
        if (null != giveWayOrderNode && null != giveWayOrderNode.getNodePosition() && null != giveWayOrderNode.getNodePosition().getLocationId()
                && null != lastOrderNode && null != lastOrderNode.getNodePosition() && null != lastOrderNode.getNodePosition().getLocationId()
                && null != nextOrderNode && null != nextOrderNode.getNodePosition() && null != nextOrderNode.getNodePosition().getLocationId()) {
            String giveWayLocationId = giveWayOrderNode.getNodePosition().getLocationId();
            String nextLocationId = nextOrderNode.getNodePosition().getLocationId();
            String lastLocationId = lastOrderNode.getNodePosition().getLocationId();

            String avoidLocationId = null;
            if (null != giveWayOrderNode.getCellEventAction()) {
                VehicleAction vehicleAction = giveWayOrderNode.getCellEventAction().get(ActionType.GiveWay.toString());
                if (null != vehicleAction && null != vehicleAction.getActionId()) {
                    avoidLocationId = vehicleAction.getActionId();
                }
            }

            if (null != avoidLocationId) {
                String avoidRelation = getRelation(avoidLocationId, giveWayLocationId);
                Iterator<Map.Entry<String, Map<String, MarkedRelation>>> entryIterator = commonSiteMemory.vehiclePreLockedMap.entrySet().iterator();
                String conflictRelation = getRelation(nextLocationId, giveWayLocationId);
                String sameRelation = getRelation(lastLocationId, giveWayLocationId);
                List<String> conflictVehicles = new ArrayList<>();
                List<String> sameRelationVehicles = new ArrayList<>();
                while (entryIterator.hasNext()) {
                    Map.Entry<String, Map<String, MarkedRelation>> entry = entryIterator.next();
                    Map<String, MarkedRelation> vehicleLockedCellMap = entry.getValue();
                    if (null != vehicleLockedCellMap ) {
                        MarkedRelation avoidMarkedRelation = vehicleLockedCellMap.get(avoidRelation);
                        if (null != avoidMarkedRelation) {
                           String avoidVehicle = entry.getKey();
                           if (!vehicleUniqueId.equals(avoidVehicle)) {
                               return null;
                           }
                        }
                        if (vehicleLockedCellMap.containsKey(conflictRelation)) {
                            if (!conflictVehicles.contains(entry.getKey())) {
                                conflictVehicles.add(entry.getKey());
                            }
                        }
                        if (vehicleLockedCellMap.containsKey(sameRelation)) {
                            if (!sameRelationVehicles.contains(entry.getKey())) {
                                sameRelationVehicles.add(entry.getKey());
                            }
                        }
                    }
                }

                if (sameRelationVehicles.size() > 1) {
                    return null;
                } else if (sameRelationVehicles.size() == 1) {
                    if (CollectionUtils.isNotEmpty(conflictVehicles)) {
                        for (String vId : conflictVehicles) {
                            Map<String, MarkedRelation> markedRelationMap = commonSiteMemory.vehiclePreLockedMap.get(vId);
                            if (null != markedRelationMap) {
                                MarkedRelation cMarkedRelation = markedRelationMap.get(conflictRelation);
                                MarkedRelation gMarkedRelation = markedRelationMap.get(getRelation(giveWayLocationId, avoidLocationId));
                                MarkedRelation aMarkedRelation = markedRelationMap.get(getRelation(avoidLocationId, giveWayLocationId));
                                if ((null != cMarkedRelation && null != cMarkedRelation.getAvoidLocationId())
                                        || (null != gMarkedRelation && null != gMarkedRelation.getAvoidLocationId())
                                        || (null != aMarkedRelation && null != aMarkedRelation.getAvoidLocationId())) {
                                    return null;
                                }
                            }
                        }
                    } else {
                        return null;
                    }
                }

                Map<String, MarkedRelation> markedRelationMap = commonSiteMemory.vehiclePreLockedMap.get(vehicleUniqueId);
                if (null == markedRelationMap) {
                    markedRelationMap = new HashMap<>();
                    commonSiteMemory.vehiclePreLockedMap.put(vehicleUniqueId, markedRelationMap);
                }
                MarkedRelation markedRelation = new MarkedRelation(giveWayOrderNode.getSequenceId(), giveWayLocationId, avoidLocationId, giveWayLocationId, nextLocationId,
                        lastLocationId, getRelation(giveWayLocationId, nextLocationId), false);
                markedRelationMap.put(sameRelation, markedRelation);

                MarkedRelation markedRelation2 = new MarkedRelation(giveWayOrderNode.getSequenceId(), avoidLocationId, avoidLocationId, giveWayLocationId, giveWayLocationId,
                        giveWayLocationId, getRelation(giveWayLocationId, nextLocationId), false);
                markedRelationMap.put(avoidRelation, markedRelation2);
                return avoidLocationId;
            } else {
                return null;
            }
        }
        return null;
    }

    /**
     *
     * 根据当前避让点标记情况获取避让路径，寻找适合避让的车辆进行避让
     *
     * @param vehicleUniqueId
     * @param giveWayOrderNode
     * @param nextOrderNode
     * @return
     */
    public String getAvoidLocationIdAtAvoidCell(String vehicleUniqueId, OrderNode giveWayOrderNode, OrderNode nextOrderNode,
                                  CommonSiteMemory commonSiteMemory) {
        if (null != giveWayOrderNode && null != giveWayOrderNode.getNodePosition() && null != giveWayOrderNode.getNodePosition().getLocationId()
                && null != nextOrderNode && null != nextOrderNode.getNodePosition() && null != nextOrderNode.getNodePosition().getLocationId()) {
            String giveWayLocationId = giveWayOrderNode.getNodePosition().getLocationId();
            String nextLocationId = nextOrderNode.getNodePosition().getLocationId();

            String avoidStringId = null;
            if (null != giveWayOrderNode.getCellEventAction()) {
                VehicleAction vehicleAction = giveWayOrderNode.getCellEventAction().get(ActionType.GiveWay.toString());
                if (null != vehicleAction && null != vehicleAction.getActionId()) {
                    avoidStringId = vehicleAction.getActionId();
                }
            }

            if (null != avoidStringId && !isAvoidCellOccupied(avoidStringId, giveWayLocationId, vehicleUniqueId, commonSiteMemory, giveWayOrderNode.getAreaCode())) {
                String avoidRelation = getRelation(avoidStringId, giveWayLocationId);

                Map<String, MarkedRelation> markedRelationMap = commonSiteMemory.vehiclePreLockedMap.get(vehicleUniqueId);
                if (null == markedRelationMap) {
                    markedRelationMap = new HashMap<>();
                    commonSiteMemory.vehiclePreLockedMap.put(vehicleUniqueId, markedRelationMap);
                }

                MarkedRelation markedRelation2 = new MarkedRelation(giveWayOrderNode.getSequenceId(), avoidStringId, avoidStringId, giveWayLocationId, giveWayLocationId,
                        giveWayLocationId, getRelation(giveWayLocationId, nextLocationId), false);
                markedRelationMap.put(avoidRelation, markedRelation2);
                return avoidStringId;
            } else {
                return null;
            }
        }
        return null;
    }

    public void unLockMarked(String vehicleUniqueId, OrderNode startOrderNode, OrderNode endOrderNode, CommonSiteMemory commonSiteMemory) {
        Map<String, MarkedRelation> markedRelationMap = commonSiteMemory.vehiclePreLockedMap.get(vehicleUniqueId);
        if (null != markedRelationMap) {
            if (null != startOrderNode && null != startOrderNode.getNodePosition() && null != startOrderNode.getNodePosition().getLocationId()
                    && null != endOrderNode && null != endOrderNode.getNodePosition() && null != endOrderNode.getNodePosition().getLocationId()) {
                String startLocationId = startOrderNode.getNodePosition().getLocationId();
                String endLocationId = endOrderNode.getNodePosition().getLocationId();
                String key = getRelation(startLocationId, endLocationId);
                markedRelationMap.remove(key);
            }
        }
    }

    public void clearVehicleMarked(String vehicleUniqueId, CommonSiteMemory commonSiteMemory) {
        if (null != commonSiteMemory.vehiclePreLockedMap && commonSiteMemory.vehiclePreLockedMap.containsKey(vehicleUniqueId)) {
            commonSiteMemory.vehiclePreLockedMap.remove(vehicleUniqueId);
        }
    }

    /**
     * 是否已经有其他车避让
     *
     * @param avoidLocationId
     * @param giveWayLocationId
     * @param vehicleUniqueId
     * @param commonSiteMemory
     * @param areaCode
     * @return
     */
    public boolean isAvoidCellOccupied(String avoidLocationId, String giveWayLocationId, String vehicleUniqueId, CommonSiteMemory commonSiteMemory,
                                       String areaCode){
        String avoidRelation = getRelation(avoidLocationId, giveWayLocationId);
        Iterator<Map.Entry<String, Map<String, MarkedRelation>>> entryIterator = commonSiteMemory.vehiclePreLockedMap.entrySet().iterator();
        while (entryIterator.hasNext()) {
            Map.Entry<String, Map<String, MarkedRelation>> entry = entryIterator.next();
            if (null != entry && !vehicleUniqueId.equals(entry.getKey())) {
                Map<String, MarkedRelation> vehicleLockedCellMap = entry.getValue();
                if (null != vehicleLockedCellMap && vehicleLockedCellMap.containsKey(avoidRelation)) {
                    return true;
                }
            }
        }
        if (trafficGeometricService.isAvoidCellLockByOtherVehicle(commonSiteMemory.getSiteId(), areaCode, avoidLocationId, vehicleUniqueId)) {
            return true;
        }
        return false;
    }

    /**
     * 获取标记路径的key
     *
     * @return
     */
    public String getRelation(String sourceLocationId, String targetLocationId) {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(sourceLocationId);
        stringBuffer.append(Constant.HYPHEN);
        stringBuffer.append(targetLocationId);
        return stringBuffer.toString();
    }

    /**
     * 检查通道小车数量
     *
     * @param vehicleUniqueId
     * @param pathActionTask
     * @param tunnel
     * @param lockOrderNode
     * @param tunnelVehicleMap
     * @return
     */
    private boolean checkTunnelVehicleCount(String vehicleUniqueId, PathActionTask pathActionTask,
                                            String tunnel, OrderNode lockOrderNode,
                                            Map<String, Map<String, String>> tunnelVehicleMap) {
        Map<String, String> tunnelVehicles = tunnelVehicleMap.get(tunnel);
        if (null != tunnelVehicles) {
            if (tunnelVehicles.containsKey(vehicleUniqueId)) {
                return true;
            } else {
                VehicleAction maxSizeAction = lockOrderNode.getCellEventAction().get(ActionType.TunnelMaxSize.toString());
                if (null != maxSizeAction && null != maxSizeAction.getActionId()) {
                    if (tunnelVehicles.size() >= Integer.valueOf(maxSizeAction.getActionId())) {
                        rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]提前标记通道锁失败,通道[{}]内小车数量[{}]超过限制[{}]。通道小车[{}]",
                                pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), tunnel, tunnelVehicles.size(), Integer.valueOf(maxSizeAction.getActionId()),
                                JsonUtils.toJson(tunnelVehicles.keySet()));
                        runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_PRELOCK_TUNNEL_LIMIT,
                                Arrays.asList(pathActionTask.getTaskId(), tunnel, String.valueOf(tunnelVehicles.size()), maxSizeAction.getActionId(),
                                        JsonUtils.toJson(tunnelVehicles.keySet())), null);
                        return false;
                    } else {
                        return true;
                    }
                } else {
                    return true;
                }
            }
        } else {
            return true;
        }
    }

    /**
     * 添加小车占用通道锁
     *
     * @param vehicleUniqueId
     * @param lockLocationId
     * @param tunnel
     * @param tunnelVehicleMap
     */
    public void addVehicleToTunnel(String vehicleUniqueId, String lockLocationId, String tunnel,
                                    Map<String, Map<String, String>> tunnelVehicleMap) {
        Map<String, String> tunnelVehicles = tunnelVehicleMap.get(tunnel);
        if (null == tunnelVehicles) {
            tunnelVehicles = new HashMap<>();
            tunnelVehicles.put(vehicleUniqueId, String.valueOf(lockLocationId));
            tunnelVehicleMap.put(tunnel, tunnelVehicles);
        } else {
            tunnelVehicles.put(vehicleUniqueId, String.valueOf(lockLocationId));
            tunnelVehicleMap.put(tunnel, tunnelVehicles);
        }
    }

    /**
     * 删除小车占用通道锁
     *
     * @param vehicleUniqueId
     * @param currentTunnel
     * @param tunnelVehicleMap
     */
    public void removeVehicleFromTunnel(String vehicleUniqueId, String currentTunnel,
                                    Map<String, Map<String, String>> tunnelVehicleMap) {
        Iterator<Map.Entry<String, Map<String, String>>> iterator = tunnelVehicleMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Map<String, String>> entry = iterator.next();
            if (null != currentTunnel && currentTunnel.equals(entry.getKey())) {
                continue;
            } else {
                if (null != entry.getValue()) {
                    entry.getValue().remove(vehicleUniqueId);
                }
            }
        }
    }

    /**
     * 小车是否占用通道锁
     *
     * @param vehicleUniqueId
     */
    public boolean isVehicleInTunnel(String vehicleUniqueId, CommonSiteMemory commonSiteMemory) {
        Iterator<Map.Entry<String, Map<String, String>>> iterator = commonSiteMemory.tunnelVehicleMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Map<String, String>> entry = iterator.next();
            if (null != entry.getValue()) {
                if (entry.getValue().containsKey(vehicleUniqueId)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 删除小车占用通道锁
     *
     * @param vehicleUniqueId
     * @param commonSiteMemory
     */
    public void removeVehicleTunnelLock(String vehicleUniqueId, CommonSiteMemory commonSiteMemory) {
        if (null != commonSiteMemory.tunnelVehicleMap) {
            Iterator<Map.Entry<String, Map<String, String>>> iterator = commonSiteMemory.tunnelVehicleMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Map<String, String>> entry = iterator.next();
                if (null != entry && null != entry.getValue()) {
                    entry.getValue().remove(vehicleUniqueId);
                }
            }
        }
    }

    /**
     * 检查通道是否有其他小车
     *
     * @param vehicleUniqueId
     * @param commonSiteMemory
     * @return
     */
    public boolean hasOtherVehicleInTunnel(String vehicleUniqueId, CommonSiteMemory commonSiteMemory) {
        boolean hasOtherVehicle = false;
        Iterator<Map.Entry<String, Map<String, String>>> entryIterator = commonSiteMemory.tunnelVehicleMap.entrySet().iterator();
        while (entryIterator.hasNext()) {
            Map.Entry<String, Map<String, String>> entry = entryIterator.next();
            if (null != entry && null != entry.getValue() && entry.getValue().containsKey(vehicleUniqueId)) {
                Map<String, String> tunnelVehicles = entry.getValue();
                if (null != tunnelVehicles) {
                    if (tunnelVehicles.size() > 1) {
                        hasOtherVehicle = true;
                    }
                }
            }
        }
        return hasOtherVehicle;
    }

    /**
     * 当前小车标记的点没有其他人标记
     *
     * @param vehicleUniqueId
     * @return
     */
//    public boolean hasOtherVehicleMarkSame(String vehicleUniqueId, Integer startCellId, Integer nextCellId, MatrixMap matrixMap,
//                                            CommonSiteMemory commonSiteMemory) {
//        boolean hasOtherVehicle = false;
//
//        Iterator<Map.Entry<String, Map<String, String>>> lockIterator = commonSiteMemory.tunnelVehicleMap.entrySet().iterator();
//        while (lockIterator.hasNext()) {
//            Map.Entry<String, Map<String, String>> entry = lockIterator.next();
//            if (null != entry && null != entry.getValue() && entry.getValue().containsKey(vehicleUniqueId)) {
//                Map<String, String> tunnelVehicles = entry.getValue();
//                if (null != tunnelVehicles && tunnelVehicles.size() > 1) {
//                    Iterator<String> vehicleIterator = tunnelVehicles.keySet().iterator();
//                    while (vehicleIterator.hasNext()) {
//                        String vehicleCode = vehicleIterator.next();
//                        if (!vehicleUniqueId.equalsIgnoreCase(vehicleCode)) {
//                            if (!commonSiteMemory.vehiclePreLockedMap.containsKey(vehicleUniqueId)) {
//                                return true;
//                            }
//                        }
//                    }
//                }
//            }
//        }
////        Map<String, MarkedRelation> pathDTOMap = commonSiteMemory.vehiclePreLockedMap.get(vehicleUniqueId);
////        if (null != pathDTOMap) {
////            Iterator<String> keyIterator = pathDTOMap.keySet().iterator();
////            while (keyIterator.hasNext()) {
////                String skey = keyIterator.next();
////
////            }
////        }
//        StringBuffer stringBuffer = new StringBuffer();
//        stringBuffer.append(startCellId);
//        stringBuffer.append(Constant.HYPHEN);
//        stringBuffer.append(nextCellId);
//        List<String> relations = new ArrayList<>();
//        relations.add(stringBuffer.toString());
//
//        Map<Integer, Relation> relationMap = MatrixMapUtil.getRelatedCellIds(matrixMap, startCellId);
//        if (!relationMap.isEmpty()) {
//            Iterator<Integer> cellIdIterator = relationMap.keySet().iterator();
//            while (cellIdIterator.hasNext()) {
//                Integer cellId = cellIdIterator.next();
//                if (cellId.equals(nextCellId)){
//                    continue;
//                }
//                stringBuffer = new StringBuffer();
//                stringBuffer.append(cellId);
//                stringBuffer.append(Constant.HYPHEN);
//                stringBuffer.append(startCellId);
//                relations.add(stringBuffer.toString());
//            }
//
//        }
//
//        Iterator<Map.Entry<String, Map<String, MarkedRelation>>> entryIterator = commonSiteMemory.vehiclePreLockedMap.entrySet().iterator();
//        while (entryIterator.hasNext()) {
//            Map.Entry<String, Map<String, MarkedRelation>> entry = entryIterator.next();
//            if (vehicleUniqueId.equals(entry.getKey())) {
//                continue;
//            }
//            Map<String, MarkedRelation> vehicleLockedCellMap = entry.getValue();
//            if (null != vehicleLockedCellMap) {
//                for (String current : relations) {
//                    if (vehicleLockedCellMap.containsKey(current)) {
//                        hasOtherVehicle = true;
//                        break;
//                    }
//                }
//                break;
//            }
//        }
//        return hasOtherVehicle;
//    }

    public boolean isVehicleMarked(String vehicleUniqueId, CommonSiteMemory commonSiteMemory) {
        if (null != commonSiteMemory.vehiclePreLockedMap && commonSiteMemory.vehiclePreLockedMap.containsKey(vehicleUniqueId)) {
            return true;
        } else {
            return false;
        }
    }
}
