package com.dao.resource.service;

import com.dao.collision3.storage.StorageContainerSys;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.entity.load.LoadSpecification;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.task.dto.TaskFailedResourceDTO;
import com.google.gson.reflect.TypeToken;
import com.dao.common.lock.LockStorageParam;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.lock.LoadGeoModel;
import com.dao.entity.lock.LockRes;
import com.dao.entity.lock.StorageContainer;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.MapConstant;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.service.FormTemplateService;
import com.dao.util.LoadGeoModelUtil;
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
public class StorageLockService {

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

    /**
     * 载具锁储位锁
     * @param storageId
     * @param locationCell
     * @param load
     * @param storageType
     */
    public void lockStorageForLoad(String storageId, SysCell locationCell, Load load, String storageType) {
        if (storageId == null || locationCell == null || load == null) {
            return;
        }
        Integer siteId = load.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
        if(loadSpecification == null){
            return;
        }

        Integer width = null;
        Integer depth = null;
        Integer height = null;
        Storage storage = commonSiteMemory.getStorageById(storageId);
        String storageCode = null;
        if (!storageType.equals(ParamType.GROUND.toString()) && storage == null) {
            return;
        }
        if(storage != null){
            storageCode = storage.getCode();
        }else if(storageType.equals(ParamType.GROUND.toString())){
            storageCode = locationCell.getLocationId();
        }

        if(storageCode == null){
            return;
        }
        Integer angle = null;
        if (ParamType.GROUND.toString().equals(storageType)) {
            if (storage != null) {
                angle = storage.getStorageAngle();
            }
            if (angle == null) {
                Map<String,Cell> cellMap = locationCell.getCellMap();
                if(!CollectionUtils.isEmpty(cellMap)){
                    Iterator<String> cellIter = cellMap.keySet().iterator();
                    while (cellIter.hasNext()){
                        String mapId = cellIter.next();
                        Cell cell = cellMap.get(mapId);
                        if (cell.getAdditional() != null && cell.getAdditional().get(MapConstant.synall_loadAngle) != null) {
                            angle = Double.valueOf(String.valueOf(cell.getAdditional().get(MapConstant.synall_loadAngle))).intValue();
                            break;
                        }
                    }
                }
                if(angle == null){
                    angle = load.getAngle();
                }
            }
        } else {
            //数学坐标系
            angle = 90;
        }
        if (angle == null) {
            rmsLogService.debug(siteId, "载具[{}]锁储位锁[{}]失败！当前载具无角度!", load.getId(), storageId);
            return;
        }
        LockStoreCellValue lockStoreCellValue = new LockStoreCellValue(locationCell.getLocationId(),locationCell.getAreaCode(),storageType,storageCode,load.getLoadCode(),angle,null,load.getType(),System.currentTimeMillis());
        commonSiteMemory.getLoadStorageLockMap().put(storageId,lockStoreCellValue);
        Boolean lockStorageArea = null;
        try {
            lockStorageArea = formTemplateService.getParamValue(siteId,"All","lockStorageMethod",true);
        } catch (Exception e) {
            //rmsLogService.error(siteId,"");
        }
        if (lockStorageArea == null){
            lockStorageArea = true;
        }
        if(lockStorageArea){
            if (null != storage && null != storage.getModel()) {
                width = storage.getModel().getX();
                depth = storage.getModel().getY();
                height = storage.getModel().getZ();
            } else {
                width = 0;
                depth = 0;
                height = 0;
            }
            StorageContainerSys containerSys = new StorageContainerSys();
            StorageContainerSys old = commonSiteMemory.getStorageContainerSys().putIfAbsent(locationCell.getAreaCode(), containerSys);
            if (old != null) {
                containerSys = old;
            }
            String containerId = null;
            if (ParamType.GROUND.toString().equals(storageType)) {
                containerSys.setNeedCheckOutOfBound(false);
                containerId = Util.createId(siteId, ParamType.GROUND.toString());
            } else {
                containerSys.setNeedCheckOutOfBound(false);
                containerId = storageId;
            }
            containerSys.initContainer(containerId, width, depth, height);
            int x = 0;
            int y = 0;
            int z = 0;
            if (ParamType.GROUND.toString().equals(storageType)) {
                x = locationCell.getX();
                y = locationCell.getY();
                z = loadSpecification.getHeight() / 2;
            } else {
                y = depth / 2;
                x = width / 2;
                z = height / 2;
            }
            LoadGeoModel loadGeoModel = LoadGeoModelUtil.convertLoadToGeoModel(siteId,containerId,locationCell.getLocationId(), null, load.getLoadCode(), loadSpecification, x, y, z, angle);
            containerSys.forceAddLoad(containerId, loadGeoModel);
        }
    }

