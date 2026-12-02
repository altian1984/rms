package com.dao.traffic;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.GeoModel;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.lock.LockRes;
import com.dao.entity.vehicle.VehicleInfo;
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
public class TrafficLockPreLockService {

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
    public GeometricSys3 getGeometricSys(Integer siteId, String areaCode) {
        String skey = siteId + Constant.HYPHEN + areaCode;
        return GlobalMemory.geometricSysMap.get(skey);
    }

    /**
     * 获取siteId，logicId的 PreLock几何系统锁格
     *
     * @param siteId
     * @param areaCode
     * @return
     */
    public GeometricSys3 getGeometricOrderNode(Integer siteId, String areaCode) {

        String skey = siteId + Constant.HYPHEN + areaCode;
        if (null != GlobalMemory.geometricOrderNodeMap.get(skey)) {
            return GlobalMemory.geometricOrderNodeMap.get(skey);
        } else {
            //初始化几何锁格系统
            GeometricSys3 geometricSys3 = new GeometricSys3(siteId,areaCode);
            // 根据所有小车状态初始化几何锁格
            GlobalMemory.geometricOrderNodeMap.put(skey, geometricSys3);
            return geometricSys3;
        }
    }


    /**
     * 任务路径点位形状全部标记住
     *
     * @param pathActionTask
     * @param vehicleInfo
     */
    public void preLockOrderNodes(PathActionTask pathActionTask, VehicleInfo vehicleInfo) {
//        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
//        if (null != orderNodes && CollectionUtils.isNotEmpty(orderNodes)) {
//            removeLockByVehicle(vehicleInfo);
//
//            String startAreaCode = orderNodes.get(0).getAreaCode();
//            String endAreaCode = orderNodes.get(orderNodes.size()-1).getAreaCode();
//            GeometricSys3 startGeometricSys = getGeometricOrderNode(pathActionTask.getSiteId(), startAreaCode);
//            GeometricSys3 endGeometricSys = null;
//            if (!startAreaCode.equals(endAreaCode)) {
//                endGeometricSys = getGeometricOrderNode(pathActionTask.getSiteId(), endAreaCode);
//            }
//
//            GeometricSys3 geometricSys = getGeometricSys(pathActionTask.getSiteId(), vehicleInfo.getAreaCode());
//            if (null != geometricSys) {
//                LockCell vehicleLockCell = geometricSys.getVehicleBodyCell(pathActionTask.getVehicleUniqueId());
//                if (null != vehicleLockCell) {
//                    int start = null == pathActionTask.getStartIndex() ? 0 : pathActionTask.getStartIndex();
//                    int size = orderNodes.size();
//                    for (int index = start; index < size ; index ++) {
//                        OrderNode orderNode = orderNodes.get(index);
//                        if (null != orderNode) {
//                            LockCell lockCell = deepCopyLockCell(vehicleLockCell, orderNode, pathActionTask);
//                            if (startAreaCode.equals(orderNode.getAreaCode())) {
//                                startGeometricSys.forceAddLockCell(lockCell);
//                            } else {
//                                endGeometricSys.forceAddLockCell(lockCell);
//                            }
//                        } else {
//
//                        }
//                    }
//                }
//            }
//
//            vehicleInfo.getId();
//        }
    }

    /**
     * 删除小车指定点位形状
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param orderNode
     */
    public void removePreLockByOrderNode(Integer siteId, String vehicleUniqueId, OrderNode orderNode) {
        //
        GeometricSys3 geometricSys3 = getGeometricOrderNode(siteId, orderNode.getAreaCode());
        if(null != geometricSys3){
            geometricSys3.removeBoxByUniqueId(getLockCellUniqueId(vehicleUniqueId, orderNode.getNodePosition().getLocationId()));
        }
    }

