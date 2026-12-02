package com.dao.traffic;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.lock.LockRes;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.scene.custom.AbstractResourceService;
import com.dao.traffic.log.RunningLogService;
import com.dao.util.Constant;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * @author：AlexTian
 * @date: 2020/3/29
 */
@Slf4j
@Service
public class TrafficLockCircleService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private RunningLogService runningLogService;

    @Autowired
    private AbstractResourceService abstractResourceService;


    /**
     * 获取siteId，logicId的几何系统锁格
     *
     * @param siteId
     * @param areaCode
     * @return
     */
    public GeometricSys3 getGeometricCircle(Integer siteId, String areaCode) {

        String skey = siteId + Constant.HYPHEN + areaCode;
        if (null != GlobalMemory.geometricCircleMap.get(skey)) {
            return GlobalMemory.geometricCircleMap.get(skey);
        } else {
            //初始化几何锁格系统
            GeometricSys3 geometricSys3 = new GeometricSys3(siteId,areaCode);
            // 根据所有小车状态初始化几何锁格
            GlobalMemory.geometricCircleMap.put(skey, geometricSys3);
            return geometricSys3;
        }
    }


    /**
     * 任务中载具旋转的圆形全部标记住
     *
     * @param pathActionTask
     * @param checkConflictWithCircle
     */
    public void forceAddCircle(PathActionTask pathActionTask, String checkConflictWithCircle) {
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        if (null != orderNodes && CollectionUtils.isNotEmpty(orderNodes)) {
            String startAreaCode = orderNodes.get(0).getAreaCode();
            String endAreaCode = orderNodes.get(orderNodes.size()-1).getAreaCode();
            GeometricSys3 startGeometricSys = getGeometricCircle(pathActionTask.getSiteId(), startAreaCode);
            GeometricSys3 endGeometricSys = null;
            if (!startAreaCode.equals(endAreaCode)) {
                endGeometricSys = getGeometricCircle(pathActionTask.getSiteId(), endAreaCode);
            }

            for (OrderNode orderNode : orderNodes) {
                if (null != orderNode && null != orderNode.getOtherLevelLock()) {
                    LockCell lockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.FROCK);
                    if (null != lockCell && BoxType.Circle.equals(lockCell.getBoxType())) {
                        lockCell.setUniqueId(pathActionTask.getVehicleUniqueId() + Constant.HYPHEN + orderNode.getNodePosition().getLocationId());
                        lockCell.setTaskId(pathActionTask.getTaskId());
                        lockCell.setNodeId(orderNode.getNodePosition().getNaviId());
                        lockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                        lockCell.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
//                        lockCell.getGeoModel().setPosition(new Position(orderNode.getNodePosition()));
                        if (startAreaCode.equals(orderNode.getAreaCode())) {
                            startGeometricSys.forceAddLockCell(lockCell);
                        } else {
                            endGeometricSys.forceAddLockCell(lockCell);
                        }
                    }
                    if ("LoadAndVehicle".equalsIgnoreCase(checkConflictWithCircle)) {
                        LockCell bodyLockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.BODY);
                        if (null != bodyLockCell && BoxType.Circle.equals(bodyLockCell.getBoxType())) {
                            bodyLockCell.setUniqueId(pathActionTask.getVehicleUniqueId() + Constant.HYPHEN + orderNode.getNodePosition().getLocationId());
                            bodyLockCell.setTaskId(pathActionTask.getTaskId());
                            bodyLockCell.setNodeId(orderNode.getNodePosition().getNaviId());
                            bodyLockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                            bodyLockCell.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
//                        bodyLockCell.getGeoModel().setPosition(new Position(orderNode.getNodePosition()));
                            if (startAreaCode.equals(orderNode.getAreaCode())) {
                                startGeometricSys.forceAddLockCell(bodyLockCell);
                            } else {
                                endGeometricSys.forceAddLockCell(bodyLockCell);
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 检查小车锁格是否碰撞到标记的载具旋转圆形
     *
     * @param siteId
     * @param orderNode
     * @param vehicleUniqueId
     */
    public boolean isOrderNodeConflictWithCircle(Integer siteId, OrderNode orderNode, String vehicleUniqueId, String taskId, GeometricSys3 geometricSys) {
        boolean isConflict = false;
        if (null != orderNode) {
            GeometricSys3 geometricCircle = getGeometricCircle(siteId, orderNode.getAreaCode());
            if (CollectionUtils.isEmpty(geometricCircle.getAllLockedCells())) {
                return false;
            }

            LockCell lockCell = null;
            LockCell bodyLockCell = null;
            if (null != orderNode.getOtherLevelLock()) {
                lockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.FROCK);
                bodyLockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.BODY);
            }
            if (null == bodyLockCell) {
                bodyLockCell = geometricSys.getVehicleBodyCell(vehicleUniqueId, new Position(orderNode.getNodePosition()), orderNode.getTargetAngle());
            }

            if (null != lockCell) {
                lockCell.setVehicleUniqueId(vehicleUniqueId);
                lockCell.setTaskId(taskId);
                LockRes lockRes = geometricCircle.checkAddLockCell(lockCell);
                if(0 == lockRes.getCode()) {
                    isConflict = false;
                } else {
                    if (CollectionUtils.isNotEmpty(lockRes.getConflictCells())) {
                        for (LockCell conflictCell : lockRes.getConflictCells()) {
                            if (!taskId.equals(conflictCell.getTaskId())) {
                                isConflict = true;
                                break;
                            }
                        }
                    }
                }
            }
            if (null != bodyLockCell && !isConflict) {
                bodyLockCell.setVehicleUniqueId(vehicleUniqueId);
                bodyLockCell.setTaskId(taskId);
                LockRes lockRes = geometricCircle.checkAddLockCell(bodyLockCell);
                if(0 == lockRes.getCode()) {
                    isConflict = false;
                } else {
                    if (CollectionUtils.isNotEmpty(lockRes.getConflictCells())) {
                        for (LockCell conflict : lockRes.getConflictCells()) {
                            if (!taskId.equals(conflict.getTaskId())) {
                                isConflict = true;
                                break;
                            }
                        }
                    }
                }
            }
        }
        return isConflict;
    }

    /**
     * 删除任务中载具旋转的圆形全部标记住
     *
     * @param siteId
     * @param orderNode
     * @param vehicleUniqueId
     * @param taskId
     */
    public void removeCircle(Integer siteId, OrderNode orderNode, String vehicleUniqueId, String taskId) {
        GeometricSys3 geometricCircle = getGeometricCircle(siteId, orderNode.getAreaCode());
        List<LockCell> lockCells = geometricCircle.getLockCellsByVehicleUniqueId(vehicleUniqueId);
        if (CollectionUtils.isNotEmpty(lockCells)) {
            for (LockCell lockCircle : lockCells) {
                if (taskId.equals(lockCircle.getTaskId()) && orderNode.getNodePosition().getLocationId().equals(lockCircle.getLocationId())) {
                    geometricCircle.removeBoxByUniqueId(lockCircle.getUniqueId());
                }
            }
        }
    }
    public void removeAllCircle(Integer siteId, String vehicleUniqueId) {
        String skey = siteId + Constant.HYPHEN;
        Iterator<Map.Entry<String, GeometricSys3>> iterator = GlobalMemory.geometricCircleMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, GeometricSys3> entry = iterator.next();
            if (null != entry && null != entry.getValue()) {
                if(entry.getKey().startsWith(skey)){
                    List<LockCell> lockCells = entry.getValue().getLockCellsByVehicleUniqueId(vehicleUniqueId);
                    if (CollectionUtils.isNotEmpty(lockCells)) {
                        for (LockCell lockCircle : lockCells) {
                            entry.getValue().removeBoxByUniqueId(lockCircle.getUniqueId());
                        }
                    }
                }
            }
        }
    }

    /**
     * 检查小车锁格是否碰撞到标记的载具旋转圆形
     *
     * @param siteId
     * @param orderNode
     * @param vehicleUniqueId
     */
    public boolean checkLockNodeWithCircle(Integer siteId, OrderNode orderNode, String vehicleUniqueId, String taskId, GeometricSys3 geometricSys) {
        boolean canLockNode = true;
        if (null != orderNode) {
            GeometricSys3 geometricCircle = getGeometricCircle(siteId, orderNode.getAreaCode());
            if (CollectionUtils.isEmpty(geometricCircle.getAllLockedCells())) {
                return true;
            }

            LockCell lockCell = null;
            LockCell bodyLockCell = null;
            if (null != orderNode.getOtherLevelLock()) {
                lockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.FROCK);
                bodyLockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.BODY);
            }
            if (null == bodyLockCell) {
                bodyLockCell = geometricSys.getVehicleBodyCell(vehicleUniqueId, new Position(orderNode.getNodePosition()), orderNode.getTargetAngle());
            }


            List<LockCell> lockedCircle = null;
            if (null != lockCell) {
                lockCell.setVehicleUniqueId(vehicleUniqueId);
                lockCell.setTaskId(taskId);
                LockRes lockRes = geometricCircle.checkAddLockCell(lockCell);
                if(0 == lockRes.getCode()) {
                    if (CollectionUtils.isNotEmpty(lockRes.getConflictCells())) {
                        lockedCircle = lockRes.getConflictCells();
                    }
                    canLockNode = true;
                } else {
                    canLockNode = false;
                }
            }
            if (null != bodyLockCell && canLockNode) {
                bodyLockCell.setVehicleUniqueId(vehicleUniqueId);
                bodyLockCell.setTaskId(taskId);
                LockRes lockRes = geometricCircle.checkAddLockCell(bodyLockCell);
                if(0 == lockRes.getCode()) {
                    if (CollectionUtils.isNotEmpty(lockRes.getConflictCells())) {
                        for (LockCell conflict : lockRes.getConflictCells()) {
                            conflict.setVehicleUniqueId(vehicleUniqueId);
                            conflict.setNodeId(orderNode.getNodePosition().getNaviId());
                            conflict.setLocationId(orderNode.getNodePosition().getLocationId());
                            conflict.setNodeSequence(orderNode.getSequenceId());
                        }
                    }
                    if (null != lockedCircle) {
                        for (LockCell conflict : lockedCircle) {
                            conflict.setVehicleUniqueId(vehicleUniqueId);
                            conflict.setNodeId(orderNode.getNodePosition().getNaviId());
                            conflict.setLocationId(orderNode.getNodePosition().getLocationId());
                            conflict.setNodeSequence(orderNode.getSequenceId());
                        }
                    }
                    canLockNode = true;
                } else {
                    canLockNode = false;
                }
            }
        }
        return canLockNode;
    }

    public void removeLockedCircle(Integer siteId, OrderNode orderNode, String vehicleUniqueId, String taskId, GeometricSys3 geometricSys) {

        LockCell lockCell = null;
        LockCell bodyLockCell = null;
        if (null != orderNode.getOtherLevelLock()) {
            lockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.FROCK);
            bodyLockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.BODY);
        }
        if (null == bodyLockCell) {
            bodyLockCell = geometricSys.getVehicleBodyCell(vehicleUniqueId, new Position(orderNode.getNodePosition()), orderNode.getTargetAngle());
        }

        GeometricSys3 geometricCircle = getGeometricCircle(siteId, orderNode.getAreaCode());
        List<LockCell> lockCells = geometricCircle.getLockCellsByVehicleUniqueId(vehicleUniqueId);
        if (CollectionUtils.isNotEmpty(lockCells)) {
            for (LockCell lockCircle : lockCells) {
                if (taskId.equals(lockCircle.getTaskId()) && orderNode.getNodePosition().getLocationId().equals(lockCircle.getLocationId())) {
                    geometricCircle.removeBoxByUniqueId(lockCircle.getUniqueId());
                } else {
                    if (null != lockCircle.getNodeSequence() && lockCircle.getNodeSequence().intValue() < orderNode.getSequenceId().intValue()) {
                        if (null != bodyLockCell) {
                            LockRes lockRes = geometricCircle.checkAddLockCell(bodyLockCell);
                            if (0 == lockRes.getCode() && CollectionUtils.isEmpty(lockRes.getConflictCells())) {
                                lockCircle.setVehicleUniqueId(null);
                                lockCircle.setNodeId(null);
                                lockCircle.setLocationId(null);
                                lockCircle.setNodeSequence(null);
                            }
                        }
                    }
                }
            }
        }
    }

    public void markAllPath(PathActionTask pathActionTask, String checkConflictWithCircle) {
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        if (null != orderNodes && CollectionUtils.isNotEmpty(orderNodes)) {
            String startAreaCode = orderNodes.get(0).getAreaCode();
            String endAreaCode = orderNodes.get(orderNodes.size()-1).getAreaCode();
            GeometricSys3 startGeometricSys = getGeometricCircle(pathActionTask.getSiteId(), startAreaCode);
            GeometricSys3 endGeometricSys = null;
            if (!startAreaCode.equals(endAreaCode)) {
                endGeometricSys = getGeometricCircle(pathActionTask.getSiteId(), endAreaCode);
            }

            for (OrderNode orderNode : orderNodes) {
                if (null == orderNode) {
                    break;
                } else {
                    if (null == orderNode.getOtherLevelTargetLock() && orderNode.getOtherLevelTargetLock().size() == 0) {

                    } else {

                    }
                }
                if (null != orderNode) {
                    LockCell lockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.FROCK);
                    if (null != lockCell && BoxType.Circle.equals(lockCell.getBoxType())) {
                        lockCell.setUniqueId(pathActionTask.getVehicleUniqueId() + Constant.HYPHEN + orderNode.getNodePosition().getLocationId());
                        lockCell.setTaskId(pathActionTask.getTaskId());
                        lockCell.setNodeId(orderNode.getNodePosition().getNaviId());
                        lockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                        lockCell.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
//                        lockCell.getGeoModel().setPosition(new Position(orderNode.getNodePosition()));
                        if (startAreaCode.equals(orderNode.getAreaCode())) {
                            startGeometricSys.forceAddLockCell(lockCell);
                        } else {
                            endGeometricSys.forceAddLockCell(lockCell);
                        }
                    }
                    if ("LoadAndVehicle".equalsIgnoreCase(checkConflictWithCircle)) {
                        LockCell bodyLockCell = orderNode.getOtherLevelTargetLock().get(LockLevel.BODY);
                        if (null != bodyLockCell && BoxType.Circle.equals(bodyLockCell.getBoxType())) {
                            bodyLockCell.setUniqueId(pathActionTask.getVehicleUniqueId() + Constant.HYPHEN + orderNode.getNodePosition().getLocationId());
                            bodyLockCell.setTaskId(pathActionTask.getTaskId());
                            bodyLockCell.setNodeId(orderNode.getNodePosition().getNaviId());
                            bodyLockCell.setLocationId(orderNode.getNodePosition().getLocationId());
                            bodyLockCell.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
//                        bodyLockCell.getGeoModel().setPosition(new Position(orderNode.getNodePosition()));
                            if (startAreaCode.equals(orderNode.getAreaCode())) {
                                startGeometricSys.forceAddLockCell(bodyLockCell);
                            } else {
                                endGeometricSys.forceAddLockCell(bodyLockCell);
                            }
                        }
                    }
                }
            }
        }
    }
}
