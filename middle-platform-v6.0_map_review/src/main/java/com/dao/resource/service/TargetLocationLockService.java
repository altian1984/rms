package com.dao.resource.service;

import com.dao.collision3.model.Box3;
import com.dao.collision3.util.LockUtils;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.task.dto.TaskFailedResourceDTO;
import com.google.gson.reflect.TypeToken;
import com.dao.common.lock.LockTargetLocationParam;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.service.FormTemplateService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.lang.reflect.Type;
import java.util.*;

@Component
@Slf4j
public class TargetLocationLockService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    /**
     * 小车强制锁中目标点
     *
     * @param targetLocationId
     * @param vehicleInfo
     */
    public void forceLockTargetCellUsingVehicle(String targetLocationId, VehicleInfo vehicleInfo) {
        //todo 直接进行锁定将导致并发问题?
        if (targetLocationId == null  || vehicleInfo == null || vehicleInfo.getAreaCode() == null || vehicleInfo.getCurrentMapId() == null) {
            return;
        }
        Integer siteId = vehicleInfo.getSiteId();
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        SysCell sysCell = layout.getSysCellMap().get(targetLocationId);
        if(sysCell == null){
            return;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        if (vehicleModel == null) {
            return;
        }
        MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel,sysCell);
        if(matrixMap == null){
            return;
        }
        Cell cell = sysCell.getCellMap().get(matrixMap.getId());
        if (cell == null) {
            return;
        }

//        LockTargetCellValue lockTargetCellValue = new LockTargetCellValue(vehicleInfo.getId(),vehicleInfo.getVehicleCode(), null, cell.getId(),cell.getLocationId(), vehicleInfo.getVehicleType(), System.currentTimeMillis());
        LockCell lockCell = getLockedCell(cell, vehicleModel, vehicleInfo, vehicleInfo.getDirection(), null);
        rmsLogService.trace(siteId, "小车[{}]强制锁目标点锁[{}],原目标点锁[{}]", vehicleInfo.getVehicleCode(), Util.GSON.toJson(lockCell), Util.GSON.toJson(commonSiteMemory.getVehicleTargetCellMap().get(cell.getLocationId())));
        commonSiteMemory.getVehicleTargetCellMap().put(cell.getLocationId(), lockCell);
        commonSiteMemory.lockAreaByVehicle(vehicleInfo);
        commonSiteMemoryService.lockDevice(vehicleInfo,lockCell,layout,commonSiteMemory);
    }

    /**
     * 用任务锁目标点
     *
     * @param cell
     * @param taskId
     */
    public void lockTargetCellUsingTask(Cell cell, String taskId, Integer targetAngle, VehicleInfo vehicleInfo) {
        if(cell == null || vehicleInfo == null){
            return;
        }
        Integer siteId = vehicleInfo.getSiteId();
        MatrixMap matrixMap = matrixMapService.getMemoryMatrixMap(vehicleInfo.getCurrentMapId());
        if(matrixMap == null){
            return;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        if (vehicleModel == null) {
            return;
        }
        LockCell lockCell = getLockedCell(cell, vehicleModel, vehicleInfo, targetAngle, taskId);
        commonSiteMemory.getTargetCellValueMap().put(cell.getLocationId(), lockCell);
        rmsLogService.trace(siteId, "任务[{}]强制锁目标点锁[{}]", taskId, Util.GSON.toJson(lockCell));
    }

    public ResultDTO<List<LockCell>> canLockTargetCellUsingTask(Cell cell, String taskId, Integer targetAngle, VehicleInfo vehicleInfo) {
        Integer siteId = vehicleInfo.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        ResultDTO<List<LockCell>> resultDTO = new ResultDTO<>();
        resultDTO.setCode("-1");
        if (cell == null) {
            rmsLogService.trace(siteId, "任务[{}]尝试锁目标点失败，当前点不存在!", taskId);
            return resultDTO;
        }
        //先看任务在看小车
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        if (vehicleModel == null) {
            rmsLogService.trace(siteId, "任务[{}]尝试锁目标点失败，小车[{}]规格不存在!", taskId, vehicleInfo.getVehicleCode());
            return resultDTO;
        }
        LockCell failedCell = canLockTarget(siteId,cell.getLocationId(),taskId,vehicleInfo.getId());
        if(failedCell != null){
            resultDTO.setData(Arrays.asList(failedCell));
            return resultDTO;
        }
        LockCell lockCell = getLockedCell(cell, vehicleModel, vehicleInfo, targetAngle, taskId);

        LockCell result = commonSiteMemory.lock(commonSiteMemory.getTargetCellValueMap(), cell.getLocationId(), lockCell);
        rmsLogService.trace(siteId, "任务[{}]尝试锁目标点锁[{}],原任务目标点锁[{}]", taskId, Util.GSON.toJson(lockCell), Util.GSON.toJson(result));
        boolean flag = result == null || taskId.equals(result.getTaskId());
        if (!flag) {
            resultDTO.setData(Arrays.asList(result));
            rmsLogService.trace(siteId, "任务[{}]尝试锁目标点[{}]失败!", taskId, cell.getLocationId());
            commonSiteMemory.getTaskFailedResourceDTO().addTaskLocation(cell.getLocationId(),result.getTaskId());
            return resultDTO;
        }
        boolean lockArea = formTemplateService.getParamValue(siteId,"All","lockTargetMethod",true);
        if(lockArea){
            Box3 box3 = new Box3(lockCell);
            box3.initVertexes();
            LockCell conflictCell = null;
            Iterator<String> lockCellIterator = commonSiteMemory.getTargetCellValueMap().keySet().iterator();
            while (lockCellIterator.hasNext()) {
                String nodeId = lockCellIterator.next();
                LockCell lock = commonSiteMemory.getTargetCellValueMap().get(nodeId);
                if (lock != null && !lock.getVehicleUniqueId().equals(lockCell.getVehicleUniqueId())) {
                    Box3 box = new Box3(lock);
                    box.initVertexes();
                    boolean intersect = LockUtils.isShapeIntersect(box3, box, 10_000);
                    if (intersect) {
                        conflictCell = box.getLockCell();
                        break;
                    }
                }
            }
            if (conflictCell != null) {
                resultDTO.setData(Arrays.asList(conflictCell));
                rmsLogService.trace(siteId, "任务[{}]尝试锁目标点[{}]失败,当前冲突锁{}!", taskId, cell.getLocationId(), Util.GSON.toJson(conflictCell));
                unlockTargetLocationLockedByTask(siteId,taskId, cell.getLocationId());
                commonSiteMemory.getTaskFailedResourceDTO().addTaskLocation(cell.getLocationId(),conflictCell.getTaskId());
                return resultDTO;
            }


            Iterator<String> vehicleCellIterator = commonSiteMemory.getVehicleTargetCellMap().keySet().iterator();
            while (vehicleCellIterator.hasNext()) {
                String nodeId = vehicleCellIterator.next();
                LockCell lock = commonSiteMemory.getVehicleTargetCellMap().get(nodeId);
                if (lock != null && !lock.getVehicleUniqueId().equals(lockCell.getVehicleUniqueId())) {
                    Box3 box = new Box3(lock);
                    box.initVertexes();
                    boolean intersect = LockUtils.isShapeIntersect(box3, box, 10_000);
                    if (intersect) {
                        conflictCell = box.getLockCell();
                        break;
                    }
                }
            }
            if (conflictCell != null) {
                resultDTO.setData(Arrays.asList(conflictCell));
                rmsLogService.trace(siteId, "任务[{}]尝试锁目标点[{}]失败,当前小车冲突锁{}!", taskId, cell.getLocationId(), Util.GSON.toJson(conflictCell));
                unlockTargetLocationLockedByTask(siteId,taskId, cell.getLocationId());
                commonSiteMemory.getTaskFailedResourceDTO().addVehicleLocation(cell.getLocationId(),conflictCell.getVehicleUniqueId());
                return resultDTO;
            }
        }else{
            LockCell vehicleCell = commonSiteMemory.getVehicleTargetCellMap().get(cell.getLocationId());
            if(vehicleCell != null && !vehicleCell.getVehicleUniqueId().equals(vehicleInfo.getId())){
                resultDTO.setData(Arrays.asList(vehicleCell));
                rmsLogService.trace(siteId, "任务[{}]尝试锁目标点[{}]失败,当前小车冲突锁{}!", taskId, cell.getLocationId(), Util.GSON.toJson(vehicleCell));
                unlockTargetLocationLockedByTask(siteId,taskId, cell.getLocationId());
                commonSiteMemory.getTaskFailedResourceDTO().addVehicleLocation(cell.getLocationId(),vehicleCell.getVehicleUniqueId());
                return resultDTO;
            }
        }

        resultDTO.setCode("0");
        return resultDTO;
    }

    /**
     * 解除当前小车所有目标点锁
     *
     * @param vehicleUniqueId
     * @return
     */
    public Boolean unlockTargetCellByVehicleUniqueId(Integer siteId, String vehicleUniqueId) {
        if (siteId == null || vehicleUniqueId == null) {
            return false;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //如果vehicle经锁格的位置 和当前位置 不一致，就要解锁vehicle
        Iterator<String> iter = commonSiteMemory.getVehicleTargetCellMap().keySet().iterator();
        while (iter.hasNext()) {
            String key = iter.next();
            LockCell lockTargetCellValue = commonSiteMemory.getVehicleTargetCellMap().get(key);
            if (lockTargetCellValue != null) {
                if (vehicleUniqueId.equals(lockTargetCellValue.getVehicleUniqueId())) {
                    rmsLogService.trace(siteId, "解除小车[{}]目标点锁[{}]", vehicleUniqueId, Util.GSON.toJson(lockTargetCellValue));
                    iter.remove();
                    commonSiteMemory.getVehicleTargetCellMap().remove(key);
                }
            }
        }
        commonSiteMemoryService.unlockDeviceByVehicle(vehicleUniqueId,commonSiteMemory);
        return true;
    }

    /**
     * 解除当前小车除自身以外的所有目标点锁
     *
     * @param vehicleInfo
     * @return
     */
    public Boolean unlockTargetCellPerVehicle(VehicleInfo vehicleInfo) {
        if (vehicleInfo == null) {
            return false;
        }
        Integer siteId = vehicleInfo.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Iterator<String> iter = commonSiteMemory.getVehicleTargetCellMap().keySet().iterator();
        while (iter.hasNext()) {
            String key = iter.next();
            LockCell lockTargetCellValue = commonSiteMemory.getVehicleTargetCellMap().get(key);
            if (lockTargetCellValue != null) {
                if (vehicleInfo.getId().equals(lockTargetCellValue.getVehicleUniqueId()) && (vehicleInfo.getCurrentLocationId() == null || !vehicleInfo.getCurrentLocationId().equals(lockTargetCellValue.getLocationId()))) {
                    rmsLogService.trace(siteId, "解除小车[{}]非自身点位[{}]目标点锁[{}]", vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentLocationId(), Util.GSON.toJson(lockTargetCellValue));
                    iter.remove();
                    commonSiteMemory.getVehicleTargetCellMap().remove(key);
                }
            }
        }
        commonSiteMemory.unlockAreaByPercentVehicle(vehicleInfo);
        commonSiteMemoryService.unlockDeviceByPercent(vehicleInfo,commonSiteMemory);
        return true;
    }

    /**
     * 解除任务指定的目标点
     *
     * @param taskId
     * @param locationId
     * @return
     */
    public void unlockTargetLocationLockedByTask(Integer siteId,String taskId, String locationId) {
        if (taskId == null || siteId == null) {
            return;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(locationId != null){
            LockCell lockTargetCellValue = commonSiteMemory.getTargetCellValueMap().get(locationId);
            if(lockTargetCellValue != null && taskId.equals(lockTargetCellValue.getTaskId())){
                rmsLogService.trace(siteId, "解除任务[{}]指定点位[{}]目标点锁[{}]", taskId, locationId, Util.GSON.toJson(lockTargetCellValue));
                commonSiteMemory.getTargetCellValueMap().remove(locationId);
            }
        }else{
            Iterator<String> iter = commonSiteMemory.getTargetCellValueMap().keySet().iterator();
            while (iter.hasNext()) {
                String key = iter.next();
                LockCell lockTargetCellValue = commonSiteMemory.getTargetCellValueMap().get(key);
                if (lockTargetCellValue != null) {
                    if (taskId.equals(lockTargetCellValue.getTaskId())) {
                        rmsLogService.trace(siteId, "解除任务[{}]目标点锁[{}]", taskId, Util.GSON.toJson(lockTargetCellValue));
                        iter.remove();
                        commonSiteMemory.getTargetCellValueMap().remove(key);
                    }
                }
            }
        }
    }

    /**
     * 查询目标点锁
     *
     * @param locationId
     * @return
     */
    public LockCell getTargetCellValue(Integer siteId,String locationId) {
        if (siteId == null || locationId == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return commonSiteMemory.getTargetCellValueMap().get(locationId);
    }

    /**
     * 查询目标点锁
     *
     * @param locationId
     * @return
     */
    public LockCell getVehicleCellValue(Integer siteId,String locationId) {
        if (locationId == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return commonSiteMemory.getVehicleTargetCellMap().get(locationId);
    }

    /**
     * 获取所有被小车锁定的目标点，指定的小车除外，任务锁定的也除外
     *
     * @param vehicleInfo
     * @return
     */
    public List<String> getTargetCellLockByVehicleExceptTheVehicle(Integer siteId, VehicleInfo vehicleInfo) {
        if(siteId == null){
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Collection<LockCell> temporaryLockTargetCellValues = commonSiteMemory.getVehicleTargetCellMap().values();
        if (CollectionUtils.isEmpty(temporaryLockTargetCellValues)) {
            return null;
        }

        List<String> cells = new ArrayList<>();
        for (LockCell temporaryLockTargetCellValue : temporaryLockTargetCellValues) {
            if (StringUtils.isEmpty(temporaryLockTargetCellValue.getVehicleUniqueId()) || (vehicleInfo != null && temporaryLockTargetCellValue.getVehicleUniqueId().equals(vehicleInfo.getId()))) {
                //不是小车锁的，或者是指定小车锁的，都排除
                continue;
            }
            cells.add(temporaryLockTargetCellValue.getLocationId());
        }
        return cells;

    }

    public LockCell getLockedCell(Cell cell, VehicleModel vehicleModel, VehicleInfo vehicleInfo, Integer targetAngle, String taskId) {
        Position position = new Position();
        position.setX(cell.getX());
        position.setY(cell.getY());
        Dimension vehicleDimension = vehicleModel.getGeoModel().getDimension();
        Dimension dimension = null;
        if (targetAngle == null) {
            targetAngle = vehicleInfo.getDirection();
            dimension = new Dimension();
            if (vehicleDimension.getFront() > vehicleDimension.getRear()) {
                dimension.setFront(vehicleDimension.getFront());
                dimension.setRear(vehicleDimension.getFront());
            } else {
                dimension.setFront(vehicleDimension.getRear());
                dimension.setRear(vehicleDimension.getRear());
            }
            if (vehicleDimension.getRight() > vehicleDimension.getLeft()) {
                dimension.setRight(vehicleDimension.getRight());
                dimension.setLeft(vehicleDimension.getRight());
            } else {
                dimension.setRight(vehicleDimension.getLeft());
                dimension.setLeft(vehicleDimension.getLeft());
            }
        } else {
            dimension = vehicleDimension;
        }
        LockCell lockCell = new LockCell(dimension, position, targetAngle);
        lockCell.setVehicleUniqueId(vehicleInfo.getId());
        lockCell.setBoxType(BoxType.Rectangle);
        lockCell.setNodeId(cell.getNaviId());
        lockCell.setLocationId(cell.getLocationId());
        lockCell.setNavId(cell.getNaviId());
        lockCell.setLockLevel(LockLevel.BODY);
        lockCell.setTaskId(taskId);
        lockCell.setUpdateTs(System.currentTimeMillis());
        return lockCell;
    }

    public LockTargetLocationParam taskTryLockLocation(LockTargetLocationParam lockTargetLocationParam) {
        if (lockTargetLocationParam.getLocationId() == null || lockTargetLocationParam.getTargetAngle() == null || lockTargetLocationParam.getTaskId() == null || lockTargetLocationParam.getVehicle() == null) {
            lockTargetLocationParam.setLockFlag(false);
        } else {
            VehicleInfo vehicleInfo = lockTargetLocationParam.getVehicle();
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(lockTargetLocationParam.getVehicle().getSiteId());
            SysCell sysCell = layout.getSysCellMap().get(lockTargetLocationParam.getLocationId());
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
            if (sysCell == null || sysCell.getCellMap() == null) {
                lockTargetLocationParam.setLockFlag(false);
            } else {
                Map<String,Cell> cellMap = sysCell.getCellMap();
                Iterator<String> cellIter = cellMap.keySet().iterator();
                Cell cell = null;
                if(vehicleModel != null && !CollectionUtils.isEmpty(vehicleModel.getSupportMapIds())){
                    while (cellIter.hasNext()){
                        String mapId = cellIter.next();
                        if(vehicleModel.getSupportMapIds().contains(mapId)){
                            cell = cellMap.get(mapId);
                            break;
                        }
                    }
                }
                ResultDTO<List<LockCell>> resultDTO = canLockTargetCellUsingTask(cell, lockTargetLocationParam.getTaskId(), lockTargetLocationParam.getTargetAngle(), vehicleInfo);
                lockTargetLocationParam.setLockFlag("0".equals(resultDTO.getCode()));
            }
        }
        return lockTargetLocationParam;
    }

    public LockTargetLocationParam taskTryLockTargetLocation(Object json) {
        LockTargetLocationParam lockTargetLocationParam = Util.GSON.fromJson(Util.GSON.toJson(json), LockTargetLocationParam.class);
        return taskTryLockLocation(lockTargetLocationParam);
    }

    public List<LockTargetLocationParam> taskTryLockTargetLocations(Object json) {
        Type type = new TypeToken<List<LockTargetLocationParam>>() {
        }.getType();
        List<LockTargetLocationParam> lockTargetLocationParams = Util.GSON.fromJson(Util.GSON.toJson(json), type);
        if (!CollectionUtils.isEmpty(lockTargetLocationParams)) {
            for (LockTargetLocationParam lockTargetLocationParam : lockTargetLocationParams) {
                taskTryLockLocation(lockTargetLocationParam);
            }
        }
        return lockTargetLocationParams;
    }

    private LockCell canLockTarget(Integer siteId,String locationId,String taskId,String vehicleId){
        boolean checkFailedResource = formTemplateService.getParamValue(siteId,"All","checkFailedResource",true);
        if(checkFailedResource){
            LockCell lockCell = null;
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            TaskFailedResourceDTO taskFailedResourceDTO = commonSiteMemory.getTaskFailedResourceDTO();
            String failedTaskId = taskFailedResourceDTO.getTaskLocations().get(locationId);
            if(failedTaskId != null && !failedTaskId.equals(taskId)){
                lockCell = new LockCell();
                lockCell.setLocationId(locationId);
                lockCell.setTaskId(failedTaskId);
                rmsLogService.trace(siteId,"任务[{}]无法使用目标点[{}]，目标点已被任务[{}]占用!",taskId,locationId,failedTaskId);
                return lockCell;
            }
            String failedVehicleId = taskFailedResourceDTO.getVehicleLocations().get(locationId);
            if(failedVehicleId != null && !failedVehicleId.equals(vehicleId)){
                lockCell = new LockCell();
                lockCell.setLocationId(locationId);
                lockCell.setVehicleUniqueId(failedVehicleId);
                rmsLogService.trace(siteId,"任务[{}]无法使用目标点[{}]，目标点已被小车[{}]占用!",taskId,locationId,failedVehicleId);
                return lockCell;
            }
        }
        return null;
    }
}