    public LockRes canLockStorageForTask(Integer siteId,String storageId, SysCell locationCell, String taskId, String loadCode, LoadSpecification loadSpecification, Integer loadAngle){
        LockRes lockRes = new LockRes();
        lockRes.setCode(-1);
        if (storageId == null || locationCell == null || loadSpecification == null || taskId == null) {
            return lockRes;
        }
        if(!canLockStorage(siteId,storageId,taskId,Util.createId(siteId,loadSpecification.getLoadTypeCode(),loadCode))){
            return lockRes;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Storage storage = commonSiteMemory.getStorageById(storageId);
        String storageType = null;
        if(storage == null){
            if(storageId.contains(ParamType.GROUND.toString())){
                storageType = ParamType.GROUND.toString();
            }
        }else{
            storageType = storage.getStorageType();
        }
        if(storageType == null){
            return lockRes;
        }
        Integer width = null;
        Integer depth = null;
        Integer height = null;
        String storageCode = null;
        if (!storageType.equals(ParamType.GROUND.toString()) && storage == null) {
            lockRes.setMsg("储位["+storageId+"]不存在");
            return lockRes;
        }
        if(storage != null){
            storageCode = storage.getCode();
        }else if(storageType.equals(ParamType.GROUND.toString())){
            storageCode = locationCell.getLocationId();
        }

        if(storageCode == null){
            lockRes.setMsg("储位["+storageId+"]code不存在");
            return lockRes;
        }
        Integer angle = null;
        if (ParamType.GROUND.toString().equals(storageType)) {
            if (storage != null) {
                angle = storage.getStorageAngle();
            }
            if (angle == null) {
                Map<String,Cell> cellMap = locationCell.getCellMap();
                if(!CollectionUtils.isEmpty(cellMap)){
                    Iterator<String> cellIter = cellMap.keySet().iterator();
                    while (cellIter.hasNext()){
                        String mapId = cellIter.next();
                        Cell cell = cellMap.get(mapId);
                        if (cell.getAdditional() != null && cell.getAdditional().get(MapConstant.synall_loadAngle) != null) {
                            angle = Integer.parseInt(String.valueOf(cell.getAdditional().get(MapConstant.synall_loadAngle)));
                            break;
                        }
                    }
                }
                if(angle == null){
                    angle = loadAngle;
                }
            }
        } else {
            angle = 90;
        }
        if (angle == null) {
            lockRes.setMsg("载具["+loadCode+"]锁储位锁["+storageId+"]失败！当前载具无角度");
            return lockRes;
        }
        LockStoreCellValue lockStoreCellValue = new LockStoreCellValue(locationCell.getLocationId(),locationCell.getAreaCode(),storageType,storageCode,loadCode,angle,taskId,loadSpecification.getLoadTypeCode(),System.currentTimeMillis());
        LockStoreCellValue result = commonSiteMemory.lock(commonSiteMemory.getTaskStorageLockMap(),storageId,lockStoreCellValue);
        rmsLogService.trace(siteId, "任务[{}]尝试锁储位锁[{}],原任务储位锁[{}]", taskId, Util.GSON.toJson(lockStoreCellValue), Util.GSON.toJson(result));
        boolean flag = result == null || taskId.equals(result.getTaskId());
        if (!flag) {
            rmsLogService.trace(siteId, "任务[{}]尝试锁储位锁[{}]失败!", taskId, storageId);
            lockRes.setMsg("任务["+taskId+"]尝试锁储位锁["+storageId+"]失败!已有目标点储位锁["+Util.GSON.toJson(result)+"]");
            return lockRes;
        }else{
            if(!taskId.equals(loadCode) && result != null &&  taskId.equals(result.getLoadCode())){
                commonSiteMemory.getTaskStorageLockMap().put(storageId,lockStoreCellValue);
            }
        }
        LockStoreCellValue loadStorageLock = commonSiteMemory.getLoadStorageLockMap().get(storageId);
        if(loadStorageLock != null && (!loadCode.equals(loadStorageLock.getLoadCode()) || !loadSpecification.getLoadTypeCode().equals(loadStorageLock.getLoadType()))){
            rmsLogService.trace(siteId, "任务[{}]尝试锁储位锁[{}]失败!载具冲突锁[{}]", taskId, storageId, Util.GSON.toJson(loadStorageLock));
            removeTaskIdFromStorageLock(siteId,storageId,taskId);
            lockRes.setMsg("任务["+taskId+"]尝试锁储位锁["+storageId+"]失败!载具冲突锁["+Util.GSON.toJson(loadStorageLock)+"]");
            return lockRes;
        }
        lockRes.setCode(0);
        Boolean storageOutOfBound = null;
        Boolean lockStorageArea = null;
        try {
            storageOutOfBound = formTemplateService.getParamValue(siteId,"All","storageOutOfBound",false);
            lockStorageArea = formTemplateService.getParamValue(siteId,"All","lockStorageMethod",true);
        } catch (Exception e) {
            //rmsLogService.error(siteId,"");
        }
        if (storageOutOfBound == null) {
            storageOutOfBound = false;
        }
        if (lockStorageArea == null){
            lockStorageArea = true;
        }
        if(lockStorageArea){
            if (null != storage && null != storage.getModel()) {
                width = storage.getModel().getX();
                depth = storage.getModel().getY();
                height = storage.getModel().getZ();
            } else {
                width = 0;
                depth = 0;
                height = 0;
            }
            String containerId = null;
            StorageContainerSys containerSys = new StorageContainerSys();
            StorageContainerSys old = commonSiteMemory.getStorageContainerSys().putIfAbsent(locationCell.getAreaCode(), containerSys);
            if (old != null) {
                containerSys = old;
            }
            containerSys.setNeedCheckOutOfBound(storageOutOfBound);

            int x = 0;
            int y = 0;
            int z = 0;
            if (storageType.equals(ParamType.GROUND.toString())) {
                x = locationCell.getX();
                y = locationCell.getY();
                z = loadSpecification.getHeight() / 2;
                containerId = Util.createId(siteId,ParamType.GROUND.toString());
            } else {
                y = depth / 2;
                x = width / 2;
                z = height / 2;
                containerId = storageId;
            }
            containerSys.initContainer(containerId, width, depth, height);

            LoadGeoModel loadGeoModel = LoadGeoModelUtil.convertLoadToGeoModel(siteId,storageId,locationCell.getLocationId(), taskId, loadCode, loadSpecification, x, y, z, angle);
            lockRes = containerSys.checkAndAddLoad(containerId, loadGeoModel);
            rmsLogService.trace(siteId, "任务[{}]锁载具[{}]储位[{}][{}]锁result[{}]", taskId,loadCode, containerId, Util.GSON.toJson(loadGeoModel), Util.GSON.toJson(lockRes));
            if(0 != lockRes.getCode() && !CollectionUtils.isEmpty(lockRes.getConflictLoads())){
                LoadGeoModel conflict = lockRes.getConflictLoads().get(0);
                if(conflict.getTaskId() != null){
                    commonSiteMemory.getTaskFailedResourceDTO().addTaskStorage(storageId,conflict.getTaskId());
                }else{
                    commonSiteMemory.getTaskFailedResourceDTO().addTaskStorage(storageId,conflict.getLoadUniqueID());
                }
                removeTaskIdFromStorageLock(siteId,storageId,taskId);
            }
        }
        return lockRes;
    }

    /**
     * 解除载具绑定的储位锁
     *
     * @param
     * @return
     */
    public void unlockStoreCellsByLoadInVehicle(Integer siteId,String areaCode, String loadUniqueId) {
        if (loadUniqueId == null) {
            return;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Iterator<String> storageIter = commonSiteMemory.getLoadStorageLockMap().keySet().iterator();
        while (storageIter.hasNext()){
            String storageId = storageIter.next();
            if(storageId != null){
                LockStoreCellValue lockStoreCellValue = commonSiteMemory.getLoadStorageLockMap().get(storageId);
                if(lockStoreCellValue != null && loadUniqueId.equals(Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode()))){
                    storageIter.remove();
                    commonSiteMemory.getLoadStorageLockMap().remove(storageId);
                }
            }
        }
        if(!CollectionUtils.isEmpty(commonSiteMemory.getStorageContainerSys())){
            if(areaCode != null){
                StorageContainerSys containerSys = commonSiteMemory.getStorageContainerSys().get(areaCode);
                unlockLoadStorageContainer(siteId,containerSys,loadUniqueId);
            }else{
                Iterator<String> areaCodes = commonSiteMemory.getStorageContainerSys().keySet().iterator();
                while (areaCodes.hasNext()){
                    String key = areaCodes.next();
                    StorageContainerSys containerSys = commonSiteMemory.getStorageContainerSys().get(key);
                    unlockLoadStorageContainer(siteId,containerSys,loadUniqueId);
                }
            }
        }
    }

    public void unlockLoadStorageContainer(Integer siteId,StorageContainerSys containerSys,String loadUniqueId){
        if (containerSys != null) {
            Map<String, StorageContainer> storageContainerMap = containerSys.getStorageMap();
            Iterator<String> storageIds = storageContainerMap.keySet().iterator();
            while (storageIds.hasNext()) {
                String storageId = storageIds.next();
                StorageContainer storageContainer = storageContainerMap.get(storageId);
                storageContainer.getLoadList().removeIf(loadGeoModel -> {
                    if (loadGeoModel != null && loadUniqueId.equals(loadGeoModel.getLoadUniqueID()) && loadGeoModel.getTaskId() == null) {
                        rmsLogService.trace(siteId, "删除载具[{}]储位锁[{}],当前载具在车身上", loadUniqueId, Util.GSON.toJson(loadGeoModel));
                        return true;
                    } else {
                        return false;
                    }
                });
            }
        }
    }

    /**
     * 移除储位锁中的任务ID属性
     *
     * @param storageId
     * @param taskId
     * @return
     */
    public boolean removeTaskIdFromStorageLock(Integer siteId,String storageId, String taskId) {
        if (taskId == null) {
            return false;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(storageId != null){
            LockStoreCellValue lockStoreCellValue = commonSiteMemory.getTaskStorageLockMap().get(storageId);
            if(lockStoreCellValue != null && taskId.equals(lockStoreCellValue.getTaskId())){
                rmsLogService.trace(siteId, "任务[{}]删除载具[{}]储位锁[{}]", taskId, lockStoreCellValue.getLoadCode(), storageId);
                commonSiteMemory.getTaskStorageLockMap().remove(storageId);
            }
        }else{
            Iterator<String> storageIter = commonSiteMemory.getTaskStorageLockMap().keySet().iterator();
            while (storageIter.hasNext()){
                String key = storageIter.next();
                if(key != null){
                    LockStoreCellValue lockStoreCellValue = commonSiteMemory.getTaskStorageLockMap().get(key);
                    if(lockStoreCellValue != null && taskId.equals(lockStoreCellValue.getTaskId())){
                        rmsLogService.trace(siteId, "任务[{}]删除载具[{}]储位锁[{}]", taskId, lockStoreCellValue.getLoadCode(), key);
                        storageIter.remove();
                        commonSiteMemory.getTaskStorageLockMap().remove(key);
                    }
                }
            }
        }
        if(!CollectionUtils.isEmpty(commonSiteMemory.getStorageContainerSys())){
            Iterator<String> areaCodes = commonSiteMemory.getStorageContainerSys().keySet().iterator();
            while (areaCodes.hasNext()) {
                String areaCode = areaCodes.next();
                StorageContainerSys containerSys = commonSiteMemory.getStorageContainerSys().get(areaCode);
                Map<String, StorageContainer> storageContainerMap = containerSys.getStorageMap();
                Iterator<String> storageIds = storageContainerMap.keySet().iterator();
                while (storageIds.hasNext()) {
                    String lockStorageId = storageIds.next();
                    if (storageId == null || lockStorageId.equals(storageId) || (storageId.contains(ParamType.GROUND.toString()) && storageId.contains(lockStorageId))) {
                        StorageContainer storageContainer = storageContainerMap.get(lockStorageId);
                        storageContainer.clearTaskId();
                        if (storageContainer != null) {
                            storageContainer.getLoadList().removeIf(loadGeoModel -> {
                                if (taskId.equals(loadGeoModel.getTaskId())) {
                                    if (storageId != null && storageId.contains(ParamType.GROUND.toString())) {
                                        String locationId = storageId.substring(storageId.lastIndexOf(ParamType.GROUND.toString()) + ParamType.GROUND.toString().length() + 1);
                                        if (StringUtils.isEmpty(locationId) || !locationId.equals(loadGeoModel.getLocationId())) {
                                            return false;
                                        }
                                    }
                                    //查看load是否在当前点上，并且不在车身上
                                    Load load = commonSiteMemory.getLoadById(loadGeoModel.getLoadUniqueID());
                                    if (load != null) {
                                        //载具是否在当前点
                                        if (loadGeoModel.getLocationId().equals(load.getLocationId())) {
                                            //载具是否在车上
                                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleByLoadUniqueId(load.getId());
                                            if (vehicleInfo == null) {
                                                loadGeoModel.setTaskId(null);
                                            } else {
                                                rmsLogService.trace(siteId, "任务[{}]删除载具[{}]储位锁[{}]", taskId, load.getId(), Util.GSON.toJson(loadGeoModel));
                                                return true;
                                            }
                                        } else {
                                            rmsLogService.trace(siteId, "任务[{}]删除载具[{}]储位锁[{}]", taskId, load.getId(), Util.GSON.toJson(loadGeoModel));
                                            return true;
                                        }
                                    } else {
                                        rmsLogService.trace(siteId, "任务[{}]删除储位锁[{}]", taskId, Util.GSON.toJson(loadGeoModel));
                                        return true;
                                    }
                                }
                                return false;
                            });
                        }
                    }
                }
            }
        }
        return true;
    }

    /**
     * 查询储位里的载具信息
     *
     * @param storageId
     * @return
     */
    public LockStoreCellValue getLoadsInStorage(Integer siteId,String storageId, String locationId, String areaCode) {
        if (storageId == null || siteId == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return commonSiteMemory.getLoadStorageLockMap().get(storageId);
    }

    public String getLoadIdsInStorage(Integer siteId,String storageType, String storageCode) {
        if (storageType == null || storageCode == null) {
            return null;
        }
        String storageId = Util.createId(siteId, storageType,storageCode);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LockStoreCellValue lockStoreCellValue = commonSiteMemory.getLoadStorageLockMap().get(storageId);
        if(lockStoreCellValue != null){
            return Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
        }
        return null;
    }

    /**
     * 查询储位里的载具信息
     *
     * @param storageId
     * @return
     */
    public String getLoadIdsInStorage(Integer siteId,String storageId, String locationId,String areaCode) {
        if (storageId == null || locationId == null || areaCode == null || siteId == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LockStoreCellValue lockStoreCellValue = commonSiteMemory.getLoadStorageLockMap().get(storageId);
        if(lockStoreCellValue != null){
            return Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
        }
        return null;
    }

    public List<LockStoreCellValue> getLoadIdsInLocation(Integer siteId,String locationId,String areaCode) {
        if (locationId == null || areaCode == null || siteId == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<LockStoreCellValue> lockStoreCellValues = new ArrayList<>();
        Iterator<String> storageIter = commonSiteMemory.getLoadStorageLockMap().keySet().iterator();
        while (storageIter.hasNext()){
            String storageId = storageIter.next();
            if(storageId != null){
                LockStoreCellValue lockStoreCellValue = commonSiteMemory.getLoadStorageLockMap().get(storageId);
                if(lockStoreCellValue != null && locationId.equals(lockStoreCellValue.getLocationId()) && areaCode.equals(lockStoreCellValue.getAreaCode())){
                    lockStoreCellValues.add(lockStoreCellValue);
                }
            }
        }
        return lockStoreCellValues;
    }

    /**
     * 查询储位里的载具信息
     *
     * @param storageId
     * @return
     */
    public String getTaskByStorage(Integer siteId, String storageId, String locationId, String areaCode) {
        if (storageId == null || locationId == null || areaCode == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LockStoreCellValue lockStoreCellValue = commonSiteMemory.getTaskStorageLockMap().get(storageId);
        if(lockStoreCellValue != null && areaCode.equals(lockStoreCellValue.getAreaCode())){
            return lockStoreCellValue.getTaskId();
        }
        return null;
    }

    /**
     * 获取载具存储点锁
     */
    public Map<String, LockStoreCellValue> getLoadStoreCellLocks(Integer siteId) {
        Map<String, LockStoreCellValue> lockStoreCellValues = new HashMap<>();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Iterator<String> iterator = commonSiteMemory.getLoadStorageLockMap().keySet().iterator();
        while (iterator.hasNext()){
            String storageId = iterator.next();
            if(storageId != null){
                LockStoreCellValue lockStoreCellValue = commonSiteMemory.getLoadStorageLockMap().get(storageId);
                if(lockStoreCellValue != null && lockStoreCellValue.getLocationId() != null && ParamType.GROUND.toString().equals(lockStoreCellValue.getStorageType())){
                    lockStoreCellValues.put(lockStoreCellValue.getLocationId(),lockStoreCellValue);
                }
            }
        }

        return lockStoreCellValues;
    }

    /**
     * 存储点锁解绑
     *
     * @param taskId
     * @return
     */
    public Boolean unlockStoreCellsByTaskId(Integer siteId,String taskId) {
        return unlockStoreCellsByTaskId(siteId,taskId, null);
    }

    /**
     * 储位锁解绑
     *
     * @param taskId
     * @return
     */
    public Boolean unlockStoreCellsByTaskId(Integer siteId,String taskId, String storageCode) {
        return removeTaskIdFromStorageLock(siteId,storageCode, taskId);
    }

    /**
     * 储位锁解绑
     *
     * @param
     * @return
     */
    public Boolean unlockTaskStorage(Integer siteId,String storageCode, String storageType, String taskId) {
        if (taskId == null) {
            return false;
        }
        String storageId = null;
        if (storageType != null && storageCode != null) {
            storageId = Util.createId(siteId, storageType, storageCode);
        }
        return removeTaskIdFromStorageLock(siteId,storageId, taskId);
    }

    /**
     * 解除载具绑定的储位锁
     *
     * @param loadUniqueId
     * @return
     */
    public Boolean unlockStoreCellsByLoad(Integer siteId,String loadUniqueId) {
        if (loadUniqueId == null) {
            return false;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Iterator<String> storageIter = commonSiteMemory.getLoadStorageLockMap().keySet().iterator();
        while (storageIter.hasNext()){
            String storageId = storageIter.next();
            if(storageId != null){
                LockStoreCellValue lockStoreCellValue = commonSiteMemory.getLoadStorageLockMap().get(storageId);
                if(lockStoreCellValue != null && loadUniqueId.equals(Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode()))){
                    storageIter.remove();
                    commonSiteMemory.getLoadStorageLockMap().remove(storageId);
                }
            }
        }
        if(!CollectionUtils.isEmpty(commonSiteMemory.getStorageContainerSys())){
            Iterator<String> logicIdIterator = commonSiteMemory.getStorageContainerSys().keySet().iterator();
            while (logicIdIterator.hasNext()) {
                String areaCode = logicIdIterator.next();
                StorageContainerSys containerSys = commonSiteMemory.getStorageContainerSys().get(areaCode);
                Map<String, StorageContainer> storageContainerMap = containerSys.getStorageMap();
                if (!CollectionUtils.isEmpty(storageContainerMap)) {
                    Iterator<String> storageIds = storageContainerMap.keySet().iterator();
                    while (storageIds.hasNext()) {
                        String storageId = storageIds.next();
                        containerSys.deleteLoad(storageId, loadUniqueId);
                    }
                }
            }
        }

        return true;
    }

    /**
     * 解除载具绑定的储位锁
     *
     * @param loadUniqueId
     * @return
     */
    public Boolean unlockStoreCellsByLoadNotCurrentLocationId(Integer siteId,String loadUniqueId, String locationId, String storageUniqueId) {
        if (loadUniqueId == null) {
            return false;
        }

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        Iterator<String> storageIter = commonSiteMemory.getLoadStorageLockMap().keySet().iterator();
        while (storageIter.hasNext()){
            String storageId = storageIter.next();
            if(storageId != null){
                LockStoreCellValue lockStoreCellValue = commonSiteMemory.getLoadStorageLockMap().get(storageId);
                if(lockStoreCellValue != null
                        && loadUniqueId.equals(Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode()))
                        && (locationId == null || !locationId.equals(lockStoreCellValue.getLocationId()))
                        && (storageUniqueId == null || (!storageUniqueId.equals(Util.createId(siteId,lockStoreCellValue.getStorageType(),lockStoreCellValue.getStorageCode()))))){
                    rmsLogService.trace(siteId,"解除载具[{}]储位锁[{}][{}]",loadUniqueId,lockStoreCellValue.getStorageType(),lockStoreCellValue.getStorageCode());
                    storageIter.remove();
                }
            }
        }

        if(!CollectionUtils.isEmpty(commonSiteMemory.getStorageContainerSys())){
            Iterator<String> areaCodes = commonSiteMemory.getStorageContainerSys().keySet().iterator();
            while (areaCodes.hasNext()) {
                String areaCode = areaCodes.next();
                StorageContainerSys containerSys = commonSiteMemory.getStorageContainerSys().get(areaCode);
                if (containerSys != null) {
                    Map<String, StorageContainer> storageContainerMap = containerSys.getStorageMap();
                    Iterator<String> storageIds = storageContainerMap.keySet().iterator();
                    while (storageIds.hasNext()) {
                        String storageId = storageIds.next();
                        StorageContainer storageContainer = storageContainerMap.get(storageId);
                        List<LoadGeoModel> loadGeoModels = storageContainer.getLoadList();
                        for (LoadGeoModel loadGeoModel : loadGeoModels) {
                            if (loadGeoModel != null && loadUniqueId.equals(loadGeoModel.getLoadUniqueID())) {
                                if ((locationId == null || !locationId.equals(loadGeoModel.getLocationId())) && loadGeoModel.getTaskId() == null) {
                                    loadGeoModels.remove(loadGeoModel);
                                    rmsLogService.trace(siteId, "载具[{}]删除储位锁[{}]", loadUniqueId, Util.GSON.toJson(loadGeoModel));
                                }
                                if (storageUniqueId != null && !storageUniqueId.contains(ParamType.GROUND.toString().toString()) && !storageId.equals(storageUniqueId)) {
                                    loadGeoModels.remove(loadGeoModel);
                                    rmsLogService.trace(siteId, "载具[{}]删除储位锁[{}]", loadUniqueId, Util.GSON.toJson(loadGeoModel));
                                }
                            }
                        }
                    }
                }
            }
        }
        return true;
    }


    /**
     * 解除载具绑定的储位锁
     *
     * @param loadUniqueId
     * @return
     */
    public Boolean unlockStoreCellsByLoad(Integer siteId, String loadUniqueId, String storageUniqueId) {
        if (siteId == null || loadUniqueId == null) {
            return false;
        }
        if (storageUniqueId == null) {
            unlockStoreCellsByLoad(siteId,loadUniqueId);
        } else {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            LockStoreCellValue lockStoreCellValue = commonSiteMemory.getLoadStorageLockMap().get(storageUniqueId);
            if(lockStoreCellValue != null && loadUniqueId.equals(Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode()))){
                commonSiteMemory.getLoadStorageLockMap().remove(storageUniqueId);
            }
            if(!CollectionUtils.isEmpty(commonSiteMemory.getStorageContainerSys())){
                Iterator<String> areaCodes = commonSiteMemory.getStorageContainerSys().keySet().iterator();
                while (areaCodes.hasNext()) {
                    String areaCode = areaCodes.next();
                    StorageContainerSys containerSys = commonSiteMemory.getStorageContainerSys().get(areaCode);
                    Map<String, StorageContainer> storageContainerMap = containerSys.getStorageMap();
                    if (!CollectionUtils.isEmpty(storageContainerMap)) {
                        Iterator<String> storageIds = storageContainerMap.keySet().iterator();
                        while (storageIds.hasNext()) {
                            String storageId = storageIds.next();
                            StorageContainer storageContainer = storageContainerMap.get(storageId);
                            if ((storageUniqueId.contains(ParamType.GROUND.toString().toString()) && storageUniqueId.contains(storageId))) {
                                String locationId = storageUniqueId.substring(storageUniqueId.lastIndexOf(ParamType.GROUND.toString().toString()) + ParamType.GROUND.toString().toString().length() + 1);
                                storageContainer.getLoadList().removeIf(loadGeoModel -> loadGeoModel != null &&
                                        org.apache.commons.lang3.StringUtils.equals(loadGeoModel.getLoadUniqueID(), loadUniqueId) && locationId.equals(loadGeoModel.getLocationId()));
                            }
                            if (storageUniqueId.equals(storageId)) {
                                storageContainer.getLoadList().removeIf(loadGeoModel -> loadGeoModel != null &&
                                        org.apache.commons.lang3.StringUtils.equals(loadGeoModel.getLoadUniqueID(), loadUniqueId));
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    public LockStorageParam taskTryLockStore(LockStorageParam lockStorageParam) {
        if (lockStorageParam.getLocationId() == null
                || lockStorageParam.getStorageCode() == null
                || lockStorageParam.getStorageType() == null
                || lockStorageParam.getTaskId() == null
                || lockStorageParam.getLoad() == null) {
            lockStorageParam.setLockFlag(new LockRes(-1,"缺失必填字段"));
        } else {
            String storageId = Util.createId(lockStorageParam.getSiteId(), lockStorageParam.getStorageType(), lockStorageParam.getStorageCode());
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(lockStorageParam.getSiteId());
            SysCell sysCell = layout.getSysCellMap().get(lockStorageParam.getLocationId());
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(layout.getSiteId());
            LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(lockStorageParam.getLoad().getLoadSpecificationCode());
            lockStorageParam.setLockFlag(canLockStorageForTask(layout.getSiteId(),storageId, sysCell, lockStorageParam.getTaskId(), lockStorageParam.getLoad().getLoadCode(),loadSpecification,lockStorageParam.getLoad().getAngle()));
        }
        return lockStorageParam;
    }

    public LockStorageParam taskTryLockStorage(Object json) {
        LockStorageParam lockStorageParam = Util.GSON.fromJson(Util.GSON.toJson(json), LockStorageParam.class);
        return taskTryLockStore(lockStorageParam);
    }

    public List<LockStorageParam> taskTryLockStorages(Object json) {
        Type type = new TypeToken<List<LockStorageParam>>() {
        }.getType();
        List<LockStorageParam> lockStorageParams = Util.GSON.fromJson(Util.GSON.toJson(json), type);
        if (!CollectionUtils.isEmpty(lockStorageParams)) {
            for (LockStorageParam lockStorageParam : lockStorageParams) {
                taskTryLockStore(lockStorageParam);
            }
        }
        return lockStorageParams;
    }

    private boolean canLockStorage(Integer siteId,String storageId,String taskId,String loadId){
        boolean checkFailedResource = formTemplateService.getParamValue(siteId,"All","checkFailedResource",true);
        if(checkFailedResource){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            TaskFailedResourceDTO taskFailedResourceDTO = commonSiteMemory.getTaskFailedResourceDTO();
            String failedTaskId = taskFailedResourceDTO.getTaskStorages().get(storageId);
            if(failedTaskId != null && !failedTaskId.equals(taskId)){
                rmsLogService.trace(siteId,"任务[{}]载具[{}]无法使用储位[{}]，储位被任务[{}]占用",taskId,loadId,storageId,failedTaskId);
                return false;
            }
            String failedLoadId = taskFailedResourceDTO.getLoadStorages().get(storageId);
            if(failedLoadId != null && !failedLoadId.equals(loadId)){
                rmsLogService.trace(siteId,"任务[{}]载具[{}]无法使用储位[{}]，储位被载具[{}]占用",taskId,loadId,storageId,failedLoadId);
                return false;
            }
        }

        return true;
    }
}