    /**
     * 删除小车任务路径点位形状全部标记住
     *
     * @param vehicleInfo
     */
    public void removeLockByVehicle(VehicleInfo vehicleInfo) {
        //
        if(null != GlobalMemory.geometricOrderNodeMap){
            Iterator<Map.Entry<String, GeometricSys3>> iterator = GlobalMemory.geometricOrderNodeMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, GeometricSys3> entry = iterator.next();
                if (null != entry) {
                    GeometricSys3 geometricSys3 = entry.getValue();
                    if (null != geometricSys3) {
                        geometricSys3.removeVehicleById(vehicleInfo.getId());
                    }
                }
            }
        }
    }

    public String getLockCellUniqueId(String vehicleUniqueId, String nodeId) {
        return vehicleUniqueId + Constant.HYPHEN + nodeId;
    }



    /**
     * 获取小车锁OrderNode碰撞到其他小车的形状
     *
     * @param siteId
     * @param orderNode
     * @param vehicleInfo
     * @param pathActionTask
     */
    public List<LockCell> getOrderNodeConflictLockCells(Integer siteId, OrderNode orderNode, VehicleInfo vehicleInfo, PathActionTask pathActionTask) {
        if (null != orderNode) {
            GeometricSys3 normalLock = getGeometricSys(siteId, vehicleInfo.getAreaCode());
            if (null != normalLock) {
                LockCell vehicleLockCell = normalLock.getVehicleBodyCell(vehicleInfo.getId());
                if (null != vehicleLockCell) {
                    LockCell lockCell = deepCopyLockCell(vehicleLockCell, orderNode, pathActionTask);
                    GeometricSys3 preLock = getGeometricOrderNode(siteId, orderNode.getAreaCode());
                    LockRes lockRes = preLock.addLockCell(lockCell);
                    if (null != lockRes && 0 != lockRes.getCode()) {
                        return lockRes.getConflictCells();
                    }
                }
            }
        }
        return null;
    }

    /**
     * 检查小车锁格是否碰撞到其他车辆的锁格
     *
     * @param orderNode
     * @param vehicleInfo
     * @param pathActionTask
     */
    public boolean canStopOrderNode(OrderNode orderNode, VehicleInfo vehicleInfo, PathActionTask pathActionTask) {
        boolean canLockNode = true;
//        if (null != orderNode) {
//            List<LockCell> lockCellList = getOrderNodeConflictLockCells(pathActionTask.getSiteId(), orderNode, vehicleInfo, pathActionTask);
//            if (CollectionUtils.isNotEmpty(lockCellList)) {
//                for (LockCell lockCell : lockCellList) {
//                    if (vehicleInfo.getId().equals(lockCell.getVehicleUniqueId())) {
//                        continue;
//                    }
//                    if (orderNode.getNodePosition().getLocationId().equals(lockCell.getLocationId())) {
//                        int openAngle = (int) lockCell.getOpenAngle();
//                        if (Math.abs(openAngle- orderNode.getTargetAngle()) == 180) {
//                            canLockNode = false;
//                            break;
//                        }
//                        continue;
//                    } else {
//                        int openAngle = (int) lockCell.getOpenAngle();
//                        if (openAngle == orderNode.getTargetAngle()) {
//                            continue;
//                        }
//                        canLockNode = false;
//                        break;
//                    }
//                }
//            }
//        }
        return canLockNode;
    }

    /**
     * Deep Copy LockCell
     */
    private LockCell deepCopyLockCell(LockCell vehicleLockCell, OrderNode orderNode, PathActionTask pathActionTask) {
        if (null != vehicleLockCell && null != vehicleLockCell.getGeoModel() && null != vehicleLockCell.getGeoModel().getPosition()
                && null != vehicleLockCell.getGeoModel().getDimension()) {
            GeoModel geoModel = new GeoModel();
            Dimension dimension = new Dimension();
            dimension.setRadius(vehicleLockCell.getGeoModel().getDimension().getRadius());
            dimension.setFront(vehicleLockCell.getGeoModel().getDimension().getFront());
            dimension.setHeight(vehicleLockCell.getGeoModel().getDimension().getHeight());
            dimension.setLeft(vehicleLockCell.getGeoModel().getDimension().getLeft());
            dimension.setRear(vehicleLockCell.getGeoModel().getDimension().getRear());
            dimension.setRight(vehicleLockCell.getGeoModel().getDimension().getRight());
            geoModel.setDimension(dimension);
            Position position = new Position();
            position.setX(orderNode.getNodePosition().getX().intValue());
            position.setY(orderNode.getNodePosition().getY().intValue());
            position.setZ(vehicleLockCell.getGeoModel().getPosition().getZ());
            position.setNX(orderNode.getNodePosition().getNX());
            position.setNY(orderNode.getNodePosition().getNY());
            geoModel.setPosition(position);
            geoModel.setAngle(vehicleLockCell.getGeoModel().getAngle());

            LockCell deepCopyLockCell = new LockCell(dimension, position, orderNode.getTargetAngle());
            if (null != orderNode.getOtherLevelTargetLock()) {
                LockCell lockCellBody = orderNode.getOtherLevelTargetLock().get(LockLevel.BODY);
                if (null != lockCellBody) {
                    deepCopyLockCell.setLockLevel(LockLevel.BODY);
                    deepCopyLockCell.setBoxType(lockCellBody.getBoxType());
                    deepCopyLockCell.setOpenAngle(lockCellBody.getOpenAngle());
                    deepCopyLockCell = lockCellBody;
                }
                LockCell lockCellFrock = orderNode.getOtherLevelTargetLock().get(LockLevel.FROCK);
                if (null != lockCellFrock) {
                    GeoModel geoModelLevel = lockCellFrock.getGeoModel();
                    Dimension dimensionLevel = geoModelLevel.getDimension();
                    if (dimensionLevel.getFront() > dimension.getFront()) {
                        dimension.setFront(dimensionLevel.getFront());
                    }
                    if (dimensionLevel.getRear() > dimension.getRear()) {
                        dimension.setRear(dimensionLevel.getRear());
                    }
                    if (dimensionLevel.getLeft() > dimension.getLeft()) {
                        dimension.setLeft(dimensionLevel.getLeft());
                    }
                    if (dimensionLevel.getRight() > dimension.getRight()) {
                        dimension.setRight(dimensionLevel.getRight());
                    }
                    if (dimensionLevel.getRadius() > dimension.getRadius()) {
                        dimension.setRadius(dimensionLevel.getRadius());
                    }
                    deepCopyLockCell.setBoxType(lockCellFrock.getBoxType());
                    deepCopyLockCell.setOpenAngle(lockCellFrock.getOpenAngle());
                }
            }
            deepCopyLockCell.setUniqueId(getLockCellUniqueId(pathActionTask.getVehicleUniqueId(), orderNode.getNodePosition().getLocationId()));
            deepCopyLockCell.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
            deepCopyLockCell.setNodeId(orderNode.getNodeId());
            deepCopyLockCell.setLocationId(orderNode.getNodePosition().getLocationId());
            deepCopyLockCell.setNavId(orderNode.getNodeId());
            deepCopyLockCell.setNodeSequence(orderNode.getSequenceId());
            deepCopyLockCell.setTaskId(pathActionTask.getTaskId());
            deepCopyLockCell.setLockLevel(LockLevel.BODY);
            return deepCopyLockCell;
        } else {
            return vehicleLockCell;
        }
    }

}
