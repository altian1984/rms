package com.dao.traffic;

import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ActionType;
import com.dao.entity.lock.LockCell;
import com.dao.entity.path.TaskStatus;
import com.dao.util.Constant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import com.dao.util.NullSafeConcurrentMap;

/**
 * 路径锁格通道标记服务
 *
 * @author：AlexTian
 * @date: 2020/3/29
 */
@Slf4j
@Service
public class AutoGiveWayService {

    @Autowired
    private TrafficGeometricService trafficGeometricService;

    public static Map<String, List<GiveWayDTO>> allocatedGiveWayCellMap = new NullSafeConcurrentMap<>();

    public static Map<String, List<MarkedRelation>> markedRelationMap = new NullSafeConcurrentMap<>();

    /**
     * 获取避让锁对象的skey
     *
     * @param giveWayCellId
     * @param nextCellId
     * @return
     */
    private String getGiveWayMapKey(Integer giveWayCellId, Integer nextCellId) {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(giveWayCellId);
        stringBuffer.append(Constant.HYPHEN);
        stringBuffer.append(nextCellId);
        return stringBuffer.toString();
    }

    /**
     * 获取所有避让点锁的信息
     *
     * @return
     */
    private Map<String, Map<String, GiveWayDTO>> getLockedGiveWayDTOMap() {
        Map<String, Map<String, GiveWayDTO>> giveWayDTOMap = new HashMap<>();
        if (null != allocatedGiveWayCellMap) {
            Iterator<Map.Entry<String, List<GiveWayDTO>>> iterator = allocatedGiveWayCellMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, List<GiveWayDTO>> entry = iterator.next();
                if (null != entry) {
                    List<GiveWayDTO> giveWayDTOs = entry.getValue();
                    if (CollectionUtils.isNotEmpty(giveWayDTOs)) {
                        for (GiveWayDTO giveWayDTO : giveWayDTOs) {
                            if (null != giveWayDTO) {
                                String key = getGiveWayMapKey(giveWayDTO.getGiveWayCellId(), giveWayDTO.getNextCellId());
                                Map<String, GiveWayDTO> vehicleGiveWayMap = giveWayDTOMap.get(key);
                                if (null == vehicleGiveWayMap) {
                                    vehicleGiveWayMap = new HashMap<>();
                                    vehicleGiveWayMap.put(giveWayDTO.getVehicleUniqueId(), giveWayDTO);
                                    giveWayDTOMap.put(key, vehicleGiveWayMap);
                                } else {
                                    vehicleGiveWayMap.put(giveWayDTO.getVehicleUniqueId(), giveWayDTO);
                                }
                            }
                        }
                    }
                }
            }
        }
        return giveWayDTOMap;
    }

    /**
     * 查询其他小车标记路径中用到的通道避让点
     *
     * @param vehicleUniqueId
     * @param pathActionTask
     * @param lockOrderNode
     */
    public boolean canLockedGiveWayCell(String vehicleUniqueId, PathActionTask pathActionTask, OrderNode lockOrderNode) {
        boolean canLock = true;
//        if (CollectionUtils.isNotEmpty(pathActionTask.getOrderNodes())) {
//            Integer siteId = pathActionTask.getSiteId();
//            int startIndex = null != pathActionTask.getStartIndex() ? pathActionTask.getStartIndex() : 0;
//            int orderNodeSize = pathActionTask.getOrderNodes().size();
//            Map<String, Map<String, GiveWayDTO>> lockedGiveWayMap = getLockedGiveWayDTOMap();
//            List<GiveWayDTO> pathGiveWayDTOs = new ArrayList<>();
//            for (int start = startIndex; start < orderNodeSize ; start++) {
//                OrderNode orderNode = pathActionTask.getOrderNodes().get(start);
//                if (orderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString())) {
//                    Integer lastCellId = null;
//                    if (start > 0) {
//                        OrderNode lastOrderNode = pathActionTask.getOrderNodes().get(start - 1);
//                        lastCellId = lastOrderNode.getNodePosition().getCellId();
//                    }
//                    Integer nextCellId = null;
//                    if (start + 1 < orderNodeSize) {
//                        OrderNode nextOrderNode = pathActionTask.getOrderNodes().get(start + 1);
//                        if (null != nextOrderNode.getCellEventAction() && !nextOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
//                            continue;
//                        }
//                        nextCellId = nextOrderNode.getNodePosition().getCellId();
//                    }
//                    Integer giveWayCellId = orderNode.getNodePosition().getCellId();
//                    String nextKey = getGiveWayMapKey(giveWayCellId, nextCellId);
//                    String lastKey = getGiveWayMapKey(giveWayCellId, lastCellId);
//                    boolean canLockGiveWayCell = false;
//                    Map<String, GiveWayDTO> nextGiveWayLocks = lockedGiveWayMap.get(nextKey);
//                    GiveWayDTO giveWayDTO = null;
//                    if (null != nextGiveWayLocks && !nextGiveWayLocks.isEmpty()) {
//                        if (nextGiveWayLocks.containsKey(vehicleUniqueId)) {
//                            giveWayDTO = nextGiveWayLocks.get(vehicleUniqueId);
//                            canLockGiveWayCell = true;
//                        } else {
//                            Map<String, GiveWayDTO> lastGiveWayLocks = lockedGiveWayMap.get(lastKey);
//                            if (null != lastGiveWayLocks && !lastGiveWayLocks.isEmpty()) {
//                                if (lastGiveWayLocks.size() > 1) {
//                                    canLockGiveWayCell = false;
//                                }
//                            } else {
//                                canLockGiveWayCell = true;
//                            }
//                        }
//                        for (Map.Entry<String, GiveWayDTO> giveWayDTOEntry : nextGiveWayLocks.entrySet()) {
//                            if (null != giveWayDTOEntry && null != giveWayDTOEntry.getValue() && !vehicleUniqueId.equals(giveWayDTOEntry.getValue().getVehicleUniqueId())
//                                    && giveWayDTOEntry.getValue().isActiveFlag()) {
//                                canLockGiveWayCell = false;
//                            }
//                        }
//                    } else {
//                        canLockGiveWayCell = true;
//                    }
//                    if (canLockGiveWayCell) {
//                        if (null == giveWayDTO) {
//                            giveWayDTO = new GiveWayDTO(vehicleUniqueId, false, giveWayCellId, nextCellId, lastCellId);
//                        }
//                        if (!pathGiveWayDTOs.contains(giveWayDTO)) {
//                            pathGiveWayDTOs.add(giveWayDTO);
//                        }
//                    } else {
//                        canLock = false;
//                        break;
//                    }
//                }
//            }
//            if (canLock) {
//                allocatedGiveWayCellMap.put(vehicleUniqueId, pathGiveWayDTOs);
//            }
//            return canLock;
//        } else {
//            return false;
//        }
        return canLock;
    }

    /**
     * 小车标记路径
     *
     * @param pathActionTask
     * @param lockOrderNode
     */
    public boolean preLockTunnelPath(PathActionTask pathActionTask, OrderNode lockOrderNode, Map<String, PathActionTask> pathActionTaskMap) {
//        if (null != lockOrderNode.getCellEventAction() && lockOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
//            String vehicleUniqueId = pathActionTask.getVehicleUniqueId();
//            if (!canLockedGiveWayCell(vehicleUniqueId, pathActionTask, lockOrderNode)) {
//                return false;
//            }
//            List<OrderNode> orderNodeList = pathActionTask.getOrderNodes();
//            if (CollectionUtils.isEmpty(orderNodeList)) {
//                return false;
//            }
//            int size = orderNodeList.size();
//
//            int sequenceId = lockOrderNode.getSequenceId();
//            Integer lockCellId = null;
//            if (null != lockOrderNode.getNodePosition()) {
//                lockCellId = lockOrderNode.getNodePosition().getCellId();
//            }
//            if (null == lockCellId) {
//                return false;
//            }
//
//            Integer lastCellId = null;
//            if (sequenceId == 0) {
//                return true;
//            } else {
//                OrderNode lastOrderNode = orderNodeList.get(sequenceId -1);
//                if (null != lastOrderNode.getNodePosition()) {
//                    lastCellId = lastOrderNode.getNodePosition().getCellId();
//                }
//            }
//            String lockedRelation = getMarkedRelation(lastCellId, lockCellId);
//            Map<String, Map<String, String>> markedRelationVehicleMap = getMarkedRelation();
//            Map<String, String> vehicleUniqueIdMap = markedRelationVehicleMap.get(lockedRelation);
//            if (null != vehicleUniqueIdMap && vehicleUniqueIdMap.containsKey(vehicleUniqueId)) {
////                // 三叉路口直接到避让点位置，需要判断对面的车是否已经标记，已经标记则当前先不要去等待避让
////                if (size > sequenceId + 1) {
////                    OrderNode nextOrderNode = orderNodeList.get(sequenceId + 1);
////                    if (null != nextOrderNode && null != nextOrderNode.getCellEventAction() && nextOrderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString())
////                            && null != nextOrderNode.getNodePosition() && null != nextOrderNode.getNodePosition().getLocationId()) {
////                        Integer nextLockedCellId = nextOrderNode.getNodePosition().getLocationId();
////                        String nextLockedRelation = getMarkedRelation(nextLockedCellId, lockCellId);
////                        Map<String, String> nextVehicleMap = markedRelationVehicleMap.get(nextLockedRelation);
////                        if (null != nextVehicleMap && !nextVehicleMap.isEmpty()) {
////                            return false;
////                        }
////                    }
////                }
//                return true;
//            } else {
//                if (size > sequenceId) {
//                    List<MarkedRelation> markedRelationList = new ArrayList<>();
//                    boolean isMarkSuccess = false;
//                    for (int index = sequenceId; index < size; index++) {
//                        OrderNode lOrderNode = orderNodeList.get(index - 1);
//                        Integer lastIndexCellId = lOrderNode.getNodePosition().getCellId();
//
//                        OrderNode orderNode = orderNodeList.get(index);
//                        Integer cellId = null;
//                        if (null != orderNode && null != orderNode.getNodePosition()) {
//                            cellId = orderNode.getNodePosition().getCellId();
//                        }
//                        if (null == cellId) {
//                            isMarkSuccess = false;
//                            break;
//                        }
//
//                        if (null == orderNode.getCellEventAction() || !orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
//                            if (null != lOrderNode && null != lOrderNode.getCellEventAction() && lOrderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())) {
//                                String markedRelationKey = getMarkedRelation(lastIndexCellId, cellId);
//                                String conflictRelationKey = getMarkedRelation(cellId, lastIndexCellId);
//                                if (markedRelationVehicleMap.containsKey(conflictRelationKey) && null != markedRelationVehicleMap.get(conflictRelationKey)
//                                        && !markedRelationVehicleMap.get(conflictRelationKey).containsKey(vehicleUniqueId)) {
//                                    isMarkSuccess = false;
//                                    break;
//                                } else {
//                                    if (!canMarkPathCellId(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), orderNode, pathActionTaskMap, lastCellId)) {
//                                        isMarkSuccess = false;
//                                        break;
//                                    }
//                                    MarkedRelation markedRelation = new MarkedRelation(pathActionTask.getVehicleUniqueId(), markedRelationKey);
//                                    markedRelationList.add(markedRelation);
//                                    isMarkSuccess = true;
//                                }
//                            } else {
//                                isMarkSuccess = true;
//                                break;
//                            }
//                        } else {
//                            String markedRelationKey = getMarkedRelation(lastIndexCellId, cellId);
//                            String conflictRelationKey = getMarkedRelation(cellId, lastIndexCellId);
//                            if (markedRelationVehicleMap.containsKey(conflictRelationKey) && null != markedRelationVehicleMap.get(conflictRelationKey)
//                                    && !markedRelationVehicleMap.get(conflictRelationKey).containsKey(vehicleUniqueId)) {
//                                isMarkSuccess = false;
//                                break;
//                            } else {
//                                if (!canMarkPathCellId(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), orderNode, pathActionTaskMap, lastIndexCellId)) {
//                                    isMarkSuccess = false;
//                                    break;
//                                }
//                                if (orderNode.getCellEventAction().containsKey(ActionType.GiveWay.toString()) && index > sequenceId) {
//                                    isMarkSuccess = true;
//                                    break;
//                                }
//                                MarkedRelation markedRelation = new MarkedRelation(pathActionTask.getVehicleUniqueId(), markedRelationKey);
//                                markedRelationList.add(markedRelation);
//                                isMarkSuccess = true;
//                            }
//                        }
//                    }
//                    if (isMarkSuccess) {
//                        if (CollectionUtils.isNotEmpty(markedRelationList)) {
//                            markedRelationMap.put(pathActionTask.getVehicleUniqueId(), markedRelationList);
//                        }
//                    }
//                    return isMarkSuccess;
//
//                } else {
//                    return false;
//                }
//            }
//        } else {
//            return true;
//        }
        return true;
    }

    /**
     * 已经标记成功的路径
     *
     * @return
     */
    public Map<String, Map<String, String>> getMarkedRelation() {
        Map<String, Map<String, String>> relationMap = new HashMap<>();
        for (Map.Entry<String, List<MarkedRelation>> entry : markedRelationMap.entrySet()) {
           List<MarkedRelation> relations = entry.getValue();
           if (CollectionUtils.isNotEmpty(relations)) {
               for (MarkedRelation markedRelation : relations) {
                   Map<String, String> vehicleUniqueIdMap = relationMap.get(markedRelation.getRelation());
                   if (null == vehicleUniqueIdMap) {
                       vehicleUniqueIdMap = new HashMap<>();
                   }
                   vehicleUniqueIdMap.put(markedRelation.getVehicleUniqueId(), markedRelation.getVehicleUniqueId());
                   relationMap.put(markedRelation.getRelation(), vehicleUniqueIdMap);
               }
           }
        }
        return relationMap;
    }

    /**
     * 标记小车通道已分配的cellId
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param orderNode
     * @return
     */
    private boolean canMarkPathCellId(Integer siteId, String vehicleUniqueId, OrderNode orderNode,
                                      Map<String, PathActionTask> pathActionTaskMap, Integer lastCellId) {
//        LockCell lockCell = trafficGeometricService.getLockVehicleUniqueId(siteId, orderNode.getLogicId(), orderNode.getNodeId(), vehicleUniqueId);
//        if (null == lockCell) {
//            return true;
//        } else {
//            String lockVehicleUniqueId = lockCell.getVehicleCode();
//            PathActionTask lockPathActionTask = pathActionTaskMap.get(lockVehicleUniqueId);
//            if (null != lockPathActionTask && null != lockPathActionTask.getOrderNodes()) {
//                if (!TaskStatus.New.equals(lockPathActionTask.getTaskStatus()) && !TaskStatus.Executing.equals(lockPathActionTask.getTaskStatus())) {
//                    return false;
//                }
//                List<OrderNode> orderNodes = lockPathActionTask.getOrderNodes();
//                if (CollectionUtils.isNotEmpty(orderNodes) && null != lockCell.getNodeSequence() && orderNodes.size() > lockCell.getNodeSequence()) {
//                    if (orderNodes.size() > lockCell.getNodeSequence() + 1) {
//                        OrderNode nextNode = orderNodes.get(lockCell.getNodeSequence() + 1);
//                        if (nextNode.getNodePosition().getCellId().equals(lastCellId)) {
//                            return false;
//                        } else {
//                            return true;
//                        }
//                    } else {
//                        return false;
//                    }
//                } else {
//                    return false;
//                }
//            } else  {
//                return false;
//            }
//        }
        return true;
    }

    /**
     * 获取标记路径的key
     *
     * @param cellId
     * @param nextCellId
     * @return
     */
    public String getMarkedRelation(Integer cellId, Integer nextCellId) {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(cellId);
        stringBuffer.append(Constant.HYPHEN);
        stringBuffer.append(nextCellId);
        return stringBuffer.toString();
    }

    public String getAvoidCellId(String vehicleUniqueId, OrderNode giveWayOrderNode, OrderNode lastOrderNode, OrderNode nextOrderNode) {
//        if (null != giveWayOrderNode && null != giveWayOrderNode.getNodePosition() && null != giveWayOrderNode.getNodePosition().getCellId()
//            && null != lastOrderNode && null != lastOrderNode.getNodePosition() && null != lastOrderNode.getNodePosition().getCellId()
//            && null != nextOrderNode && null != nextOrderNode.getNodePosition() && null != nextOrderNode.getNodePosition().getCellId()) {
//            Integer giveWayCellId = giveWayOrderNode.getNodePosition().getCellId();
//            Integer nextCellId = nextOrderNode.getNodePosition().getCellId();
//            Integer lastCellId = lastOrderNode.getNodePosition().getCellId();
//
//            Map<String, Map<String, GiveWayDTO>> lockedGiveWayMap = getLockedGiveWayDTOMap();
////            String nextKey = getGiveWayMapKey(giveWayCellId, nextCellId);
//            String lastKey = getGiveWayMapKey(giveWayCellId, lastCellId);
////            Map<String, GiveWayDTO> nextGiveWayLocks = lockedGiveWayMap.get(nextKey);
//            Map<String, GiveWayDTO> lastGiveWayLocks = lockedGiveWayMap.get(lastKey);
//            if (null != lastGiveWayLocks) {
//                if (lastGiveWayLocks.size() > 1) {
//                    return null;
//                } else if (lastGiveWayLocks.size() == 1) {
//                    for (Map.Entry<String, GiveWayDTO> entry: lastGiveWayLocks.entrySet()) {
//                        if (null != entry && null != entry.getValue() && entry.getValue().isActiveFlag()) {
//                            return null;
//                        }
//
//                    }
//                }
//                if (null != giveWayOrderNode.getCellEventAction()) {
//                    VehicleAction vehicleAction = giveWayOrderNode.getCellEventAction().get(ActionType.GiveWay.toString());
//                    if (null != vehicleAction && null != vehicleAction.getActionId()) {
//                        List<GiveWayDTO> list = allocatedGiveWayCellMap.get(vehicleUniqueId);
//                        if (CollectionUtils.isNotEmpty(list)) {
//                            for (GiveWayDTO giveWayDTO : list) {
//                                if (giveWayCellId.equals(giveWayDTO.giveWayCellId) && nextCellId.equals(giveWayDTO.getNextCellId())) {
//                                    giveWayDTO.setActiveFlag(true);
//                                }
//                            }
//                        }
////                        Map<String, Map<String, String>> markedRelationVehicleMap = getMarkedRelation();
////                        String markedRelationKey = getMarkedRelation(lastCellId, giveWayCellId);
////                        Map<String, String> markedMap = markedRelationVehicleMap.get(markedRelationKey);
////                        if (null == markedMap || !markedMap.containsKey(vehicleUniqueId)) {
////                            List<MarkedRelation> markedRelationList = new ArrayList<>();;
////                            MarkedRelation markedRelation = new MarkedRelation(vehicleUniqueId, markedRelationKey);
////                            markedRelationList.add(markedRelation);
////                            markedRelationMap.put(vehicleUniqueId, markedRelationList);
////                        }
//                        return Integer.valueOf(vehicleAction.getActionId());
//                    }
//                }
//            }
//        }
        return null;
    }


    public void unLockMarked(String vehicleUniqueId, OrderNode startOrderNode, OrderNode endOrderNode) {
//        List<MarkedRelation> markedRelationList = markedRelationMap.get(vehicleUniqueId);
//        if (CollectionUtils.isNotEmpty(markedRelationList)) {
//            if (null != startOrderNode && null != startOrderNode.getNodePosition() && null != startOrderNode.getNodePosition().getCellId()
//                    && null != endOrderNode && null != endOrderNode.getNodePosition() && null != endOrderNode.getNodePosition().getCellId()) {
//                Integer startCellId = startOrderNode.getNodePosition().getCellId();
//                Integer endCellId = endOrderNode.getNodePosition().getCellId();
//                String key = getMarkedRelation(startCellId, endCellId);
//                Iterator<MarkedRelation> iterator = markedRelationList.iterator();
//                while (iterator.hasNext()) {
//                    MarkedRelation markedRelation = iterator.next();
//                    if (key.equals(markedRelation.getRelation())) {
//                        iterator.remove();
//                    }
//                }
//            }
//        }
    }

    @Data
    @AllArgsConstructor
    class GiveWayDTO {
        // 避让点标记的小车
        public String vehicleUniqueId;

        // 避让点是否在使用中
        public boolean activeFlag;

        public Integer giveWayCellId;

        public Integer nextCellId;

        public Integer lastCellId;
    }

    @Data
    @AllArgsConstructor
    class MarkedRelation {
        // 避让点标记的小车
        public String vehicleUniqueId;

        public String relation;
    }
}
