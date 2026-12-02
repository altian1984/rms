package com.dao.traffic;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.collision3.model.Box3;
import com.dao.collision3.util.LockUtils;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.common.log.RMSLogService;
import com.dao.entity.device.DeviceEntity;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ActionType;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.GeoModel;
import com.dao.entity.geometry.Position;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.lock.LockRes;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.logic.Elevator;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.memory.GlobalMemory;
import com.dao.model.path.JamModel;
import com.dao.model.path.TrafficJamRelation;
import com.dao.scene.custom.AbstractResourceService;
import com.dao.station.StationService;
import com.dao.tasklog.LogLevel;
import com.dao.traffic.area.entity.LArea;
import com.dao.traffic.cbs.CBSData;
import com.dao.traffic.dto.LockLogRecordInfo;
import com.dao.traffic.dto.LockNextConflictDTO;
import com.dao.traffic.dto.TrafficLockParam;
import com.dao.traffic.log.RunningLogService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.JsonUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.awt.*;
import java.awt.geom.Point2D;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;

import com.dao.util.NullSafeConcurrentMap;

/**
 * @author：AlexTian
 * @date: 2020/3/29
 */
@Slf4j
@Service
public class TrafficGeometricService {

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
    private StationService stationService;

    @Autowired
    private RunningLogService runningLogService;

    @Autowired
    private AbstractResourceService abstractResourceService;

    @Autowired
    private TrafficLockCircleService trafficLockCircleService;

    @Autowired
    private TrafficLockPreLockService trafficLockPreLockService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    public static Map<String, String> elevatorLockMap = new NullSafeConcurrentMap<>();

