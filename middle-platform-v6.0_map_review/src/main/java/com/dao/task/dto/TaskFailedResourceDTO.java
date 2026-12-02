package com.dao.task.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskFailedResourceDTO {
    private Map<String,String> taskLocations = new NullSafeConcurrentMap<>();

    private Map<String,String> vehicleLocations = new NullSafeConcurrentMap<>();

    private Map<String,String> taskStorages = new NullSafeConcurrentMap<>();

    private Map<String,String> loadStorages = new NullSafeConcurrentMap<>();

    public void addTaskLocation(String locationId,String taskId){
        taskLocations.putIfAbsent(locationId,taskId);
    }

    public void addVehicleLocation(String locationId,String vehicleId){
        vehicleLocations.putIfAbsent(locationId,vehicleId);
    }

    public void addTaskStorage(String storageId,String taskId){
        taskStorages.putIfAbsent(storageId,taskId);
    }

    public void addLoadStorage(String storageId,String loadId){
        loadStorages.putIfAbsent(storageId,loadId);
    }
}
