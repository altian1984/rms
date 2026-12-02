package com.dao.task.dto;


import com.dao.task.entity.VehicleTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.*;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/08/19
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MemoryNeedLockDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String taskId;

    private String switchTaskId;

    private String vehicleCode;

    private List<String> loads = new ArrayList<>();

    private Map<String,List<String>> loadMaps = new HashMap<>();

    private String loadType;

    /**
     * 锁定的目标点
     */
    private Map<String,List<String>> targetLocationIds = new HashMap<>();

    private List<String> targetLocations = new ArrayList<>();
    /**
     * 锁定的存储点
     */
    private Map<String,List<String>> storeCellIds = new HashMap<>();

    private Map<String,List<String>> relyStorages = new HashMap<>();

    private List<String> storages = new ArrayList<>();

    private String chargerCode;

    private String chargerId;

    private String chargerLocationId;


    private String mapId;

    private String vehicleType;

    private String vehicleModel;

    private String station;

    /**
     * 添加目标点
     *
     * @param locationId
     */
    public void addTargetCellId(String actionCode,String locationId) {
        if (locationId != null) {
            if (targetLocationIds == null) {
                targetLocationIds = new HashMap<>();
            }
            List<String> cells = this.targetLocationIds.get(actionCode);
            if(cells == null){
                cells = new ArrayList<>();
            }
            if(!cells.contains(locationId)){
                cells.add(locationId);
            }
            this.targetLocationIds.put(actionCode,cells);
            if(this.targetLocations == null){
                this.targetLocations = new ArrayList<>();
            }
            if(!this.targetLocations.contains(locationId)){
                this.targetLocations.add(locationId);
            }
        }
    }

    /**
     * 添加目标点
     *
     * @param targetLocationIds
     */
    public void addAllTargetCellIds(Map<String,List<String>> targetLocationIds) {
        if (targetLocationIds != null) {
            if (this.targetLocationIds == null) {
                this.targetLocationIds = new HashMap<>();
            }
            this.targetLocationIds.putAll(targetLocationIds);
            if(this.targetLocations == null){
                this.targetLocations = new ArrayList<>();
            }
            for(List<String> cells : targetLocationIds.values()){
                this.targetLocations.addAll(cells);
            }
        }
    }

    /**
     * 添加存储点
     *
     * @param storeCode
     */
    public void addStoreCellId(String actionCode,String storeCode) {
        if (storeCode != null) {
            if (storeCellIds == null) {
                storeCellIds = new HashMap<>();
            }
            List<String> stores = this.storeCellIds.get(actionCode);
            if(stores == null){
                stores = new ArrayList<>();
            }
            if(!stores.contains(storeCode)){
                stores.add(storeCode);
            }
            this.storeCellIds.put(actionCode,stores);
            if(this.storages == null){
                this.storages = new ArrayList<>();
            }
            if(!this.storages.contains(storeCode)){
                storages.add(storeCode);
            }
        }
    }

    /**
     * 添加存储点
     *
     * @param storeCode
     */
    public void addRelyStorage(String actionCode,String storeCode) {
        if (storeCode != null) {
            if (relyStorages == null) {
                relyStorages = new HashMap<>();
            }
            List<String> stores = this.relyStorages.get(actionCode);
            if(stores == null){
                stores = new ArrayList<>();
            }
            if(!stores.contains(storeCode)){
                stores.add(storeCode);
            }
            this.relyStorages.put(actionCode,stores);
            if(this.storages == null){
                this.storages = new ArrayList<>();
            }
            if(!this.storages.contains(storeCode)){
                storages.add(storeCode);
            }
        }
    }

    /**
     * 添加存储点
     *
     * @param storeCellIds
     */
    public void addAllStoreCellIds(Map<String,List<String>> storeCellIds) {
        if (storeCellIds != null) {
            if (this.storeCellIds == null) {
                this.storeCellIds = new HashMap<>();
            }
            this.storeCellIds.putAll(storeCellIds);
            if(this.storages == null){
                this.storages = new ArrayList<>();
            }
            for(List<String> storage : storeCellIds.values()){
                storages.addAll(storage);
            }
        }
    }

    public void addLoads(String loadId){
        if(loads == null){
            loads = new ArrayList<>();
        }
        if(loadId != null && !loads.contains(loadId)){
            loads.add(loadId);
        }
    }

    public void addActionLoad(String actionCode,String loadId){
        if(loadMaps == null){
            loadMaps = new HashMap<>();
        }
        List<String> actionLoads = loadMaps.get(actionCode);
        if(actionLoads == null){
            actionLoads = new ArrayList<>();
        }
        if(loadId != null && !actionLoads.contains(loadId)){
            actionLoads.add(loadId);
        }
        loadMaps.put(actionCode,actionLoads);
    }

    public static MemoryNeedLockDTO getMemoryNeedLockByTask(VehicleTask vehicleTask){
        MemoryNeedLockDTO memoryNeedLockDTO = new MemoryNeedLockDTO();
        memoryNeedLockDTO.addAllTargetCellIds(vehicleTask.getTargetLocationIds());
        memoryNeedLockDTO.addAllStoreCellIds(vehicleTask.getStoreCellIds());
        memoryNeedLockDTO.setLoads(vehicleTask.getLoads());
        memoryNeedLockDTO.setLoadType(vehicleTask.getLoadType());
        memoryNeedLockDTO.setLoadMaps(vehicleTask.getLoadIds());
        memoryNeedLockDTO.setVehicleCode(vehicleTask.getCurrentVehicleCode());
        memoryNeedLockDTO.setStation(vehicleTask.getStation());
        memoryNeedLockDTO.setTaskId(vehicleTask.getTaskId());
        memoryNeedLockDTO.setRelyStorages(vehicleTask.getRelyStorages());
        return memoryNeedLockDTO;
    }
}