    /**
     * 获取siteId，logicId的几何系统锁格
     *
     * @param siteId
     * @param areaCode
     * @return
     */
    public GeometricSys3 getGeometricSys(Integer siteId, String areaCode) {

        String skey = siteId + Constant.HYPHEN + areaCode;
        if (null != GlobalMemory.geometricSysMap.get(skey)) {
            return GlobalMemory.geometricSysMap.get(skey);
        } else {
            //初始化几何锁格系统
            GeometricSys3 geometricSys3 = new GeometricSys3(siteId,areaCode);

            // 当前site所有小车
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Map<String, Vehicle> vehicleMap = commonSiteMemory.getVehicleMap();
            if (null != vehicleMap) {
                Iterator<Map.Entry<String, Vehicle>> vehicleMapIterator = vehicleMap.entrySet().iterator();
                while (vehicleMapIterator.hasNext()) {
                    Map.Entry<String, Vehicle> vehicleEntry = vehicleMapIterator.next();
                    if (null != vehicleEntry) {
                        Vehicle vehicle = vehicleEntry.getValue();
                        if (null != vehicle && null != vehicle.getRegister() && vehicle.getRegister() && vehicle.getSiteId() != null && vehicle.getSiteId().equals(siteId)) {
                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicle.getVehicleCode(),vehicle.getVehicleModel());
                            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                            if (null != vehicleInfo && null != vehicleModel && vehicleInfo.isLoginNeedLock()) {
                                if (areaCode.equals(vehicleInfo.getAreaCode())) {
                                    initVehicleInCurrentLogic(vehicleInfo, vehicleModel, geometricSys3);
                                }
                            }
                        }
                    }
                }
            }

            // 根据所有小车状态初始化几何锁格
            GlobalMemory.geometricSysMap.put(skey, geometricSys3);
            return geometricSys3;
        }
    }

    /**
     * 小车登录：其他逻辑区添加小车,不添加锁格.确保锁格系统小车不是Null
     *
     * @param vehicleInfo
     * @param areaCode
     * @param vehicleModel
     * @return
     */
    public boolean initVehicleInLogics(VehicleInfo vehicleInfo, String areaCode, VehicleModel vehicleModel) {
        if (null != vehicleInfo && null != areaCode && null != vehicleModel) {
            GeometricSys3 geometricSys = getGeometricSys(vehicleInfo.getSiteId(), areaCode);
            geometricSys.initVehicleByDimension(vehicleInfo.getId(), vehicleModel.getGeoModel().getDimension());
            return true;
        } else {
            return false;
        }
    }

    /**
     * 小车登录：当前逻辑区添加小车和当前点位的锁格
     *
     * @param vehicleInfo
     * @param vehicleModel
     * @return
     */
    public boolean initVehicleInCurrentLogic(VehicleInfo vehicleInfo, VehicleModel vehicleModel) {
        if (null != vehicleInfo && vehicleInfo.isLoginNeedLock() && null != vehicleInfo.getX() && null != vehicleInfo.getY() && vehicleModel != null) {
            GeometricSys3 geometricSys = getGeometricSys(vehicleInfo.getSiteId(), vehicleInfo.getAreaCode());
//            LockRes lockRes = geometricSys.intiVehicleByGeoModel(vehicleInfo.getId(), vehicleModel.getGeoModel());
            Position position = new Position();
            position.setX(vehicleInfo.getX());
            position.setY(vehicleInfo.getY());
            position.setZ(0);
            GeoModel geoModel = new GeoModel(vehicleModel.getGeoModel().getDimension(), position,  vehicleInfo.getDirection());
            LockRes lockRes = geometricSys.intiVehicleByGeoModelAndNodeId(vehicleInfo.getId(), geoModel, vehicleInfo.getCurrentNaviId());
            if (0 == lockRes.getCode()) {
//                rmsLogService.debug(vehicleInfo.getSiteId(), "小车[{}]登录，添加锁格{}", vehicleInfo.getId(), JsonUtils.toJson(lockRes.getLockCells()));
                Position forkPosition = null;
                if (vehicleModel.getFixTureModel() != null && vehicleModel.getFixTureModel().getGeoModel() != null) {
                    //小车有工装
                    GeoModel forkModel = vehicleModel.getFixTureModel().getGeoModel();
                    forkPosition = new Position();
                    forkPosition.setX(vehicleInfo.getX() + forkModel.getPosition().getX());
                    forkPosition.setY(vehicleInfo.getY() + forkModel.getPosition().getY());
                    LockCell lockCell = new LockCell(vehicleModel.getFixTureModel().getGeoModel().getDimension(), forkPosition, vehicleInfo.getDirection());
                    lockCell.setUniqueId(vehicleInfo.getId() + Constant.HYPHEN + vehicleModel.getFixTureModel().getCode());
                    lockCell.setVehicleUniqueId(vehicleInfo.getId());
                    lockCell.setBoxType(BoxType.Rectangle);
                    lockCell.setNodeId(vehicleInfo.getCurrentNaviId());
                    lockCell.setLocationId(vehicleInfo.getCurrentLocationId());
                    lockCell.setLockLevel(LockLevel.FROCK);
                    geometricSys.forceAddLockCell(lockCell);
                }

                if (!org.springframework.util.CollectionUtils.isEmpty(vehicleInfo.getContainers()) && vehicleInfo.getContainers().size() == 1) {
                    Container container = vehicleInfo.getContainers().get(0);
                    if (container != null && container.getLoadUniqueId() != null) {
                        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
                        Load load = commonSiteMemory.getLoadById(container.getLoadUniqueId());
                        if(load != null){
                            LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                            Dimension dimension = new Dimension();
                            if(loadSpecification != null){
                                dimension = loadSpecification.getDimension();
                            }
                            LockCell lockCell;
                            if(forkPosition != null){
                                lockCell = new LockCell(dimension, forkPosition, container.getLoadAngle());
                            }else{
                                lockCell = new LockCell(dimension, position, container.getLoadAngle());
                            }
                            lockCell.setUniqueId(container.getLoadUniqueId());
                            lockCell.setBoxType(BoxType.Rectangle);
                            lockCell.setNodeId(vehicleInfo.getCurrentNaviId());
                            lockCell.setLocationId(vehicleInfo.getCurrentLocationId());
                            lockCell.setVehicleUniqueId(vehicleInfo.getId());
                            lockCell.setLockLevel(LockLevel.CARGO);
                            geometricSys.forceAddLockCell(lockCell);
                        }
                    }
                }
                return true;
            } else {
                rmsLogService.debug(vehicleInfo.getSiteId(), "小车[{}]登录，强制覆盖锁格{}", vehicleInfo.getId(), JsonUtils.toJson(lockRes.getConflictCells()));
                return false;
            }
        } else {
            return false;
        }
    }

    /**
     * 小车登录：当前逻辑区添加小车和当前点位的锁格 用于内存恢复时候
     *
     * @param vehicleInfo
     * @param vehicleModel
     * @return
     */
    public boolean initVehicleInCurrentLogic(VehicleInfo vehicleInfo, VehicleModel vehicleModel, GeometricSys3 geometricSys) {
        if (null != vehicleInfo && vehicleModel != null) {
            Position position = new Position();
            position.setX(vehicleInfo.getX());
            position.setY(vehicleInfo.getY());
            position.setZ(0);
            GeoModel geoModel = new GeoModel(vehicleModel.getGeoModel().getDimension(), position,  vehicleInfo.getDirection());
            LockRes lockRes = geometricSys.intiVehicleByGeoModel(vehicleInfo.getId(), geoModel);
            if (0 == lockRes.getCode()) {
                Position forkPosition = null;
                if (vehicleModel.getFixTureModel() != null && vehicleModel.getFixTureModel().getGeoModel() != null) {
                    //小车有工装
                    GeoModel forkModel = vehicleModel.getFixTureModel().getGeoModel();
                    forkPosition = new Position();
                    forkPosition.setX(vehicleInfo.getX() + forkModel.getPosition().getX());
                    forkPosition.setY(vehicleInfo.getY() + forkModel.getPosition().getY());
                    LockCell lockCell = new LockCell(vehicleModel.getFixTureModel().getGeoModel().getDimension(), forkPosition, vehicleInfo.getDirection());
                    lockCell.setUniqueId(vehicleInfo.getId() + Constant.HYPHEN + vehicleModel.getFixTureModel().getCode());
                    lockCell.setVehicleUniqueId(vehicleInfo.getId());
                    lockCell.setBoxType(BoxType.Rectangle);
                    lockCell.setNodeId(vehicleInfo.getCurrentNaviId());
                    lockCell.setLocationId(vehicleInfo.getCurrentLocationId());
                    lockCell.setLockLevel(LockLevel.FROCK);
                    geometricSys.forceAddLockCell(lockCell);
                }

                if (!org.springframework.util.CollectionUtils.isEmpty(vehicleInfo.getContainers()) && vehicleInfo.getContainers().size() == 1) {
                    Container container = vehicleInfo.getContainers().get(0);
                    if (container != null && container.getLoadUniqueId() != null) {
                        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
                        Load load = commonSiteMemory.getLoadById(container.getLoadUniqueId());
                        LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                        Dimension dimension = new Dimension();
                        if(loadSpecification != null){
                            dimension = loadSpecification.getDimension();
                        }
                        LockCell lockCell;
                        if(forkPosition != null){
                            lockCell = new LockCell(dimension, forkPosition, container.getLoadAngle());
                        }else{
                            lockCell = new LockCell(dimension, position, container.getLoadAngle());
                        }
                        lockCell.setUniqueId(container.getLoadUniqueId());
                        lockCell.setBoxType(BoxType.Rectangle);
                        lockCell.setNodeId(vehicleInfo.getCurrentNaviId());
                        lockCell.setLocationId(vehicleInfo.getCurrentLocationId());
                        lockCell.setVehicleUniqueId(vehicleInfo.getId());
                        lockCell.setLockLevel(LockLevel.CARGO);
                        geometricSys.forceAddLockCell(lockCell);
                    }
                }
                return true;
            } else {
                rmsLogService.error(vehicleInfo.getSiteId(), "小车[{}]强制覆盖锁格{}", vehicleInfo.getId(), JsonUtils.toJson(lockRes.getConflictCells()));
                return false;
            }
        } else {
            return false;
        }
    }


    /**
     * 删除逻辑区内小车和小车锁格
     *
     * @param siteId
     * @param areaCode
     * @param vehicleUniqueId
     *
     * @return
     */
    public void removeVehicleLockInLogic(Integer siteId, String areaCode, String vehicleUniqueId) {
        if (null != siteId && null != areaCode) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            geometricSys.clearLockCellsByVehicleUniqueId(vehicleUniqueId);
            GeometricSys3 elevatorGeometricSys = getGeometricSys(siteId, "-1");
            elevatorGeometricSys.clearLockCellsByVehicleUniqueId(vehicleUniqueId);
            //rmsLogService.debug(siteId, "小车[{}]登录，删除其他逻辑区[{}]的所有锁格", vehicleUniqueId, logicId);
        }
    }

    /**
     * 删除逻辑区内小车和小车锁格
     *
     * @param siteId
     * @param areaCode
     * @param vehicleUniqueId
     *
     * @return
     */
    public void removeVehicle(Integer siteId, String areaCode, String vehicleUniqueId) {
        if (null != siteId && null != areaCode) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            geometricSys.removeVehicleById(vehicleUniqueId);
            rmsLogService.debug(siteId, "小车[{}]登录，删除其他逻辑区[{}]的小车对象及其锁格", vehicleUniqueId, areaCode);
        }
    }

    public boolean canWriteLog(PathActionTask pathActionTask, OrderNode orderNode, TrafficLockParam trafficLockParam,
                               Integer lockSequenceId, Integer lockActionSequenceId) {
        boolean canWriteLog = true;
        try {
            long currentTime = System.currentTimeMillis();
            LockLogRecordInfo lockLogRecordInfo = null;
            if (GlobalMemory.logRecordInfoMap.containsKey(pathActionTask.getVehicleUniqueId())) {
                lockLogRecordInfo = GlobalMemory.logRecordInfoMap.get(pathActionTask.getVehicleUniqueId());
                if (null != lockLogRecordInfo) {
                    if (pathActionTask.getTaskStepId().equals(lockLogRecordInfo.getTaskId())) {
                        if (null != lockSequenceId && null != lockActionSequenceId) {
                            if (lockSequenceId.equals(lockLogRecordInfo.getLockSequenceId()) && lockActionSequenceId.equals(lockLogRecordInfo.getLockActionSequenceId())) {
                                canWriteLog = false;
                            }
                            if (null != lockLogRecordInfo.getLockSequenceId()) {
                                if (lockLogRecordInfo.getLockSequenceId().intValue() > lockSequenceId.intValue()) {
                                    canWriteLog = false;
                                } else if (lockLogRecordInfo.getLockSequenceId().intValue() == lockSequenceId.intValue()) {
                                    if (null != lockLogRecordInfo.getLockActionSequenceId() && lockLogRecordInfo.getLockActionSequenceId() > lockActionSequenceId.intValue()) {
                                        canWriteLog = false;
                                    }
                                }
                            }
                        } else {
                            if (currentTime - lockLogRecordInfo.getLogTime() < trafficLockParam.getNoChangeTimeout() - 1000) {
                                canWriteLog = false;
                            }
                        }
                    }
                } else {
                    lockLogRecordInfo = new LockLogRecordInfo();
                }
            } else {
                lockLogRecordInfo = new LockLogRecordInfo();
            }
            if (canWriteLog) {
                lockLogRecordInfo.setTaskId(pathActionTask.getTaskStepId());
                lockLogRecordInfo.setLockNodeId(orderNode.getNodeId());
                lockLogRecordInfo.setLockNodeIndex(orderNode.getSequenceId());
                if (null != lockSequenceId && null != lockActionSequenceId) {
                    lockLogRecordInfo.setLockSequenceId(lockSequenceId);
                    lockLogRecordInfo.setLockActionSequenceId(lockActionSequenceId);
                }
                lockLogRecordInfo.setLogTime(currentTime);
            }

            GlobalMemory.logRecordInfoMap.put(pathActionTask.getVehicleUniqueId(), lockLogRecordInfo);
        } catch (Exception exception) {

        }
        return canWriteLog;
    }

    /**
     * 单个锁住住路径点
     *
     * @param siteId
     * @param areaCode
     * @param pathActionTask
     * @param orderNode
     * @return
     */
    public int lockOrderNode(Integer siteId, String areaCode, PathActionTask pathActionTask,
                                 OrderNode orderNode, Map<String, LockNextConflictDTO> lockNextConflictVehicleMap, TrafficLockParam trafficLockParam) {
//        rmsLogService.trace(siteId,"逻辑区[{}]小车[{}]任务[{}]准备锁格[{}]",logicId,pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),orderNode.getNodeId());
        GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
        if (trafficLockParam.isActiveLockEdge()) {
            if (!addBezierNode(geometricSys, pathActionTask, orderNode,trafficLockParam)) {
                if (canWriteLog(pathActionTask, orderNode, trafficLockParam, null, null)) {
                    rmsLogService.trace(siteId,"小车[{}]任务[{}]批量锁点位checkAddBezierNodes失败",pathActionTask.getVehicleCode(),pathActionTask.getTaskId());
                }
                return -1;
            }
        }

        if (!lockElevator(siteId, pathActionTask.getVehicleUniqueId(), orderNode)) {
            rmsLogService.trace(siteId,"小车[{}]任务[{}]锁电梯失败",pathActionTask.getVehicleCode(),pathActionTask.getTaskId());
            return -1;
        }

        try {
            List<VehicleAction> actions = orderNode.getActions();
            if (CollectionUtils.isNotEmpty(actions)) {
                for (VehicleAction vehicleAction : actions) {
                    if (ActionType.LoadTurn.toString().equals(vehicleAction.getActionType()) && ActionState.FINISHED.equals(vehicleAction.getActionState()))  {
                        Map<LockLevel, LockCell> otherLevelLock = orderNode.getOtherLevelLock();
                        if (null != otherLevelLock) {
                            for (Map.Entry<LockLevel, LockCell> entry : otherLevelLock.entrySet()) {
                                if (null != entry.getValue() && BoxType.GOTO_ROTATING.equals(entry.getValue().getBoxType())) {
                                    entry.getValue().setBoxType(BoxType.Rectangle);
                                    rmsLogService.trace(siteId,"旋转货架后，需要GOTO_ROTATING改为Rectangle[{}]", vehicleAction.getActionType());
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            rmsLogService.error(siteId,"旋转货架后，需要GOTO_ROTATING改为Rectangle失败：[{}]", Util.getExceptionInfo(e));
        }

//        LockRes cbsRes = CBSManager.checkLock(pathActionTask, orderNode);
//        if (cbsRes.getCode() != 0) {
//            if (canWriteLog(pathActionTask, orderNode, trafficLockParam, null, null)) {
//                rmsLogService.trace(pathActionTask.getSiteId(),"小车[{}]任务[{}]CBS判断等待[{}]反馈[{}]",pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),orderNode.getNodeId(), Util.GSON.toJson(cbsRes));
//            }
//            return -1;
//        }

        boolean releaseLock = orderNode.isReleaseLock();
        boolean isValid = false;
        if (null != orderNode.getAdditional() && orderNode.getAdditional().containsKey("releaseLockTime")) {
            long releaseLockTime = Long.parseLong(orderNode.getAdditional().get("releaseLockTime").toString());
            isValid = System.currentTimeMillis() - releaseLockTime < 3000 ;
        }
        if (releaseLock && isValid) {
            rmsLogService.trace(pathActionTask.getSiteId(),"小车[{}]任务[{}]锁格[{}]暂停，可能在重算路径",pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),orderNode.getNodeId());
            return -1;
        }

        LockRes lockRes = geometricSys.addOneOrderNode(pathActionTask.getVehicleUniqueId(), orderNode);

        if (0 == lockRes.getCode()) {
            CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            commonSiteMemory.nextLockCell.remove(pathActionTask.getVehicleUniqueId());
            lockNextConflictVehicleMap.remove(pathActionTask.getVehicleUniqueId());

            // CBSManager.lockOrderNode(siteId, areaCode, orderNode, pathActionTask.getOrderEdges());
            orderNode.setReleased(true);
            orderNode.setReleaseTime(System.currentTimeMillis());
            if (null != lockRes.getOrderStep() && null != lockRes.getOrderStep().getSequenceId()) {
                int lockActionSequenceId = lockRes.getOrderStep().getActionSequenceId().intValue();
                int lockSequenceId = lockRes.getOrderStep().getSequenceId().intValue();
                if (canWriteLog(pathActionTask, orderNode, trafficLockParam, lockSequenceId, lockActionSequenceId)) {
                    rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]任务[{}]:NodeSequence [{}] ActionSequence [{}]锁格成功: [{}]",
                            pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), lockSequenceId, lockActionSequenceId, Util.GSON.toJson(lockRes));
                }
                if (null != orderNode.getActions()) {
                    int actionSize = orderNode.getActions().size();
                    boolean isLastActionReleased = false;
                    for (int index = 0; index < actionSize; index++) {
                        VehicleAction vehicleAction = orderNode.getActions().get(index);
                        if (index <= lockActionSequenceId) {
                            vehicleAction.setReleased(true);
                            vehicleAction.setReleaseTime(System.currentTimeMillis());
                            isLastActionReleased = true;
                        } else {
                            if (CollectionUtils.isNotEmpty(vehicleAction.getLevels())
                                    && AdapterType.VEHICLE.equals(vehicleAction.getAdapterType())
                                    && !ActionType.Finish.toString().equalsIgnoreCase(vehicleAction.getActionType())
                                    && !ActionType.Charge.toString().equalsIgnoreCase(vehicleAction.getActionType())
                                    && !ActionType.Fetch.toString().equalsIgnoreCase(vehicleAction.getActionType())
                                    && !ActionType.Put.toString().equalsIgnoreCase(vehicleAction.getActionType())
                                    && !ActionType.Sweep.toString().equalsIgnoreCase(vehicleAction.getActionType())) {
                                if (null == vehicleAction.getLockLevelMap() || vehicleAction.getLockLevelMap().isEmpty()) {
                                } else {
                                    break;
                                }
                            }
                            vehicleAction.setReleased(true);
                            vehicleAction.setReleaseTime(System.currentTimeMillis());
                            isLastActionReleased = true;
//                            if (AdapterType.VEHICLE.equals(vehicleAction.getAdapterType()) || AdapterType.CHARGER.equals(vehicleAction.getAdapterType())) {
//                                //最后一个点位锁住，完成动作前面没有其他动作，或者其他动作也锁格，那么完成动作也要变为release
//                                if (ActionType.Charge.toString().equalsIgnoreCase(vehicleAction.getActionType()) || ActionType.Finish.toString().equalsIgnoreCase(vehicleAction.getActionType())) {
//                                    if (isLastActionReleased || index == lockActionSequenceId + 1) {
//                                        vehicleAction.setReleased(true);
//                                        vehicleAction.setReleaseTime(System.currentTimeMillis());
//                                        isLastActionReleased = true;
//                                    }
//                                }
//                                if (ActionType.Fetch.toString().equalsIgnoreCase(vehicleAction.getActionType())
//                                        || ActionType.Put.toString().equalsIgnoreCase(vehicleAction.getActionType())
//                                        || ActionType.Finish.toString().equalsIgnoreCase(vehicleAction.getActionType())) {
//                                    vehicleAction.setReleased(true);
//                                    vehicleAction.setReleaseTime(System.currentTimeMillis());
//                                    isLastActionReleased = true;
//                                }
//                            } else {
//                                vehicleAction.setReleased(true);
//                                vehicleAction.setReleaseTime(System.currentTimeMillis());
//                                isLastActionReleased = true;
//                            }
                        }
                    }
                }
                List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
                int edgeIndex = orderNode.getSequenceId() - 1;
                if (edgeIndex >= 0 && CollectionUtils.isNotEmpty(orderEdges) && edgeIndex < orderEdges.size()) {
                    orderEdges.get(edgeIndex).setReleased(true);
                    if (null != orderEdges.get(edgeIndex).getActions()) {
                        for (VehicleAction vehicleAction : orderEdges.get(edgeIndex).getActions()) {
                            vehicleAction.setReleased(true);
                            vehicleAction.setReleaseTime(System.currentTimeMillis());
                        }
                    }
                }

                if (null != pathActionTask.getEndIndex() && null != pathActionTask.getEndActionIndex()) {
                    boolean isNeedUpdateEnd = false;
                    if (pathActionTask.getEndIndex().intValue() < lockSequenceId) {
                        isNeedUpdateEnd = true;
                    } else if (pathActionTask.getEndIndex().intValue() == lockSequenceId) {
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
                        return 0;
                    } else  {
                        return 1;
                    }
                } else {
                    pathActionTask.setEndIndex(lockRes.getOrderStep().getSequenceId());
                    pathActionTask.setEndActionIndex(lockRes.getOrderStep().getActionSequenceId());
                    return 0;
                }
            } else {
                runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                        MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_ACTION_CONFLICT,
                        Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId(), JsonUtils.toJson(lockRes)), null);
                return 1;
            }

        } else {
            if (canWriteLog(pathActionTask, orderNode, trafficLockParam, null, null)) {
                rmsLogService.trace(pathActionTask.getSiteId(),"小车[{}]任务[{}]锁格失败[{}]反馈[{}]",pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),orderNode.getNodeId(), Util.GSON.toJson(lockRes));
            }

            CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if(lockRes.getLockCells() != null){
                Map<String,List<LockCell>> failedLock = new HashMap<>();
                failedLock.put(areaCode,lockRes.getLockCells());
                commonSiteMemory.nextLockCell.put(pathActionTask.getVehicleUniqueId(), failedLock);
            }

            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(pathActionTask.getVehicleUniqueId());
            // 锁格中没有小车对象，需要初始化
            if (3 == lockRes.getCode()) {

                if (null != vehicleInfo && vehicleInfo.isLoginNeedLock()) {
                    Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                    if (null != vehicle && null != vehicleModel) {
                        initVehicleInCurrentLogic(vehicleInfo, vehicleModel);
                    }
                }
            }
            LockNextConflictDTO lockNextConflictDTO = lockNextConflictVehicleMap.get(pathActionTask.getVehicleUniqueId());
            if (null == lockNextConflictDTO) {
                lockNextConflictDTO = new LockNextConflictDTO();
                lockNextConflictDTO.setFirstLockFailedTime(System.currentTimeMillis());
                lockNextConflictVehicleMap.put(pathActionTask.getVehicleUniqueId(), lockNextConflictDTO);
            }

            lockNextConflictDTO.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
            lockNextConflictDTO.setTaskId(pathActionTask.getTaskId());
            lockNextConflictDTO.setStepId(pathActionTask.getStep());
            lockNextConflictDTO.setMessage(lockRes.getMsg());
            if (CollectionUtils.isNotEmpty(lockRes.getConflictVehicleUniqueIds())) {
                lockNextConflictDTO.setConflictVehicleUniqueId(lockRes.getConflictVehicleUniqueIds().get(0));
            }
            if (null != orderNode.getNodePosition()) {
                lockNextConflictDTO.setLockFailedLocationId(orderNode.getNodePosition().getLocationId());
            }
            lockNextConflictDTO.setLockFailedOrderNode(orderNode);
            lockNextConflictDTO.setLockFailedSequence(orderNode.getSequenceId());
            runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                    MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_CONFLICT,
                    Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId(), JsonUtils.toJson(lockRes)), null);

            TrafficJamRelation trafficJamRelation = CBSData.trafficJamRelationMap.computeIfAbsent(siteId, k -> new TrafficJamRelation(siteId, areaCode));

            Map<String, List<JamModel>> pathJamMap = trafficJamRelation.getPathJamMap();
            if (null == pathJamMap) {
                pathJamMap = new HashMap<>();
            }
            List<JamModel> jamModels = new ArrayList<>();
            if (CollectionUtils.isNotEmpty(lockRes.getConflictVehicleUniqueIds())) {
                for (String conflictVehicleUniqueId : lockRes.getConflictVehicleUniqueIds()) {
                    JamModel jamModel = new JamModel(conflictVehicleUniqueId, 1);
                    jamModel.setLocationId(orderNode.getNodePosition().getLocationId());
//                    if (orderNode.getSequenceId() + 1 < pathActionTask.getOrderNodes().size()) {
//                        OrderNode next = pathActionTask.getOrderNodes().get(orderNode.getSequenceId() + 1);
//                        jamModel.setNextLocationId(next.getNodePosition().getLocationId());
//                    }
//                    jamModel.setTaskPriority(pathActionTask.getPriority());
//                    int loadCount = 0;
//                    if (null!= vehicleInfo && CollectionUtils.isNotEmpty(vehicleInfo.getContainers())) {
//                        for (Container container : vehicleInfo.getContainers()) {
//                            if ("0".equals(container.getLoadCode())) {
//                                loadCount++;
//                            }
//                        }
//                    }
//                    jamModel.setLoadCount(loadCount);

                    // 要去重，如果jamModels已经有了同样vehicleUniqueId的，就不增加了
                    if (jamModels.stream().noneMatch(j -> j.getVehicleUniqueId().equals(conflictVehicleUniqueId))) {
                        jamModels.add(jamModel);
                    }
                }
                pathJamMap.put(pathActionTask.getVehicleUniqueId(), jamModels);
            }
            trafficJamRelation.setPathJamMap(pathJamMap);
            trafficJamRelation.setSorted(false);

            //wcsLogService.error(vehicle.getSiteId(), "小车[{}]强制覆盖锁格{}", vehicle.getVehicleCode(), Util.GSON.toJson(lockErrDto.getCoveredCellList()));
            return -1;
        }
    }

    /**
     * 批量锁住住路径点
     *
     * @param siteId
     * @param areaCode
     * @param pathActionTask
     * @param orderNodes
     * @return
     */
    public LockRes lockOrderNodes(Integer siteId, String areaCode, PathActionTask pathActionTask,
                                  List<OrderNode> orderNodes, Map<String, LockNextConflictDTO> lockNextConflictVehicleMap, TrafficLockParam trafficLockParam) {

        List<String> nodeIdList = orderNodes.stream().map(orderNode -> orderNode.getNodePosition().getLocationId()).collect(Collectors.toList());
        rmsLogService.trace(siteId,"逻辑区[{}]小车[{}]任务[{}]准备锁格[{}]",areaCode,pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),nodeIdList);

        GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
        if (trafficLockParam.isActiveLockEdge()) {
            if (!checkAddBezierNodes(geometricSys, pathActionTask, orderNodes, trafficLockParam)) {
                if (canWriteLog(pathActionTask, orderNodes.get(orderNodes.size()-1), trafficLockParam, null, null)) {
                    rmsLogService.trace(siteId,"小车[{}]任务[{}]批量锁点位checkAddBezierNodes失败",pathActionTask.getVehicleCode(),pathActionTask.getTaskId());
                }
                return new LockRes(-1,"");
            }
        }

        if (!lockElevator(siteId, pathActionTask.getVehicleUniqueId(), orderNodes)) {
            rmsLogService.trace(siteId,"小车[{}]任务[{}]锁电梯失败",pathActionTask.getVehicleCode(),pathActionTask.getTaskId());
            return new LockRes(-1,"");
        }

