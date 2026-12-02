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
@NoArgsConstructor
@AllArgsConstructor
public class TaskResourceDTO {

    private String taskId;

    private String customTaskCode;

    private List<VehicleUseDTO> vehicleUse;

    private Map<String,ResourceUseDTO> resourceUseDTOMap = new HashMap<>();

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    class VehicleUseDTO{

        String vehicleCode;
        String vehicleType;
        String vehicleTypeName;
        VehicleStatus vehicleStatus;
        String currentTask;
    }

    public void createVehicleDTO(String vehicleCode,String vehicleType,String vehicleTypeName,VehicleStatus vehicleStatus,String currentTask){
        VehicleUseDTO vehicleUseDTO = new VehicleUseDTO();
        vehicleUseDTO.setVehicleCode(vehicleCode);
        vehicleUseDTO.setVehicleType(vehicleType);
        vehicleUseDTO.setVehicleStatus(vehicleStatus);
        vehicleUseDTO.setCurrentTask(currentTask);
        vehicleUseDTO.setVehicleTypeName(vehicleTypeName);
        if(CollectionUtils.isEmpty(vehicleUse)){
            vehicleUse = new ArrayList<>();
        }
        vehicleUse.add(vehicleUseDTO);
    }

    public void addLocation(String actionCode,String actionName,LockTargetCellValue lockTargetCellValue,LockTime resourceTime,LockTime lockTime,String type,String code){
        ResourceUseDTO resourceUseDTO = resourceUseDTOMap.get(actionCode);
        if(resourceUseDTO == null){
            resourceUseDTO = new ResourceUseDTO();
            resourceUseDTO.setActionCode(actionCode);
            resourceUseDTO.setActionName(actionName);
        }
        resourceUseDTO.addLocation(actionCode, lockTargetCellValue, resourceTime, lockTime, type, code);
        resourceUseDTOMap.put(actionCode,resourceUseDTO);
    }

    public void addLoad(String actionCode, String actionName, String locationId, String vehicleUniqueId, String storageId, String storageCode, String storageType, String loadId,String loadCode,String loadType,String taskId, LockTime resourceTime, LockTime lockTime){
        ResourceUseDTO resourceUseDTO = resourceUseDTOMap.get(actionCode);
        if(resourceUseDTO == null){
            resourceUseDTO = new ResourceUseDTO();
            resourceUseDTO.setActionCode(actionCode);
            resourceUseDTO.setActionName(actionName);
        }
        resourceUseDTO.addLoad(actionCode, vehicleUniqueId, locationId, storageId, storageCode, storageType, loadId, loadCode, loadType, taskId, resourceTime, lockTime);
        resourceUseDTOMap.put(actionCode,resourceUseDTO);
    }

    public void addStorage(String actionCode, String actionName, List<String> loadId, String storageId,String storageCode,String storageType,String taskId, LockTime resourceTime, LockTime lockTime){
        ResourceUseDTO resourceUseDTO = resourceUseDTOMap.get(actionCode);
        if(resourceUseDTO == null){
            resourceUseDTO = new ResourceUseDTO();
            resourceUseDTO.setActionCode(actionCode);
            resourceUseDTO.setActionName(actionName);
        }
        resourceUseDTO.addStorage(actionCode, loadId, storageId, storageCode, storageType, taskId, resourceTime, lockTime);
        resourceUseDTOMap.put(actionCode,resourceUseDTO);
    }
}
