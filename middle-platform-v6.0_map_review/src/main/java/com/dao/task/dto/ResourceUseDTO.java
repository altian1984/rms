package com.dao.task.dto;

import com.dao.common.lock.LockTargetCellValue;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.scene.custom.entity.LockTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResourceUseDTO {

    private String actionCode;

    private String actionName;

    private Map<String, List<LocationUseDTO>> locationUse;

    private Map<String,List<LoadUseDTO>> loadUse;

    private Map<String,List<StorageUseDTO>> storageUse;


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    class LocationUseDTO{
        LockTargetCellValue locationLock;
        String type;
        String code;
        LockTime lockTime;
        LockTime resourceTime;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    class LoadUseDTO{
        String loadId;
        String loadCode;
        String loadType;
        String taskId;
        String vehicleUniqueId;
        String storageId;
        String storageCode;
        String storageType;
        String locationId;
        LockTime resourceTime;
        LockTime lockTime;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    class StorageUseDTO{
        String storageId;
        String storageCode;
        String storageType;
        String taskId;
        List<String> loadId;
        LockTime resourceTime;
        LockTime lockTime;
    }

    public void addLocation(String actionCode,LockTargetCellValue lockTargetCellValue,LockTime resourceTime,LockTime lockTime,String type,String code){
        if(CollectionUtils.isEmpty(locationUse)){
            locationUse = new HashMap<>();
        }
        List<ResourceUseDTO.LocationUseDTO> lockTargetCellValues = locationUse.get(actionCode);
        if(CollectionUtils.isEmpty(lockTargetCellValues)){
            lockTargetCellValues = new ArrayList<>();
        }
        LocationUseDTO locationUseDTO = new LocationUseDTO();
        locationUseDTO.setLocationLock(lockTargetCellValue);
        locationUseDTO.setResourceTime(resourceTime);
        locationUseDTO.setLockTime(lockTime);
        locationUseDTO.setCode(code);
        locationUseDTO.setType(type);
        lockTargetCellValues.add(locationUseDTO);
        locationUse.put(actionCode,lockTargetCellValues);
    }

    public void addLoad(String actionCode, String vehicleUniqueId, String locationId, String storageId,String storageCode,String storageType, String loadId,String loadCode,String loadType,String taskId, LockTime resourceTime, LockTime lockTime){
        if(CollectionUtils.isEmpty(loadUse)){
            loadUse = new HashMap<>();
        }
        List<LoadUseDTO> loadUseDTOS = loadUse.get(actionCode);
        if(CollectionUtils.isEmpty(loadUseDTOS)){
            loadUseDTOS = new ArrayList<>();
        }
        LoadUseDTO loadUseDTO = new LoadUseDTO();
        loadUseDTO.setLoadId(loadId);
        loadUseDTO.setLoadCode(loadCode);
        loadUseDTO.setLoadType(loadType);
        loadUseDTO.setVehicleUniqueId(vehicleUniqueId);
        loadUseDTO.setStorageId(storageId);
        loadUseDTO.setStorageCode(storageCode);
        loadUseDTO.setStorageType(storageType);
        loadUseDTO.setLocationId(locationId);
        loadUseDTO.setTaskId(taskId);
        loadUseDTO.setResourceTime(resourceTime);
        loadUseDTO.setLockTime(lockTime);
        loadUseDTOS.add(loadUseDTO);
        loadUse.put(actionCode,loadUseDTOS);
    }

    public void addStorage(String actionCode, List<String> loadId, String storageId,String storageCode,String storageType,String taskId, LockTime resourceTime, LockTime lockTime){
        if(CollectionUtils.isEmpty(storageUse)){
            storageUse = new HashMap<>();
        }
        List<StorageUseDTO> storageUseDTOS = storageUse.get(actionCode);
        if(CollectionUtils.isEmpty(storageUseDTOS)){
            storageUseDTOS = new ArrayList<>();
        }
        StorageUseDTO storageUseDTO = new StorageUseDTO();
        storageUseDTO.setLoadId(loadId);
        storageUseDTO.setStorageId(storageId);
        storageUseDTO.setStorageCode(storageCode);
        storageUseDTO.setStorageType(storageType);
        storageUseDTO.setTaskId(taskId);
        storageUseDTO.setResourceTime(resourceTime);
        storageUseDTO.setLockTime(lockTime);
        storageUseDTOS.add(storageUseDTO);
        storageUse.put(actionCode,storageUseDTOS);
    }
}