//        int endIndex = null != pathActionTask.getEndIndex() ? pathActionTask.getEndIndex() : 0;
//        int endActionIndex = null != pathActionTask.getEndActionIndex() ? pathActionTask.getEndActionIndex() : -1;
//        String currentNodeId = "";
//        String actionId = "";
//        List<OrderNode> orderNodeList = pathActionTask.getOrderNodes();
//        if (CollectionUtils.isNotEmpty(orderNodeList)) {
//            OrderNode orderNode = orderNodeList.get(endIndex);
//            if (null != orderNode) {
//                currentNodeId = orderNode.getNodeId();
//            }
//            List<VehicleAction> actions = orderNode.getActions();
//            if (CollectionUtils.isNotEmpty(actions) && -1 != endActionIndex && endActionIndex < actions.size()) {
//                if (null != actions.get(endActionIndex)) {
//                    actionId = actions.get(endActionIndex).getActionId();
//                }
//            }
//        }

//        LockRes lockRes = geometricSys.batchAddOrderNodes(pathActionTask.getVehicleUniqueId(), orderNodes,
//                currentNodeId, endIndex, actionId, endActionIndex);
        LockRes lockRes = geometricSys.batchAddOrderNodes(pathActionTask.getVehicleUniqueId(), orderNodes);
        rmsLogService.trace(siteId,"小车[{}]任务[{}]批量锁点位反馈[{}]",pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),Util.GSON.toJson(lockRes));
        if (0 == lockRes.getCode()) {

        } else {
            if (canWriteLog(pathActionTask, orderNodes.get(orderNodes.size()-1), trafficLockParam, null, null)) {
                rmsLogService.trace(siteId,"小车[{}]任务[{}]批量锁点位反馈[{}]",pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),Util.GSON.toJson(lockRes));
            }
            CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if(lockRes.getLockCells() != null){
                Map<String,List<LockCell>> failedLock = new HashMap<>();
                failedLock.put(areaCode,lockRes.getLockCells());
                commonSiteMemory.nextLockCell.put(pathActionTask.getVehicleUniqueId(), failedLock);
            }

            if (3 == lockRes.getCode()) {
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(pathActionTask.getVehicleUniqueId());
                if (null != vehicleInfo && vehicleInfo.isLoginNeedLock()) {
                    Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                    if (null != vehicle && null != vehicleModel) {
                        initVehicleInCurrentLogic(vehicleInfo, vehicleModel);
                    }
                }
            }
            LockNextConflictDTO lockNextConflictDTO = lockNextConflictVehicleMap.get(pathActionTask.getVehicleUniqueId());
            if (null == lockNextConflictDTO) {
                lockNextConflictDTO = new LockNextConflictDTO();
                lockNextConflictDTO.setFirstLockFailedTime(System.currentTimeMillis());
                lockNextConflictVehicleMap.put(pathActionTask.getVehicleUniqueId(), lockNextConflictDTO);
            }

            lockNextConflictDTO.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
            lockNextConflictDTO.setTaskId(pathActionTask.getTaskId());
            lockNextConflictDTO.setStepId(pathActionTask.getStep());
            lockNextConflictDTO.setMessage(lockRes.getMsg());
            if (CollectionUtils.isNotEmpty(lockRes.getConflictVehicleUniqueIds())) {
                lockNextConflictDTO.setConflictVehicleUniqueId(lockRes.getConflictVehicleUniqueIds().get(0));
            }
//            if (null != orderNode.getNodePosition()) {
//                lockNextConflictDTO.setLockFailedCellId(orderNode.getNodePosition().getLocationId());
//            }
//            lockNextConflictDTO.setLockFailedSequence(orderNode.getSequenceId());
            lockNextConflictDTO.setLockFailedOrderNode(orderNodes.get(0));
            runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                    MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_CONFLICT,
                    Arrays.asList(pathActionTask.getTaskId(), JsonUtils.toJson(orderNodes.get(0)), JsonUtils.toJson(lockRes)), null);
            //wcsLogService.error(vehicle.getSiteId(), "小车[{}]强制覆盖锁格{}", vehicle.getVehicleCode(), Util.GSON.toJson(lockErrDto.getCoveredCellList()));
        }
        return lockRes;
    }

    /**
     * 能不能锁下一个OrderNode（如果是小车的目标点锁，临时不可走点锁或者其他什么特殊情况，那么不能锁住该点位）
     *
     * @param orderNode
     * @param vehicleInfo
     * @param trafficLockParam
     * @return
     */
    public boolean canLockOrderNode(OrderNode orderNode, VehicleInfo vehicleInfo, TrafficLockParam trafficLockParam, PathActionTask pathActionTask) {
        if (null != orderNode && null != orderNode.getNodePosition()) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId());
            String locationId = orderNode.getNodePosition().getLocationId();
            if (null != locationId) {
                // 不能锁住激活状态急停区的点位
                if (null != trafficLockParam.getEStopLocationIdMap() && trafficLockParam.getEStopLocationIdMap().containsKey(orderNode.getNodePosition().getLocationId())) {
                    rmsLogService.trace(vehicleInfo.getSiteId(), "orderNode[{}] location[{}]在急停区范围内，不能锁格.", orderNode.getNodeId(), orderNode.getNodePosition().getLocationId());
                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                            MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_ESTOP,
                            Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId()), null);
                    return false;
                }
                // 不能锁住其他小车锁住的目标点锁
                if (null != trafficLockParam.getTargetLockedLocations() && trafficLockParam.getTargetLockedLocations().containsKey(orderNode.getNodePosition().getLocationId())
                        && !vehicleInfo.getId().equals(trafficLockParam.getTargetLockedLocations().get(orderNode.getNodePosition().getLocationId()).getVehicleUniqueId())) {
                    rmsLogService.trace(vehicleInfo.getSiteId(), "orderNode[{}] location[{}]不能锁格其他小车[{}]锁住的目标点锁.", orderNode.getNodeId(), orderNode.getNodePosition().getLocationId(),
                            trafficLockParam.getTargetLockedLocations().get(orderNode.getNodePosition().getLocationId()).getVehicleUniqueId());
                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                            MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_TARGET,
                            Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodePosition().getLocationId()), null);
                    if (trafficLockParam.isDriveAway()) {
                        String vehicleUniqueId = trafficLockParam.getTargetLockedLocations().get(orderNode.getNodePosition().getLocationId()).getVehicleUniqueId();
                        VehicleInfo confVehicle = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                        if (null != confVehicle) {
                            try {
                                if (null == commonSiteMemory.getVehicleCurrentTaskId(confVehicle.getVehicleCode(), confVehicle.getVehicleModel())) {
                                    abstractResourceService.driveAway(commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId()),vehicleInfo.getId(), orderNode.getNodePosition().getLocationId(), commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId()),null);
                                }
                            } catch (RMSException e) {
                                runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                        e.getMessage(),null, null);
                            }catch (Exception e){
                                e.printStackTrace();
                            }
                        }
                    }
                    return false;
                }
                // 不能锁住临时不可走点,如果自己已经在这个点位可以锁
                if (null != trafficLockParam.getTempLockLocationIds() && trafficLockParam.getTempLockLocationIds().containsKey(locationId)
                        && !locationId.equals(vehicleInfo.getCurrentLocationId())
                        && !vehicleInfo.getId().equals(trafficLockParam.getTempLockLocationIds().get(locationId).getVehicleUniqueId())) {
                    rmsLogService.trace(vehicleInfo.getSiteId(), "orderNode[{}] location[{}]不能锁住其他小车[{}]临时不可走点.", orderNode.getNodeId(), orderNode.getNodePosition().getLocationId(), trafficLockParam.getTempLockLocationIds().get(locationId).getVehicleUniqueId());
                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                            MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_TEMPORARY,
                            Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId()), null);
                    return false;
                }
                // 重车不能锁货架锁住的存储点
                if (null != trafficLockParam.getStoreLocationLockeMap() && trafficLockParam.getStoreLocationLockeMap().containsKey(locationId)) {
                    LockStoreCellValue lockStoreCellValue = trafficLockParam.getStoreLocationLockeMap().get(locationId);
                    if (null != lockStoreCellValue && null != lockStoreCellValue.getLoadCode() && null == lockStoreCellValue.getTaskId()) {
                        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
                        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                        // 小车和货架不在同一个点的时候  判断是否能够锁住货架所在的点位
                        String loadId = Util.createId(commonSiteMemory.getSiteId(),lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                        if (!locationId.equals(vehicleInfo.getCurrentLocationId())) {
                            if (null != vehicleType && Util.checkVehicleAndLoadHeight(vehicleModel,lockStoreCellValue,commonSiteMemory)
                                    && null != vehicleModel && null != vehicleModel.getGeoModel()
                                    && null != vehicleModel.getGeoModel().getDimension()) {
                                int vehicleWidth = vehicleModel.getGeoModel().getDimension().getLeft() + vehicleModel.getGeoModel().getDimension().getRight();
                                // 宽度超过小车宽度四向可通行
                                Load load = commonSiteMemory.getLoadById(loadId);
                                if(load != null){
                                    LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                                    if(loadSpecification != null){
                                        if (loadSpecification.getWidth() > vehicleWidth + trafficLockParam.getVehicleWidthOffset() && loadSpecification.getLength() > vehicleWidth + trafficLockParam.getVehicleWidthOffset()) {

                                        } else {
                                            if (orderNode.getSequenceId() > 0 && null != pathActionTask.getOrderEdges() && pathActionTask.getOrderEdges().size() > orderNode.getSequenceId() - 1) {
                                                OrderEdge orderEdge = pathActionTask.getOrderEdges().get(orderNode.getSequenceId() - 1);
                                                if (null != orderEdge && null != orderEdge.getRelation()) {
                                                    // 当前Relation 载具的两个腿之间的距离不满足小车通过的安全距离，就不能锁格
                                                    if (Math.abs(lockStoreCellValue.getLoadAngle() - orderEdge.getRelation().getAngle()) < 3
                                                            || Math.abs(Math.abs(lockStoreCellValue.getLoadAngle() - orderEdge.getRelation().getAngle()) - 180) < 3) {
                                                        if (loadSpecification.getWidth() <= vehicleWidth + trafficLockParam.getVehicleWidthOffset()) {
                                                            rmsLogService.trace(vehicleInfo.getSiteId(), "orderNode[{}] location[{}]不能锁货架锁住的存储点,载具腿间距[{}]小于小车通过的宽度[{}] + 预留安全宽度[{}].", orderNode.getNodeId(), orderNode.getNodePosition().getLocationId(), loadSpecification.getWidth(), vehicleWidth, trafficLockParam.getVehicleWidthOffset());
                                                            runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                                                    MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_VEHICLE_WIDTH_OFFSET,
                                                                    Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId(), String.valueOf(loadSpecification.getWidth()), String.valueOf(vehicleWidth), String.valueOf(trafficLockParam.getVehicleWidthOffset())), null);
                                                            return false;
                                                        }
                                                    } else if (Math.abs(Math.abs(lockStoreCellValue.getLoadAngle() - orderEdge.getRelation().getAngle()) - 90) < 3
                                                            || Math.abs(Math.abs(lockStoreCellValue.getLoadAngle() - orderEdge.getRelation().getAngle()) - 270) < 3) {
                                                        if (loadSpecification.getLength() <= vehicleWidth + trafficLockParam.getVehicleWidthOffset()) {
                                                            rmsLogService.trace(vehicleInfo.getSiteId(), "orderNode[{}] location[{}]不能锁货架锁住的存储点,载具腿间距[{}]小于小车通过的宽度[{}] + 预留安全宽度[{}].", orderNode.getNodeId(), orderNode.getNodePosition().getLocationId(), loadSpecification.getLength(), vehicleWidth, trafficLockParam.getVehicleWidthOffset());
                                                            runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                                                    MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_VEHICLE_WIDTH_OFFSET,
                                                                    Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId(), String.valueOf(loadSpecification.getLength()), String.valueOf(vehicleWidth), String.valueOf(trafficLockParam.getVehicleWidthOffset())), null);
                                                            return false;
                                                        }
                                                    } else {
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        //查看载具锁是否有任务，任务是否是当前任务
                        String loadTaskId = commonSiteMemory.getLoadLockMap().get(loadId);
                        if(!orderNode.getTaskId().equals(loadTaskId)){
                            if (null != vehicleType && Util.checkVehicleAndLoadHeight(vehicleModel,lockStoreCellValue,commonSiteMemory)) {
                                if (CollectionUtils.isNotEmpty(vehicleInfo.getContainers())) {
                                    List<String> list = new ArrayList<>();
                                    for (Container container : vehicleInfo.getContainers()) {
                                        if (null == container) {
                                            continue;
                                        } else {
                                            if (null == container.getLoadUniqueId()) {
                                                continue;
                                            } else {
                                                if (container.getLoadUniqueId().equals(loadId)) {
                                                    list = new ArrayList<>();
                                                    break;
                                                } else {
                                                    list.add(container.getLoadUniqueId());
                                                }
                                            }
                                        }
                                    }
                                    if (CollectionUtils.isNotEmpty(list)) {
                                        rmsLogService.trace(vehicleInfo.getSiteId(), "任务[{}] orderNode[{}] location[{}]重车不能锁货架[{}]锁住的存储点.", pathActionTask.getTaskId(),
                                                orderNode.getNodeId(), orderNode.getNodePosition().getLocationId(), JsonUtils.toJson(list));
                                        runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                                MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_LOAD_STORAGE,
                                                Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId()), null);
                                        return false;
                                    }
                                }
                            } else {
                                if (null != vehicleInfo && locationId.equals(vehicleInfo.getCurrentLocationId())) {
                                } else {
                                    rmsLogService.trace(vehicleInfo.getSiteId(), "任务[{}] orderNode[{}] location[{}]重车不能锁货架[{}]锁住的存储点.", pathActionTask.getTaskId(),
                                            orderNode.getNodeId(), orderNode.getNodePosition().getLocationId(), loadId);
                                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                            MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_LOAD_STORAGE,
                                            Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId()), null);
                                    return false;
                                }
                            }
                        }
                    }
                }

                VehicleAction arriveAction = orderNode.getCellEventAction().get(ActionType.ArriveStation.toString());
                if(arriveAction != null){
                    boolean canArriveStation = stationService.canArriveStation(pathActionTask.getSiteId(), arriveAction);
                    if (!canArriveStation) {
                        rmsLogService.trace(vehicleInfo.getSiteId(), "orderNode[{}] location[{}]小车还没有满足进站条件.", orderNode.getNodeId(), orderNode.getNodePosition().getLocationId());
                        runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                                MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_ARRIVE_STATION,
                                Arrays.asList(pathActionTask.getTaskId(), orderNode.getNodeId()), null);
                    }
                    return canArriveStation;
                }
                // 通道锁

                //区域锁
                boolean areaLock = canLockArea(orderNode,vehicleInfo,trafficLockParam,pathActionTask);
                if(!areaLock){
                    return areaLock;
                }

                boolean deviceLock = canLockDeviceArea(vehicleInfo.getSiteId(),orderNode,null,vehicleInfo);
                if(!deviceLock){
                    return deviceLock;
                }
            }
        }
        return true;
    }

//    /**
//     * 能不能锁下一批OrderNodes（如果是小车的目标点锁，临时不可走点锁或者其他什么特殊情况，那么不能锁住该点位）
//     *
//     * @param orderNodes
//     * @param vehicleInfo
//     * @param trafficLockParam
//     * @return
//     */
//    public boolean canLockOrderNodes(List<OrderNode> orderNodes, VehicleInfo vehicleInfo, TrafficLockParam trafficLockParam, Integer siteId) {
//        if (null != orderNodes) {
//            for (OrderNode orderNode : orderNodes) {
//                if (!canLockOrderNode(orderNode, vehicleInfo, trafficLockParam, siteId)) {
//                    return false;
//                }
//            }
//        }
//        return true;
//    }

    public boolean canLockArea(OrderNode orderNode, VehicleInfo vehicleInfo, TrafficLockParam trafficLockParam, PathActionTask pathActionTask){
        boolean flag = true;
        try {
            if(orderNode != null){
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId());
                if(!commonSiteMemory.getLAreaMap().isEmpty()){
                    List<String> conflictZones = checkConflictZone(vehicleInfo,orderNode,trafficLockParam.getLAreaList());
                    if(!CollectionUtils.isEmpty(conflictZones)){
                        //看下冲突的能不能锁中
                        for(String lAreaCode : conflictZones){
                            LArea lArea = commonSiteMemory.getLArea(lAreaCode);
                            if(lArea != null){
                                if(!commonSiteMemoryService.canLockAreaTask(lArea,pathActionTask.getTaskId(),vehicleInfo,commonSiteMemory)){
                                    flag = false;
                                    break;
                                }
                            }
                        }
                    }
                }
                if(!flag){
                    //准备解除除自身所在的区域锁
                    commonSiteMemory.unlockAreaByTask(orderNode.getNodePosition().getLocationId(), pathActionTask.getTaskId(),vehicleInfo.getId());
                }
            }
        }catch (Exception e){
            rmsLogService.error(pathActionTask.getSiteId(),"任务[{}]锁点位[{}]时尝试锁区域锁失败:{}",pathActionTask.getTaskId(),orderNode.getNodePosition().getLocationId(),Util.getExceptionInfo(e));
            flag = false;
        }
        return flag;
    }

    /**
     * 单个解锁路径点位
     *
     * @param siteId
     * @param areaCode
     * @param vehicleUniqueId
     * @param orderNode
     */
    public void unlockOrderNode(Integer siteId, String areaCode, String vehicleUniqueId, OrderNode orderNode, String taskId) {
        if (null != siteId && areaCode != null) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            geometricSys.deleteOrderNode(vehicleUniqueId, orderNode);

            unlockElevator(siteId, vehicleUniqueId, orderNode);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            commonSiteMemory.unlockAreaByTask(orderNode.getNodePosition().getLocationId(), taskId, vehicleUniqueId);
            trafficLockPreLockService.removePreLockByOrderNode(siteId, vehicleUniqueId, orderNode);
            trafficLockCircleService.removeCircle(siteId, orderNode, vehicleUniqueId, taskId);
            commonSiteMemoryService.unlockTaskDevice(orderNode.getNodePosition().getLocationId(),null,taskId,commonSiteMemory);
        }
    }

    public void unlockElevatorOrderNode(Integer siteId, String areaCode, String vehicleUniqueId, String nodeId) {
        if (null != siteId && areaCode != null) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            geometricSys.deleteLockCellByVehicleUniqueIdAndNodeId(vehicleUniqueId, nodeId);
        }
    }

    /**
     * 批量解锁路径点位
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param orderNodes
     */
    public void unlockOrderNodes(Integer siteId, String vehicleUniqueId, String currentLocationId, List<OrderNode> orderNodes, String taskId) {
        if (CollectionUtils.isNotEmpty(orderNodes)) {
            for(OrderNode orderNode : orderNodes){
                if(!currentLocationId.equals(orderNode.getNodePosition().getLocationId())){
                    unlockOrderNode(siteId, orderNode.getAreaCode(), vehicleUniqueId, orderNode, taskId);
                }
            }
        }
    }

    /**
     * 删除当前点位以外的锁格
     *
     * @param siteId
     * @param vehicleInfo
     * @param vehicleUniqueId
     * @param currentNaviId
     * @param removeCircle
     * @param commonSiteMemory
     */
    public void removeAllExceptCurrent(Integer siteId, VehicleInfo vehicleInfo, String vehicleUniqueId, String currentNaviId, boolean removeCircle, CommonSiteMemory commonSiteMemory) {
        if (null != siteId && vehicleInfo != null && null != vehicleInfo.getAreaCode()) {
            String areaCode = vehicleInfo.getAreaCode();
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            geometricSys.deleteAllNodeAndKeepNodeId(vehicleUniqueId, currentNaviId);
            if (removeCircle) {
                geometricSys.removeBoxByVehicleUniqueIdAndNodeIdAndBoxTypeAndLockLevel(vehicleUniqueId,currentNaviId, BoxType.Circle, LockLevel.BODY);
                VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
                if (vehicleType != null) {
                    List<LockCell> lockCells = geometricSys.getLockCellsByVehicleUniqueId(vehicleInfo.getId());
                    boolean needInit = true;
                    for (LockCell lockCell : lockCells) {
                        if (vehicleInfo.getCurrentLocationId().equals(lockCell.getLocationId()) || vehicleInfo.getCurrentNaviId().equals(lockCell.getNavId())) {
                            needInit = false;
                            break;
                        }
                    }
                    //在登陆
                    if (needInit && vehicleInfo.isLoginNeedLock()) {
                        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                        initVehicleInCurrentLogic(vehicleInfo, vehicleModel);
                    }
                }

            }
            trafficLockCircleService.removeAllCircle(siteId, vehicleUniqueId);
            trafficLockPreLockService.removeLockByVehicle(vehicleInfo);
        }
    }

    /**
     * 删除其他逻辑区的锁格
     *
     * @param siteId
     * @param areaCode
     * @param vehicleUniqueId
     *
     */
    public void removeOtherLogic(Integer siteId, String areaCode, String vehicleUniqueId) {
        if (null != siteId && areaCode != null) {
            //登录时候看其他逻辑区有没有这个车的锁格，如果有需要删除其他逻辑区该车的锁格
            Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
            if (null != layout && layout.getAreaList() != null) {
                Map<String,LogicMap> logicMaps = layout.getAreaList();
                for (LogicMap logicMap : logicMaps.values()) {
                    if (null == logicMap || logicMap.getAreaCode().equals(areaCode)) {
                        continue;
                    }
                    removeVehicleLockInLogic(siteId, logicMap.getAreaCode(), vehicleUniqueId);
                }
            }
        }
    }

    /**
     * 获取小车的锁格
     *
     * @param siteId
     * @param areaCode
     * @param vehicleUniqueId
     */
    public List<LockCell> getLockCellByVehicleUniqueId(Integer siteId, String areaCode, String vehicleUniqueId) {
        if (null != siteId && areaCode != null) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            return geometricSys.getLockCellsByVehicleUniqueId(vehicleUniqueId);
        } else {
            return null;
        }
    }

    /**
     * 锁住当前点位的本体圆形锁格
     *
     * @param siteId
     * @param areaCode
     * @param lockCell
     */
    public boolean canLockCircle(Integer siteId, String areaCode, LockCell lockCell) {
        if (null != siteId && areaCode != null && null != lockCell) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            LockRes lockRes = geometricSys.addStackLockCell(lockCell);
            if (null != lockRes && 0 == lockRes.getCode()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取点位的锁格
     *
     * @param siteId
     * @param areaCode
     * @param nodeId
     */
    public boolean canLockNodeId(Integer siteId, String areaCode, String nodeId, String vehicleUniqueId) {
        if (null != siteId && areaCode != null) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            List<LockCell> lockCells = geometricSys.getLockedCellByNodeId(nodeId);
            if (CollectionUtils.isNotEmpty(lockCells)) {
                for (LockCell lockCell : lockCells) {
                    if (!vehicleUniqueId.equals(lockCell.getVehicleUniqueId())) {
                        return false;
                    }
                }
                return true;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    /**
     * 获取点位的锁格的小车唯一ID
     *
     * @param siteId
     * @param areaCode
     * @param nodeId
     */
    public LockCell getLockVehicleUniqueId(Integer siteId, String areaCode, String nodeId, String vehicleUniqueId) {
        if (null != siteId && areaCode != null) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            List<LockCell> lockCells = geometricSys.getLockedCellByNodeId(nodeId);
            if (CollectionUtils.isNotEmpty(lockCells)) {
                for (LockCell lockCell : lockCells) {
                    if (!vehicleUniqueId.equals(lockCell.getVehicleUniqueId())) {
                        return lockCell;
                    }
                }
                return null;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    /**
     * 获取小车当前点位的本体锁格
     *
     * @param siteId
     * @param areaCode
     * @param nodeId
     */
    public LockCell getVehicleCurrentLockCell(Integer siteId, String areaCode, String nodeId, String vehicleUniqueId) {
        if (null != siteId && areaCode != null) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            List<LockCell> lockCells = geometricSys.getLockedCellByNodeId(nodeId);
            if (CollectionUtils.isNotEmpty(lockCells)) {
                for (LockCell lockCell : lockCells) {
                    if (vehicleUniqueId.equals(lockCell.getVehicleUniqueId()) && LockLevel.BODY.equals(lockCell.getLockLevel())) {
                        return lockCell;
                    }
                }
                return null;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    /**
     * 获取小车当前点位的本体锁格
     *
     * @param siteId
     * @param areaCode
     * @param nodeId
     */
    public List<LockCell> getOrderNodeLockCells(Integer siteId, String areaCode, String nodeId) {
        if (null != siteId && areaCode != null) {
            GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
            List<LockCell> lockCells = geometricSys.getLockedCellByNodeId(nodeId);
            return lockCells;
        } else {
            return null;
        }
    }

    /**
     * 检查是否可以增加贝塞尔曲线锁格方法。默认半个车身锁一次
     *
     * @param geometricSys 锁格
     * @param pathActionTask 逻辑区ID
     * @param orderNode 小车ID
     *
     * @return
     */
    public boolean checkAddBezierNode(GeometricSys3 geometricSys, PathActionTask pathActionTask, OrderNode orderNode) {
        int sequenceId = orderNode.getSequenceId();
        if (sequenceId > 0) {
            OrderNode preNode = pathActionTask.getOrderNodes().get(sequenceId - 1);
            OrderEdge orderEdge = pathActionTask.getOrderEdges().get(sequenceId - 1);
            if (ActionState.FINISHED.equals(orderEdge.getActionState()) || ActionState.FINISHED.equals(orderNode.getActionState())) {
                return true;
            }
            List<Point2D> controlPoints = new ArrayList<>();
            String releationId = null;
            if (null != orderEdge.getRelation()) {
                releationId= orderEdge.getRelation().getRelationId();
                if (null != orderEdge.getRelation().getControlPoints()) {
                    for (Map<String,Integer> point : orderEdge.getRelation().getControlPoints()) {
                        if (null != point && null != point.get("x") && null != point.get("y")) {
                            Point2D point2D = new Point(point.get("x"), point.get("y"));
                            controlPoints.add(point2D);
                        }
                    }
                }
//                if (null != orderEdge.getRelation().getControl1()) {
//                    Point2D point2D1 = new Point(orderEdge.getRelation().getControl1().get("x"), orderEdge.getRelation().getControl1().get("y"));
//                    controlPoints.add(point2D1);
//                }
//                if (null != orderEdge.getRelation().getControl2()) {
//                    Point2D point2D2 = new Point(orderEdge.getRelation().getControl2().get("x"), orderEdge.getRelation().getControl2().get("y"));
//                    controlPoints.add(point2D2);
//                }
                LockRes lockRes = geometricSys.checkAddBezierNode(pathActionTask.getVehicleUniqueId(), preNode, orderNode, controlPoints, releationId);
                if (null != lockRes && 0 == lockRes.getCode()) {
                    return true;
                } else {
                    rmsLogService.trace(pathActionTask.getSiteId(),"逻辑区[{}]小车[{}]任务[{}]准备锁格addBezierNode [{}],getConflictCells:[{}]", geometricSys.getLogicId(),
                            pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), releationId, lockRes.getConflictVehicleUniqueIds());
                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                            MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_EDGE_CONFLICT,
                            Arrays.asList(pathActionTask.getTaskId(), JsonUtils.toJson(orderEdge), JsonUtils.toJson(lockRes.getConflictVehicleUniqueIds())), null);
                    return false;
                }
            } else {
                rmsLogService.trace(pathActionTask.getSiteId(),"逻辑区[{}]小车[{}]任务[{}]准备锁格addBezierNode [{}], Relation为null", geometricSys.getLogicId(),
                        pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),orderEdge.getEdgeId());
                return false;
            }
        } else {
            return true;
        }
    }

    /**
     * 检查是否可以增加贝塞尔曲线锁格方法。默认半个车身锁一次
     *
     * @param geometricSys 锁格
     * @param pathActionTask 逻辑区ID
     * @param orderNodes 小车ID
     *
     * @return
     */
    public boolean checkAddBezierNodes(GeometricSys3 geometricSys, PathActionTask pathActionTask, List<OrderNode> orderNodes, TrafficLockParam trafficLockParam) {
        for (OrderNode orderNode : orderNodes) {
            if(!checkAddBezierNode(geometricSys, pathActionTask, orderNode)) {
                return false;
            }
        }
        for (OrderNode orderNode : orderNodes) {
            addBezierNode(geometricSys, pathActionTask, orderNode, trafficLockParam);
        }
        return true;
    }

    /**
     * 增加贝塞尔曲线锁格方法。默认半个车身锁一次
     *
     * @param geometricSys 锁格
     * @param pathActionTask 逻辑区ID
     * @param orderNode 小车ID
     * @return
     */
    public boolean addBezierNode(GeometricSys3 geometricSys, PathActionTask pathActionTask, OrderNode orderNode, TrafficLockParam trafficLockParam) {
        int sequenceId = orderNode.getSequenceId();
        if (sequenceId > 0) {
            OrderNode preNode = pathActionTask.getOrderNodes().get(sequenceId - 1);
            OrderEdge orderEdge = pathActionTask.getOrderEdges().get(sequenceId - 1);
            if (ActionState.FINISHED.equals(orderEdge.getActionState()) || ActionState.FINISHED.equals(orderNode.getActionState())) {
                return true;
            }
            List<Point2D> controlPoints = new ArrayList<>();
            String releationId = null;
            if (null != orderEdge.getRelation()) {
                releationId= orderEdge.getRelation().getRelationId();
                if (null != orderEdge.getRelation().getControlPoints()) {
                    for (Map<String,Integer> point : orderEdge.getRelation().getControlPoints()) {
                        if (null != point && null != point.get("x") && null != point.get("y")) {
                            Point2D point2D = new Point(point.get("x"), point.get("y"));
                            controlPoints.add(point2D);
                        }
                    }
                }
//                if (null != orderEdge.getRelation().getControl1()) {
//                    Point2D point2D1 = new Point(orderEdge.getRelation().getControl1().get("x"), orderEdge.getRelation().getControl1().get("y"));
//                    controlPoints.add(point2D1);
//                }
//                if (null != orderEdge.getRelation().getControl2()) {
//                    Point2D point2D2 = new Point(orderEdge.getRelation().getControl2().get("x"), orderEdge.getRelation().getControl2().get("y"));
//                    controlPoints.add(point2D2);
//                }
                LockRes lockRes = geometricSys.addBezierNode(pathActionTask.getVehicleUniqueId(), preNode, orderNode, controlPoints, releationId);
                if (null != lockRes && 0 == lockRes.getCode()) {
                    CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId());
                    commonSiteMemory.nextLockCell.remove(pathActionTask.getVehicleUniqueId());
                    return true;
                } else {
                    if (canWriteLog(pathActionTask, orderNode, trafficLockParam, null, null)) {
                        rmsLogService.trace(pathActionTask.getSiteId(),"逻辑区[{}]小车[{}]任务[{}]准备锁格addBezierNode [{}]",geometricSys.getLogicId(),
                                pathActionTask.getVehicleCode(),pathActionTask.getTaskId(),orderNode.getNodeId());
                    }

                    CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId());
                    if(lockRes != null && lockRes.getLockCells() != null){
                        Map<String,List<LockCell>> failedLock = new HashMap<>();
                        failedLock.put(orderNode.getAreaCode(),lockRes.getLockCells());
                        commonSiteMemory.nextLockCell.put(pathActionTask.getVehicleUniqueId(), failedLock);
                    }
                    runningLogService.saveTrafficLockRunningLog(pathActionTask.getSiteId(), pathActionTask.getVehicleUniqueId(), LogLevel.INFO, pathActionTask,
                            MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_EDGE_CONFLICT,
                            Arrays.asList(pathActionTask.getTaskId(), JsonUtils.toJson(lockRes)),null);
                    return false;
                }
            } else {
                return false;
            }

        } else {
            return true;
        }
    }

    /**
     * 删除小车在线上的锁格
     *
     * @param siteId
     * @param areaCode
     * @param vehicleUniqueId
     * @param orderEdge
     * @return
     */
    public boolean removeBoxByVehicleUniqueIdAndEdgeId(Integer siteId, String areaCode, String vehicleUniqueId, OrderEdge orderEdge) {
        GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
        String relationId = null;
        if (null != orderEdge.getRelation()) {
            relationId = orderEdge.getRelation().getRelationId();
        }
        geometricSys.removeBoxByVehicleUniqueIdAndEdgeId(vehicleUniqueId, relationId);
        return true;
    }

    public boolean lockElevator(Integer siteId, String vehicleUniqueId, OrderNode orderNode) {
        if (null != orderNode.getActions()) {
            String deviceId = null;
            for (VehicleAction vehicleAction : orderNode.getActions()) {
                if (null != vehicleAction && ActionType.Open.toString().equalsIgnoreCase(vehicleAction.getActionType())) {
                    deviceId = vehicleAction.getDeviceId();
                    break;
                }
            }
            if (null != deviceId) {
                DeviceEntity deviceEntity = GlobalMemory.deviceMap.get(deviceId);
                if (null != deviceEntity && "ELEVATOR".equals(deviceEntity.getDeviceTypeCode())) {
                    String elevatorCode= deviceEntity.getDeviceLocation();
                    String key = siteId + Constant.HYPHEN + elevatorCode;
                    if (elevatorLockMap.containsKey(key) && !vehicleUniqueId.equals(elevatorLockMap.get(key))) {
                        rmsLogService.trace(siteId,"小车[{}]锁电梯失败冲突小车[{}]", vehicleUniqueId, elevatorLockMap.get(key));
                        runningLogService.saveTrafficLockRunningLog(siteId, vehicleUniqueId, LogLevel.INFO, null,
                                MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_LOCK_FAILED_ELEVATOR_CONFLICT,
                                Arrays.asList(vehicleUniqueId, key, elevatorLockMap.get(key)), null);
                        return false;
                    } else {
                        elevatorLockMap.put(key, vehicleUniqueId);
                        rmsLogService.trace(siteId,"小车[{}]锁电梯[{}]", vehicleUniqueId, elevatorCode);
                    }
                }
            }

        }
        return true;
    }

    public boolean lockElevator(Integer siteId, String vehicleUniqueId, List<OrderNode> orderNodes) {
        for (OrderNode orderNode : orderNodes) {
            if(!lockElevator(siteId, vehicleUniqueId, orderNode)) {
                return false;
            }
        }
        return true;
    }

    public void unlockElevator(Integer siteId, String vehicleUniqueId, OrderNode orderNode) {
        if (null != orderNode.getActions()) {
            String deviceId = null;
            for (VehicleAction vehicleAction : orderNode.getActions()) {
                if (null != vehicleAction && ActionType.Close.toString().equalsIgnoreCase(vehicleAction.getActionType())) {
                    deviceId = vehicleAction.getDeviceId();
                    break;
                }
            }
            if (null != deviceId) {
                DeviceEntity deviceEntity = GlobalMemory.deviceMap.get(deviceId);
                if (null != deviceEntity && "ELEVATOR".equals(deviceEntity.getDeviceTypeCode())) {
                    String elevatorCode= deviceEntity.getDeviceLocation();
                    if (!isElevatorLocation(siteId, elevatorCode, orderNode)) {
                        String key = siteId + Constant.HYPHEN + elevatorCode;
                        String lockedVehicle = elevatorLockMap.get(key);
                        if (vehicleUniqueId.equals(lockedVehicle)) {
                            elevatorLockMap.remove(key);
                            rmsLogService.trace(siteId,"小车[{}]解锁电梯[{}]", vehicleUniqueId, elevatorCode);
                        } else {
                            rmsLogService.trace(siteId,"小车[{}]解锁电梯[{}]失败，电梯是其他小车[{}]锁住", vehicleUniqueId, elevatorCode, lockedVehicle);
                        }
                    }
                }
            }
        }
    }

    private boolean isElevatorLocation(Integer siteId, String elevatorCode, OrderNode orderNode) {
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        String locationId = orderNode.getNodePosition().getLocationId();
        if (null != layout && null != layout.getElevatorList()) {
            for(Elevator elevator : layout.getElevatorList()) {
                if (null != elevator && elevatorCode.equals(elevator.getCode())) {
                    if (null != elevator.getInteriorCell() && elevator.getInteriorCell().contains(locationId)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void unlockElevator(Integer siteId, String elevatorCode) {
        String key = siteId + Constant.HYPHEN + elevatorCode;
        elevatorLockMap.remove(key);
        rmsLogService.trace(siteId,"强制解锁电梯[{}]", elevatorCode);

    }

    public void forceUnlockElevator(Integer siteId, String vehicleUniqueId, String locationId) {
        try {
            Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
            if (null != layout && null != layout.getElevatorList()) {
                for(Elevator elevator : layout.getElevatorList()) {
                    if (null != elevator) {
                        if (null != elevator.getInteriorCell() && elevator.getInteriorCell().contains(locationId)) {
                            continue;
                        }
                        String key = siteId + Constant.HYPHEN + elevator.getCode();
                        if (vehicleUniqueId.equals(elevatorLockMap.get(key))) {
                            elevatorLockMap.remove(key);
                            rmsLogService.trace(siteId,"任务取消或者结束，小车[{}]不在电梯里，强制解锁电梯[{}]", vehicleUniqueId, elevator.getCode());
                        }
                    }
                }
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, "收到adapter取消小车[{}]forceUnlockElevator出现异常:{}", vehicleUniqueId, Util.getExceptionInfo(e));
        }

    }

    public void forceAddCircle(PathActionTask pathActionTask, TrafficLockParam trafficLockParam) {
        if (!"Skip".equalsIgnoreCase(trafficLockParam.getCheckConflictWithCircle())) {
            trafficLockCircleService.forceAddCircle(pathActionTask, trafficLockParam.getCheckConflictWithCircle());
        }
    }
    /**
     * 检查小车锁格是否碰撞到标记的载具旋转圆形
     *
     * @param orderNode
     * @param pathActionTask
     */
    public boolean isOrderNodeConflictWithCircle(OrderNode orderNode, PathActionTask pathActionTask) {
        rmsLogService.trace(pathActionTask.getSiteId(),"逻辑区[{}]小车[{}]任务[{}]要通过标记的圆形需要锁住下一格[{}]", orderNode.getAreaCode(), pathActionTask.getVehicleCode(),
                pathActionTask.getTaskId(), orderNode.getNodeId());
        GeometricSys3 geometricSys = getGeometricSys(pathActionTask.getSiteId(), orderNode.getAreaCode());
        return trafficLockCircleService.isOrderNodeConflictWithCircle(pathActionTask.getSiteId(), orderNode, pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), geometricSys);
    }

    /**
     * 通道内的空车往通道外开时被重车堵路，当前空车可以进行重算
     * @param orderNode
     * @param nextNode
     * @return
     */
    public boolean tunnelCanReExecute(Integer siteId, OrderNode orderNode,OrderNode nextNode){
        boolean flag = false;
        if(orderNode != null && nextNode != null){
            try {
                String vehicleUniqueId = orderNode.getVehicleUniqueId();
                if(vehicleUniqueId != null
                        && orderNode.getCellEventAction().containsKey(ActionType.Tunnel.toString())){
                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                    VehicleInfo nextVehicleInfo = commonSiteMemory.getVehicleInfoMap().values().stream().filter(info->nextNode.getNodePosition().getLocationId().equals(info.getCurrentLocationId())).findFirst().orElse(null);
                    if(vehicleInfo != null && orderNode.getNodePosition().getLocationId().equals(vehicleInfo.getCurrentLocationId()) && nextVehicleInfo != null){
                        //当前点的任务的小车需要校验是否跑到这个点了，并且对面node不是通道点并且点上有带着货架的小车
                        boolean vehicleEmpty = checkVehicleEmpty(vehicleInfo);
                        boolean nextVehicleEmpty = checkVehicleEmpty(nextVehicleInfo);
                        if(vehicleEmpty && !nextVehicleEmpty){
                            PathActionTask nextVehiclePathTask = commonSiteMemory.getPathActionTaskByVehicle(nextVehicleInfo.getVehicleCode(),nextVehicleInfo.getVehicleModel());
                            if(nextVehiclePathTask == null){
                                //对面的车任务不存在
                                flag = true;
                            }else{
                                //对面的车经过当前这个点
                                List<OrderNode> orderNodes = nextVehiclePathTask.getOrderNodes();
                                if(!CollectionUtils.isEmpty(orderNodes)){
                                    Integer startIndex = nextVehiclePathTask.getStartIndex();
                                    if(startIndex == null){
                                        startIndex = 0;
                                    }
                                    for(int i = startIndex;i < orderNodes.size();i++){
                                        OrderNode node = orderNodes.get(i);
                                        if(node.getNodePosition().getLocationId().equals(nextVehicleInfo.getCurrentLocationId()) && node.isReleased()){
                                            //查看下一个点
                                            if(i + 1 >= orderNodes.size()){
                                                //当前没有下一个点了
                                                flag = true;
                                                break;
                                            }else{
                                                OrderNode nodeNext = orderNodes.get(i+1);
                                                //下一个点就是希望重算的空车的当前点
                                                if(orderNode.getNodeId().equals(nodeNext.getNodeId())){
                                                    flag = true;
                                                    break;
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            flag = true;
                        }
                    }
                }
            } catch (Exception e) {
                rmsLogService.error(siteId,"orderNode [{}] nextNode [{}] tunnelCanReExecute 异常[{}]", orderNode.getNodeId(), nextNode.getNodeId(), Util.getExceptionInfo(e));
            }
        }

        return flag;
    }

    public boolean checkVehicleEmpty(VehicleInfo vehicleInfo){
        if(vehicleInfo != null && !CollectionUtils.isEmpty(vehicleInfo.getContainers())){
            for(Container container : vehicleInfo.getContainers()){
                if(container != null && !StringUtils.isEmpty(container.getLoadCode()) && !"0".equals(container.getLoadCode())){
                    return false;
                }
            }
        }
        return true;
    }
    /**
     * 删除小车锁格
     *
     * @param siteId
     * @param areaCode
     * @param uniqueId
     * @return
     */
    public boolean removeBoxByUniqueId (Integer siteId, String areaCode, String uniqueId) {
        GeometricSys3 geometricSys = getGeometricSys(siteId, areaCode);
        geometricSys.removeBoxByUniqueId(uniqueId);
        return true;
    }

    /**
     * 获取要锁的OrderNode碰撞的所有区域Code
     *
     * @param orderNode
     * @param areaList
     * @return
     */
    public List<String> checkConflictZone(VehicleInfo vehicleInfo, OrderNode orderNode, List<LArea> areaList) {
        List<String> conflictArea = new ArrayList<>();
        if (null != vehicleInfo && null != vehicleInfo.getSiteId()) {
            if (null != orderNode && CollectionUtils.isNotEmpty(areaList)) {
                //初始化几何锁格系统
//                GeometricSys3 geometricSys3 = new GeometricSys3(vehicleInfo.getSiteId(), orderNode.getLogicId());
//
//                geometricSys3.addLockPolygon()
//
//                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
//                VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType(),vehicleInfo.getVehicleModel());
//                if (null != vehicleType && null != vehicleType.getVehicleModel()) {
//                    GeoModel geoModel = vehicleType.getVehicleModel().getGeoModel();
//                    if (null != geoModel && null != geoModel.getDimension()) {
//                        geoModel.getDimension().get
//                    }
//                }

                for (LArea lArea : areaList) {
//                    if (null != lArea.getNode()) {
//                        Polygon polygon = new Polygon(lArea.getNode());
//                    }
                    if (null != lArea && CollectionUtils.isNotEmpty(lArea.getAreaLocationIds())) {
                        if (lArea.getAreaLocationIds().contains(orderNode.getNodePosition().getLocationId())) {
                            conflictArea.add(lArea.getCode());
                        }
                    }
                }
            }
        }
        return conflictArea;
    }

    /**
     * 是否是需要继续锁下一格
     *
     * @param pathActionTask
     * @param index
     * @param lockOrderNode
     * @param vehicleInfo
     * @return
     */
    public boolean isNeedLockNext(PathActionTask pathActionTask, int index, OrderNode lockOrderNode, VehicleInfo vehicleInfo) {
        boolean needLockNext = false;
        if (null != lockOrderNode.getCellEventAction()) {
            //不可逗留点需要批量锁，确保下次可以行走到下一个普通点位（防冲突也需要批量锁，确保走到没有冲突的点位）
            if (lockOrderNode.getCellEventAction().containsKey(ActionType.NoParking.toString())) {
                needLockNext = true;
            }
        }
        if (!trafficLockPreLockService.canStopOrderNode(lockOrderNode, vehicleInfo, pathActionTask)) {
            needLockNext = true;
        }
        return needLockNext;
    }

    /**
     * 设备锁
     * @param siteId
     * @param orderNode
     * @param nextOrderNode
     * @param vehicleInfo
     * @return
     */
    public boolean canLockDeviceArea(Integer siteId,OrderNode orderNode,OrderNode nextOrderNode,VehicleInfo vehicleInfo){
        GeometricSys3 geometricSys3 = getGeometricSys(siteId,orderNode.getAreaCode());
        LockCell lockCell = geometricSys3.getVehicleBodyCell(orderNode.getVehicleUniqueId());
        if(lockCell == null){
            return true;
        }
        Box3 bodyBox = (new Box3(lockCell)).deepClone();
        Position position = new Position(orderNode.getNodePosition());
        bodyBox.getLockCell().getGeoModel().setPosition(position);
        bodyBox.getLockCell().getGeoModel().setAngle(orderNode.getAngle());
        bodyBox.getLockCell().setNodeId(orderNode.getNodeId());
        bodyBox.getLockCell().setNodeSequence(orderNode.getSequenceId());
        bodyBox.getLockCell().setVehicleUniqueId(orderNode.getVehicleUniqueId());
        bodyBox.getLockCell().setLocationId(orderNode.getNodePosition().getLocationId());
        bodyBox.getLockCell().setNavId(orderNode.getNodePosition().getNaviId());
        if (orderNode.getNodePosition().getLocationId() != null) {
            bodyBox.setLocationId(orderNode.getNodePosition().getLocationId());
        }

        bodyBox.initVertexes();

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(!org.springframework.util.CollectionUtils.isEmpty(commonSiteMemory.getDeviceSysMap())){
            boolean success = true;
            for(Map.Entry<String,Box3> entry : commonSiteMemory.getDeviceSysMap().entrySet()){
                String id = entry.getKey();
                if(id.contains(Util.createId(siteId,orderNode.getAreaCode()))){
                    Box3 box3 = entry.getValue();
                    if(box3 != null){
                        boolean flag = LockUtils.isShapeIntersect(box3,bodyBox);
                        if(flag){
                            //有碰撞说明进入设备区域了
                            flag = commonSiteMemoryService.canLockTaskDevice(box3.getVehicleUniqueId(),orderNode,nextOrderNode,vehicleInfo,commonSiteMemory);
                            if(!flag){
                                success = false;
                                break;
                            }
                        }
                    }
                }
            }
            return success;
        }
        return true;
    }

    public void releaseDeviceArea(Integer siteId,OrderNode orderNode){

    }

    /**
     * 获取点位的锁格的小车唯一ID
     *
     * @param sectionId
     * @param areaCode
     * @param locationId
     * @param vehicleUniqueId
     */
    public boolean isAvoidCellLockByOtherVehicle(Integer sectionId, String areaCode, String locationId, String vehicleUniqueId) {
        GeometricSys3 geometricSys = getGeometricSys(sectionId, areaCode);
        if (null != geometricSys) {
            String lockVehicleUniqueId = geometricSys.getvehicleUniqueIdByLocationIdId(locationId);
            if (null != lockVehicleUniqueId && !vehicleUniqueId.equals(lockVehicleUniqueId)) {
                return true;
            }
        }
        return false;
    }
}
