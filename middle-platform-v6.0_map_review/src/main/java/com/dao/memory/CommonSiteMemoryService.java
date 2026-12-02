package com.dao.memory;

import com.dao.collision3.model.Box3;
import com.dao.collision3.util.LockUtils;
import com.dao.common.lock.LockAreaValue;
import com.dao.common.lock.LockChargerValue;
import com.dao.common.lock.LockDeviceValue;
import com.dao.common.lock.LockStationValue;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ParamType;
import com.dao.entity.lock.LockCell;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SupportType;
import com.dao.matrixMap.entity.SysCell;
import com.dao.matrixMap.entity.TimeLimit;
import com.dao.matrixMap.entity.logic.AutomaticDoor;
import com.dao.matrixMap.entity.logic.Elevator;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.orderpool.TaskOrder;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.station.StationTask;
import com.dao.task.entity.ResourceLeave;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.area.entity.LArea;
import com.dao.util.DateUtil;
import com.dao.util.LockCellUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class CommonSiteMemoryService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public void deleteSystemAction(VehicleAction vehicleAction,CommonSiteMemory commonSiteMemory) {
        if(commonSiteMemory != null && vehicleAction != null){
            Integer siteId = commonSiteMemory.getSiteId();
            String mapKey = Util.createSystemActionKey(siteId,vehicleAction);
            rmsLogService.debug(siteId, "准备删除系统动作[{}]", mapKey);
            commonSiteMemory.getSystemActionMap().remove(mapKey);
        }

    }

    /**
     * 解锁小车
     *
     * @param vehicleCode
     * @param taskId
     */
    public boolean unBindVehicle(String vehicleCode, String vehicleModel, String taskId, CommonSiteMemory commonSiteMemory) {
        if (vehicleCode == null || vehicleModel == null) {
            return false;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        if (taskId == null) {
            rmsLogService.trace(siteId, "解除小车[{}]任务锁", vehicleCode);
            commonSiteMemory.getVehicleLockerKeyMap().remove(id);
        } else {
            String bindTask = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicleModel);
            if (bindTask != null && !taskId.equals(bindTask)) {
                rmsLogService.trace(siteId, "任务[{}]解除小车[{}]锁失败!当前小车绑定任务[{}]", taskId, vehicleCode, bindTask);
                return false;
            }
            rmsLogService.trace(siteId, "任务[{}]解除小车[{}]锁", bindTask, vehicleCode);
            commonSiteMemory.getVehicleLockerKeyMap().remove(id);
        }
        return true;
    }

    /**
     * 任务尝试锁目标点，可以锁就锁中
     *
     * @param
     * @param taskId
     * @param vehicleInfo
     * @return
     */
    public boolean canLockAreaTask(LArea mapArea, String taskId, VehicleInfo vehicleInfo, CommonSiteMemory commonSiteMemory) {
        String areaCode = mapArea.getCode();
        LockAreaValue currentLock = commonSiteMemory.getAreaLockMap().get(areaCode);
        if (currentLock != null && currentLock.getTaskVehicleUniqueIds() != null && currentLock.getTaskVehicleUniqueIds().containsKey(vehicleInfo.getId()) && currentLock.getTaskVehicleUniqueIds().get(vehicleInfo.getId()).equals(taskId)) {
            return true;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        if (!CollectionUtils.isEmpty(mapArea.getVehicleTypes())) {
            for (SupportType supportType : mapArea.getVehicleTypes()) {
                if (supportType.getVehicleType() != null && supportType.getVehicleType().equals(vehicleInfo.getVehicleType())) {
                    if (supportType.getVehicleModels() == null || supportType.getVehicleModels().contains(vehicleInfo.getVehicleModel())) {
                        Integer size = supportType.getSize();
                        if (size != null) {
                            //判断数量是否超出
                            long lockSize = 1;
                            LockAreaValue lockAreaValue = commonSiteMemory.getAreaLockMap().get(areaCode);
                            if (lockAreaValue != null) {
                                List<String> vehicleUniqueIds = lockAreaValue.getVehicleUniqueIds();
                                if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {
                                    if (vehicleUniqueIds.contains(vehicleInfo.getId())) {
                                        continue;
                                    } else {
                                        lockSize += vehicleUniqueIds.stream().filter(vehicleUniqueId -> {
                                            VehicleInfo v = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                                            return v != null && v.getVehicleType().equals(vehicleInfo.getVehicleType()) && (supportType.getVehicleModels() == null || (supportType.getVehicleModels().contains(vehicleInfo.getVehicleModel()) && supportType.getVehicleModels().contains(v.getVehicleModel())));
                                        }).count();
                                    }

                                }

                                Map<String, String> taskVehicleUniqueIds = lockAreaValue.getTaskVehicleUniqueIds();
                                if (!CollectionUtils.isEmpty(taskVehicleUniqueIds)) {
                                    if (taskVehicleUniqueIds.containsKey(vehicleInfo.getId())) {
                                        continue;
                                    } else {
                                        lockSize += taskVehicleUniqueIds.keySet().stream().filter(vehicleUniqueId -> {
                                            VehicleInfo v = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                                            return v != null && v.getVehicleType().equals(vehicleInfo.getVehicleType()) && (supportType.getVehicleModels() == null || (supportType.getVehicleModels().contains(vehicleInfo.getVehicleModel()) && supportType.getVehicleModels().contains(v.getVehicleModel())));
                                        }).count();
                                    }
                                }

                                if (lockSize > size) {
                                    rmsLogService.trace(siteId, "任务[{}]小车[{}]锁区域锁[{}]失败，当前区域锁限制小车类型数量", taskId, vehicleInfo.getVehicleCode(), mapArea.getCode());
                                    return false;
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!CollectionUtils.isEmpty(mapArea.getVehicleGroups())) {
            for (ResourceGroup resourceGroup : commonSiteMemory.getResourceGroupMap().values()) {
                if (ParamType.VEHICLE.toString().equals(resourceGroup.getGroupType())
                        && resourceGroup.getMembers() != null && resourceGroup.getMembers().contains(vehicleInfo.getId())
                        && mapArea.getVehicleGroups().containsKey(resourceGroup.getCode())) {
                    Integer size = mapArea.getVehicleGroups().get(resourceGroup.getCode());
                    if (size != null) {
                        long lockSize = 1;
                        LockAreaValue lockAreaValue = commonSiteMemory.getAreaLockMap().get(areaCode);
                        if (lockAreaValue != null) {
                            List<String> vehicleUniqueIds = lockAreaValue.getVehicleUniqueIds();
                            if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {
                                if (vehicleUniqueIds.contains(vehicleInfo.getId())) {
                                    continue;
                                } else {
                                    lockSize += vehicleUniqueIds.stream().filter(vehicleUniqueId -> resourceGroup.getMembers().contains(vehicleUniqueId)).count();
                                }

                            }

                            Map<String, String> taskVehicleUniqueIds = lockAreaValue.getTaskVehicleUniqueIds();
                            if (!CollectionUtils.isEmpty(taskVehicleUniqueIds)) {
                                if (taskVehicleUniqueIds.containsKey(vehicleInfo.getId())) {
                                    continue;
                                } else {
                                    lockSize += taskVehicleUniqueIds.keySet().stream().filter(vehicleUniqueId -> resourceGroup.getMembers().contains(vehicleUniqueId)).count();
                                }
                            }

                            if (lockSize > size) {
                                rmsLogService.trace(siteId, "任务[{}]小车[{}]锁区域锁[{}]失败，当前区域锁限制小车组数量", taskId, vehicleInfo.getVehicleCode(), mapArea.getCode());
                                return false;
                            }
                        }
                    }
                }
            }
        }
        if (!CollectionUtils.isEmpty(mapArea.getTaskCodes())) {
            CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);
            if (customTask != null && mapArea.getTaskCodes().containsKey(customTask.getCode())) {
                Integer size = mapArea.getTaskCodes().get(customTask.getCode());
                if (size != null) {
                    long lockSize = 1;
                    LockAreaValue lockAreaValue = commonSiteMemory.getAreaLockMap().get(areaCode);
                    if (lockAreaValue != null) {
                        List<String> vehicleUniqueIds = lockAreaValue.getVehicleUniqueIds();
                        if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {
                            if (!vehicleUniqueIds.contains(vehicleInfo.getId())) {
                                lockSize += vehicleUniqueIds.stream().filter(vehicleUniqueId -> {
                                    String currentTaskId = commonSiteMemory.getVehicleLockerKeyMap().get(vehicleUniqueId);
                                    if (currentTaskId != null) {
                                        CustomTask customTask1 = commonSiteMemory.getCustomTaskMap().get(currentTaskId);
                                        return customTask1 != null && customTask1.getCode().equals(customTask.getCode());
                                    }
                                    return false;
                                }).count();
                            }
                        }

                        Map<String, String> taskVehicleUniqueIds = lockAreaValue.getTaskVehicleUniqueIds();
                        if (!CollectionUtils.isEmpty(taskVehicleUniqueIds)) {
                            if (!taskVehicleUniqueIds.containsKey(vehicleInfo.getId())) {
                                lockSize += taskVehicleUniqueIds.keySet().stream().filter(vehicleUniqueId -> {
                                    String currentTaskId = commonSiteMemory.getVehicleLockerKeyMap().get(vehicleUniqueId);
                                    if (currentTaskId != null) {
                                        CustomTask customTask1 = commonSiteMemory.getCustomTaskMap().get(currentTaskId);
                                        return customTask1 != null && customTask1.getCode().equals(customTask.getCode());
                                    }
                                    return false;
                                }).count();
                            }
                        }

                        if (lockSize > size) {
                            rmsLogService.trace(siteId, "任务[{}]小车[{}]锁区域锁[{}]失败，当前区域锁限制任务[{}]数量", taskId, vehicleInfo.getVehicleCode(), mapArea.getCode(), customTask.getName());
                            return false;
                        }
                    }
                }
            }
        }
        if (!CollectionUtils.isEmpty(mapArea.getTimes())) {
            String timeZoneId = GlobalMemory.timeZoneId;
            LocalDateTime localDateTime = LocalDateTime.now();
            localDateTime = DateUtil.getLocalDateTimeByTineZone(localDateTime, timeZoneId);
            List<DayOfWeek> weeks;
            for (TimeLimit timeLimit : mapArea.getTimes()) {
                weeks = timeLimit.getWeeks();
                //判断当前星期日期是否一样
                if (weeks != null && weeks.contains(localDateTime.getDayOfWeek())) {
                    //判断当前时间是否一致
                    boolean isTimeRange = DateUtil.isTimeRange(localDateTime.toLocalTime(), timeLimit.getStartTime(), timeLimit.getEndTime());
                    if (isTimeRange) {
                        Integer size = timeLimit.getSize();
                        if (size != null) {
                            long lockSize = 1;
                            LockAreaValue lockAreaValue = commonSiteMemory.getAreaLockMap().get(areaCode);
                            if (lockAreaValue != null) {
                                List<String> vehicleUniqueIds = lockAreaValue.getVehicleUniqueIds();
                                if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {
                                    if (vehicleUniqueIds.contains(vehicleInfo.getId())) {
                                        continue;
                                    } else {
                                        lockSize += vehicleUniqueIds.size();
                                    }

                                }

                                Map<String, String> taskVehicleUniqueIds = lockAreaValue.getTaskVehicleUniqueIds();
                                if (!CollectionUtils.isEmpty(taskVehicleUniqueIds)) {
                                    if (taskVehicleUniqueIds.containsKey(vehicleInfo.getId())) {
                                        continue;
                                    } else {
                                        lockSize += size;
                                    }
                                }

                                if (lockSize > size) {
                                    rmsLogService.trace(siteId, "任务[{}]小车[{}]锁区域锁[{}]失败，当前区域锁限制当前时间段的车数", taskId, vehicleInfo.getVehicleCode(), mapArea.getCode());
                                    return false;
                                }
                            }
                        }
                    }
                }
            }
        }

        if (mapArea.getMaxSize() != null && mapArea.getMaxSize() < 1) {
            return false;
        }

        Map<String, String> tasks = new HashMap<>();
        tasks.put(vehicleInfo.getId(), taskId);
        LockAreaValue taskAreaValue = new LockAreaValue();
        taskAreaValue.setTaskVehicleUniqueIds(tasks);
        taskAreaValue.setAreaCode(areaCode);
        //rmsLogService.trace(siteId,"任务[{}]尝试锁区域点位锁[{}],原任务区域点位锁[{}]",taskId,Util.GSON.toJson(taskAreaValue),Util.GSON.toJson(areaLockMap.get(areaCode)));
        LockAreaValue result = commonSiteMemory.getAreaLockMap().putIfAbsent(areaCode, taskAreaValue);
        if (result != null) {
            if (mapArea.getMaxSize() != null
                    && !result.getVehicleUniqueIds().contains(vehicleInfo.getId())
                    && !result.getTaskVehicleUniqueIds().containsKey(vehicleInfo.getId())
                    && result.getVehicleUniqueIds().size() + result.getTaskVehicleUniqueIds().size() + 1 > mapArea.getMaxSize()) {
                //rmsLogService.trace(siteId,"任务[{}]尝试锁区域[{}]失败,当前车辆区域已经超限制!",taskId,areaCode);
                return false;
            }
            if (!result.getTaskVehicleUniqueIds().containsKey(vehicleInfo.getId())) {
                result.getTaskVehicleUniqueIds().put(vehicleInfo.getId(), taskId);
            }
        }
        return true;

    }

    /**
     * 根据任务解绑货物
     *
     * @param taskId
     */
    public boolean unLockLoadsByTaskId(String taskId,CommonSiteMemory commonSiteMemory) {
        if (taskId == null) {
            return false;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        Iterator<String> iter = commonSiteMemory.getLoadLockMap().keySet().iterator();
        while (iter.hasNext()) {
            String key = iter.next();
            String task = commonSiteMemory.getLoadLockMap().get(key);
            if (taskId.equals(task)) {
                iter.remove();
                commonSiteMemory.getLoadLockMap().remove(key);
                rmsLogService.trace(siteId, "任务[{}]解除载具锁[{}]", taskId, key);
            }
        }
        return true;
    }

    /**
     * 订单是否可以锁pod，true：可以，false：不可以
     *
     * @param loadUniqueId
     * @return
     */
    public Boolean canLockTaskOrderLoad(String loadUniqueId, String taskOrderId, CommonSiteMemory commonSiteMemory) {
        if (StringUtils.isEmpty(loadUniqueId)) {
            return false;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        String taskId = commonSiteMemory.getLoadLockMap().get(loadUniqueId);
        if (taskId == null) {
            String oldTask = commonSiteMemory.getLoadTaskOrderLockMap().putIfAbsent(loadUniqueId, taskOrderId);
            rmsLogService.trace(siteId, "订单[{}]尝试锁载具[{}]，原有载具订单锁[{}]！", taskOrderId, loadUniqueId, oldTask);
            return oldTask == null || oldTask.equals(taskOrderId);
        } else {
            //看下任务
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
            if (vehicleTask == null) {
                rmsLogService.debug(siteId, "订单[{}]锁载具[{}]出现异常，存在载具锁[{}]，但是任务不存在！", taskOrderId, loadUniqueId, taskId);
            } else {
                String customTaskCode = vehicleTask.getOrderId();
                rmsLogService.trace(siteId, "订单[{}]尝试锁载具[{}]，载具正在执行任务[{}]，任务上级[{}]！", taskOrderId, loadUniqueId, taskId, customTaskCode);
                if (customTaskCode != null) {
                    if (taskOrderId.equals(customTaskCode)) {
                        String oldTask = commonSiteMemory.getLoadTaskOrderLockMap().putIfAbsent(loadUniqueId, taskOrderId);
                        return oldTask == null || oldTask.equals(taskOrderId);
                    } else {
                        StationTask stationTask = commonSiteMemory.getStationTaskMap().get(customTaskCode);
                        if (stationTask != null) {
                            if (taskOrderId.equals(stationTask.getOrderId())) {
                                String oldTask = commonSiteMemory.getLoadTaskOrderLockMap().putIfAbsent(loadUniqueId, taskOrderId);
                                return oldTask == null || oldTask.equals(taskOrderId);
                            }
                        } else {
                            TaskOrder oldOrder = commonSiteMemory.getExecuteTaskOrderMap().get(customTaskCode);
                            if (oldOrder == null) {
                                String oldTask = commonSiteMemory.getLoadTaskOrderLockMap().putIfAbsent(loadUniqueId, taskOrderId);
                                return oldTask == null || oldTask.equals(taskOrderId);
                            }
                        }
                    }
                } else if (TaskStatus.Wait.equals(vehicleTask.getTaskStatus())) {
                    String oldTask = commonSiteMemory.getLoadTaskOrderLockMap().putIfAbsent(loadUniqueId, taskOrderId);
                    return oldTask == null || oldTask.equals(taskOrderId);
                }
            }
            return false;
        }
    }

    /**
     * 根据任务解绑货物
     *
     * @param loadUniqueId
     */
    public boolean unLockLoadByTaskOrderId(String loadUniqueId, String taskOrderId, CommonSiteMemory commonSiteMemory) {
        if (taskOrderId == null && loadUniqueId == null) {
            return false;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        if (loadUniqueId != null) {
            String orderId = commonSiteMemory.getLoadTaskOrderLockMap().get(loadUniqueId);
            if (taskOrderId == null || taskOrderId.equals(orderId)) {
                rmsLogService.trace(siteId, "解除载具[{}]订单锁[{}]", loadUniqueId, orderId);
                commonSiteMemory.getLoadTaskOrderLockMap().remove(loadUniqueId);
            }
        } else {
            Iterator<String> iterator = commonSiteMemory.getLoadTaskOrderLockMap().keySet().iterator();
            while (iterator.hasNext()) {
                String key = iterator.next();
                String orderId = commonSiteMemory.getLoadTaskOrderLockMap().get(key);
                if (taskOrderId.equals(orderId)) {
                    rmsLogService.trace(siteId, "解除订单[{}]载具[{}]", taskOrderId, key);
                    iterator.remove();
                    commonSiteMemory.getLoadTaskOrderLockMap().remove(key);
                }
            }
        }
        return true;
    }

    /**
     * 根据任务解绑货物
     *
     * @param taskOrderCode
     */
    public boolean unLockLoadsByTaskOrderCode(String taskOrderCode, CommonSiteMemory commonSiteMemory) {
        if (taskOrderCode == null) {
            return false;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        Iterator<String> iter = commonSiteMemory.getLoadTaskOrderLockMap().keySet().iterator();
        while (iter.hasNext()) {
            String key = iter.next();
            String task = commonSiteMemory.getLoadTaskOrderLockMap().get(key);
            if (taskOrderCode.equals(task)) {
                iter.remove();
                commonSiteMemory.getLoadTaskOrderLockMap().remove(key);
                rmsLogService.trace(siteId, "订单[{}]解除载具锁[{}]", taskOrderCode, key);
            }
        }

        return true;
    }

    public void addLeaveVehicle(String vehicleCode, String vehicleModel, String item, List<String> backZones, CommonSiteMemory commonSiteMemory) {
        if (vehicleCode == null || vehicleModel == null) {
            return;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        List<String> rest = new ArrayList<>();
        if (backZones != null) {
            rest.addAll(backZones);
        }
        ResourceLeave resourceLeave = new ResourceLeave();
        resourceLeave.setItem(item);
        resourceLeave.setBackZones(rest);
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        commonSiteMemory.getNeedLeaveVehicle().put(id, resourceLeave);
        rmsLogService.debug(siteId, "小车[{}]准备回休息区{}", vehicleCode, Util.GSON.toJson(rest));
    }

    /**
     * 解锁充电桩
     *
     * @param chargerCode
     * @param vehicleCode
     * @return
     */
    public Boolean unlockCharger(String chargerCode, String vehicleCode, String vehicleModel, CommonSiteMemory commonSiteMemory) {
        if (vehicleCode == null || chargerCode == null) {
            return false;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        LockChargerValue chargerValue = commonSiteMemory.getChargerLockMap().get(chargerCode);
        if (chargerValue != null) {
            if (chargerValue.getVehicleCode() != null && chargerValue.getVehicleCode().equals(vehicleCode) && chargerValue.getVehicleModel().equals(vehicleModel)) {
                LockChargerValue result = commonSiteMemory.getChargerLockMap().remove(chargerCode);
                rmsLogService.info(siteId, "解锁充电桩:{},vehicleCode:{}", result.getChargerId(), vehicleModel);
                return true;
            } else {
                return false;
            }
        }
        return true;
    }

    /**
     * 解锁充电桩
     *
     * @param vehicleCode
     * @return
     */
    public void unlockChargerByVehicle(String vehicleCode, String vehicleModel, String taskId, CommonSiteMemory commonSiteMemory) {
        if (vehicleCode == null || vehicleModel == null || taskId == null) {
            return;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        Iterator<String> iter = commonSiteMemory.getChargerLockMap().keySet().iterator();
        while (iter.hasNext()) {
            String key = iter.next();
            LockChargerValue lockChargerValue = commonSiteMemory.getChargerLockMap().get(key);
            if (vehicleCode.equals(lockChargerValue.getVehicleCode()) && vehicleModel.equals(lockChargerValue.getVehicleModel()) && taskId.equals(lockChargerValue.getTaskId())) {
                iter.remove();
                commonSiteMemory.getChargerLockMap().remove(key);
                rmsLogService.trace(siteId, "小车[{}]解除充电桩锁[{}]", vehicleCode, Util.GSON.toJson(lockChargerValue));
            }
        }
    }

    /**
     * 根据小车Id删掉暂停动作
     */
    public void deletePauseActionByVehicleUniqueId(String vehicleUniqueId,CommonSiteMemory commonSiteMemory) {
        rmsLogService.debug(commonSiteMemory.getSiteId(), "准备删除小车[{}]暂停的实体", vehicleUniqueId);
        commonSiteMemory.getPauseActionMap().remove(vehicleUniqueId);
    }

    /**
     * @param stationCode
     * @param maxSize
     * @param taskOrderId
     * @return
     */
    public boolean canLockStation(String stationCode, int maxSize, String taskOrderId, CommonSiteMemory commonSiteMemory) {
        if (stationCode == null || taskOrderId == null) {
            return false;
        }
        LockStationValue stationValue = new LockStationValue();
        stationValue.setStationCode(stationCode);
        LockStationValue old = commonSiteMemory.getStationLockMap().putIfAbsent(stationCode, stationValue);
        if (old != null) {
            stationValue = old;
        }
        List<String> taskOrderIds = stationValue.getTaskOrderIds();
        rmsLogService.trace(commonSiteMemory.getSiteId(), "订单[{}]尝试锁站点[{}],站点最大限制数量[{}],当前站点锁数量[{}]!", taskOrderId, stationCode, maxSize, taskOrderIds.size());
        if (taskOrderIds.contains(taskOrderId)) {
            return true;
        }
        stationValue.getTaskOrderIds().add(taskOrderId);
        List<String> loads = new ArrayList<>();
        for(String orderId : taskOrderIds){
            TaskOrder taskOrder = commonSiteMemory.getTaskOrderMap().get(orderId);
            if(taskOrder == null){
                taskOrder = commonSiteMemory.getExecuteTaskOrder(orderId);
            }
            if(taskOrder != null){
                String loadId = Util.createId(commonSiteMemory.getSiteId(),taskOrder.getLoadType(),taskOrder.getLoadCode());
                if(!loads.contains(loadId)){
                    loads.add(loadId);
                }
            }
        }
        if (loads.size() > maxSize) {
            stationValue.getTaskOrderIds().remove(taskOrderId);
            return false;
        }
        return true;
    }

    /**
     * @param stationCode
     * @param waitCell
     * @param taskOrderId
     * @return
     */
    public boolean canLockStationWaitOrder(String stationCode, String waitCell, String taskOrderId, int maxSize, CommonSiteMemory commonSiteMemory) {
        if (canLockStation(stationCode, maxSize, taskOrderId, commonSiteMemory)) {
            String orderId = commonSiteMemory.getStationWaitOrder().putIfAbsent(waitCell, taskOrderId);
            rmsLogService.trace(commonSiteMemory.getSiteId(), "订单[{}]尝试使用站点[{}]排队点[{}],当前点位订单[{}]!", taskOrderId, stationCode, waitCell, orderId);
            if ((orderId == null || orderId.equals(taskOrderId))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 锁电梯锁
     * @param orderNode
     * @param commonSiteMemory
     * @return
     */
    public boolean canLockTaskDevice(String deviceCode,OrderNode orderNode,OrderNode nextOrderNode, VehicleInfo vehicleInfo, CommonSiteMemory commonSiteMemory){
        boolean flag = true;
        if(orderNode != null){
            LockDeviceValue lockDeviceValue = new LockDeviceValue();
            lockDeviceValue.setMapDeviceCode(deviceCode);
            lockDeviceValue.setStartAreaCode(orderNode.getAreaCode());
            if(nextOrderNode != null){
                lockDeviceValue.setEndAreaCode(nextOrderNode.getAreaCode());
            }else{
                lockDeviceValue.setEndAreaCode(orderNode.getAreaCode());
            }
            lockDeviceValue.setLocationId(orderNode.getNodePosition().getLocationId());
            lockDeviceValue.setVehicleCode(vehicleInfo.getVehicleCode());
            lockDeviceValue.setVehicleModel(vehicleInfo.getVehicleModel());
            lockDeviceValue.setTaskId(orderNode.getTaskId());
            lockDeviceValue.setTimeStamp(System.currentTimeMillis());
            LockDeviceValue result = commonSiteMemory.getDeviceTaskLockMap().putIfAbsent(deviceCode, lockDeviceValue);
            if(result != null && (!result.getVehicleCode().equals(vehicleInfo.getVehicleCode()) || !result.getVehicleModel().equals(vehicleInfo.getVehicleModel()))){
                flag = false;
                rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]锁设备[{}]失败，当前设备正在执行[{}]",orderNode.getTaskId(),deviceCode,Util.GSON.toJson(result));
            }
            LockDeviceValue elevatorValue = commonSiteMemory.getVehicleDeviceLockMap().get(deviceCode);
            if(elevatorValue != null && (!elevatorValue.getVehicleCode().equals(vehicleInfo.getVehicleCode()) || !elevatorValue.getVehicleModel().equals(vehicleInfo.getVehicleModel()))){
                flag = false;
                unlockTaskDevice(null,deviceCode,lockDeviceValue.getTaskId(),commonSiteMemory);
                rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]锁设备[{}]失败，当前设备有小车[{}]",orderNode.getTaskId(),deviceCode,Util.GSON.toJson(elevatorValue));
            }
        }

        return flag;
    }

    /**
     * 解除设备锁
     * @param
     * @param taskId
     * @param commonSiteMemory
     */
    public void unlockTaskDevice(String locationId,String deviceCode,String taskId, CommonSiteMemory commonSiteMemory){
        if(deviceCode != null){
            LockDeviceValue lockDeviceValue = commonSiteMemory.getDeviceTaskLockMap().get(deviceCode);
            if(lockDeviceValue != null && (locationId == null || locationId.equals(lockDeviceValue.getLocationId())) && (taskId == null || taskId.equals(lockDeviceValue.getTaskId()))){
                commonSiteMemory.getDeviceTaskLockMap().remove(deviceCode);
                rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]解除设备锁[{}]",taskId,Util.GSON.toJson(lockDeviceValue));
            }
        }else if(locationId != null || taskId != null){
            Iterator<String> iterator = commonSiteMemory.getDeviceTaskLockMap().keySet().iterator();
            while (iterator.hasNext()){
                String key = iterator.next();
                LockDeviceValue lockDeviceValue = commonSiteMemory.getDeviceTaskLockMap().get(key);
                if(lockDeviceValue != null){
                    if((locationId == null || locationId.equals(lockDeviceValue.getLocationId())) && (taskId == null || taskId.equals(lockDeviceValue.getTaskId()))){
                        iterator.remove();
                        commonSiteMemory.getDeviceTaskLockMap().remove(key);
                        rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]解除电梯锁[{}]",taskId,Util.GSON.toJson(lockDeviceValue));
                    }
                }
            }
        }
    }

    public void lockDevice(VehicleInfo vehicleInfo, LockCell lockCell, Layout layout, CommonSiteMemory commonSiteMemory){
        if(layout != null && vehicleInfo.getCurrentLocationId() != null){
            String currentLocation = vehicleInfo.getCurrentLocationId();
            SysCell currentCell = layout.getSysCellMap().get(currentLocation);
            if(currentCell != null){
                if(ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode())){
                    //小车在电梯内
                    String elevatorCode = null;
                    if(!CollectionUtils.isEmpty(layout.getElevatorList())){
                        for(Elevator elevator : layout.getElevatorList()){
                            if(elevator.getCode() != null){
                                if(elevator.getInteriorCell() != null && elevator.getInteriorCell().contains(currentLocation)){
                                    elevatorCode = elevator.getCode();
                                    break;
                                }
                            }
                        }
                    }
                    if(elevatorCode != null){
                        LockDeviceValue lockDeviceValue = new LockDeviceValue();
                        lockDeviceValue.setMapDeviceCode(elevatorCode);
                        lockDeviceValue.setStartAreaCode(vehicleInfo.getAreaCode());
                        lockDeviceValue.setEndAreaCode(vehicleInfo.getAreaCode());
                        lockDeviceValue.setLocationId(currentLocation);
                        lockDeviceValue.setVehicleCode(vehicleInfo.getVehicleCode());
                        lockDeviceValue.setVehicleModel(vehicleInfo.getVehicleModel());
                        lockDeviceValue.setTimeStamp(System.currentTimeMillis());
                        commonSiteMemory.getVehicleDeviceLockMap().put(elevatorCode, lockDeviceValue);
                    }
                }else{
                    //小车的形状
                    Box3 bodyBox = new Box3(lockCell);
                    bodyBox.initVertexes();
                    if(!CollectionUtils.isEmpty(layout.getAreaList()) && layout.getAreaList().containsKey(currentCell.getAreaCode())){
                        LogicMap logicMap = layout.getAreaList().get(currentCell.getAreaCode());
                        if(!CollectionUtils.isEmpty(logicMap.getAutomaticDoorList())){

                            for(AutomaticDoor automaticDoor : logicMap.getAutomaticDoorList()){
                                if(automaticDoor.getCode() != null && !CollectionUtils.isEmpty(automaticDoor.getAreaPoints())){
                                    Box3 autoBox3 = LockCellUtil.buildBox(automaticDoor.getCode(),automaticDoor.getAreaPoints());
                                    boolean flag = LockUtils.isShapeIntersect(bodyBox,autoBox3);
                                    if(flag){
                                        LockDeviceValue lockDeviceValue = new LockDeviceValue();
                                        lockDeviceValue.setMapDeviceCode(automaticDoor.getCode());
                                        lockDeviceValue.setStartAreaCode(vehicleInfo.getAreaCode());
                                        lockDeviceValue.setEndAreaCode(vehicleInfo.getAreaCode());
                                        lockDeviceValue.setLocationId(currentLocation);
                                        lockDeviceValue.setVehicleCode(vehicleInfo.getVehicleCode());
                                        lockDeviceValue.setVehicleModel(vehicleInfo.getVehicleModel());
                                        lockDeviceValue.setTimeStamp(System.currentTimeMillis());
                                        commonSiteMemory.getVehicleDeviceLockMap().put(automaticDoor.getCode(), lockDeviceValue);
                                        break;
                                    }
                                }

                            }
                        }
                    }
                }
            }
        }
    }

    public void unlockDeviceByPercent(VehicleInfo vehicleInfo, CommonSiteMemory commonSiteMemory){
        if(!CollectionUtils.isEmpty(commonSiteMemory.getVehicleDeviceLockMap())){
            Iterator<String> iterator = commonSiteMemory.getVehicleDeviceLockMap().keySet().iterator();
            while (iterator.hasNext()){
                String deviceCode = iterator.next();
                LockDeviceValue lockDeviceValue = commonSiteMemory.getVehicleDeviceLockMap().get(deviceCode);
                if(lockDeviceValue != null && vehicleInfo.getVehicleCode().equals(lockDeviceValue.getVehicleCode()) && vehicleInfo.getVehicleModel().equals(lockDeviceValue.getVehicleModel())
                        && (vehicleInfo.getCurrentLocationId() == null || !vehicleInfo.getCurrentLocationId().equals(lockDeviceValue.getLocationId()))){
                    iterator.remove();
                    commonSiteMemory.getVehicleDeviceLockMap().remove(deviceCode);
                    rmsLogService.trace(commonSiteMemory.getSiteId(),"小车[{}]解除设备锁[{}]",vehicleInfo.getId(),Util.GSON.toJson(lockDeviceValue));
                }
            }
        }
    }

    public void unlockDeviceByVehicle(String vehicleId, CommonSiteMemory commonSiteMemory){
        if(!CollectionUtils.isEmpty(commonSiteMemory.getVehicleDeviceLockMap()) && vehicleId != null){
            Iterator<String> iterator = commonSiteMemory.getVehicleDeviceLockMap().keySet().iterator();
            while (iterator.hasNext()){
                String elevatorCode = iterator.next();
                LockDeviceValue lockDeviceValue = commonSiteMemory.getVehicleDeviceLockMap().get(elevatorCode);
                if(lockDeviceValue != null && vehicleId.equals(Util.createId(commonSiteMemory.getSiteId(), lockDeviceValue.getVehicleModel(), lockDeviceValue.getVehicleCode()))){
                    iterator.remove();
                    commonSiteMemory.getVehicleDeviceLockMap().remove(elevatorCode);
                    rmsLogService.trace(commonSiteMemory.getSiteId(),"小车[{}]解除设备锁[{}]",vehicleId,Util.GSON.toJson(lockDeviceValue));
                }
            }
        }
    }

    /**
     * 获取地图设备的锁
     * @param commonSiteMemory
     * @param deviceCode
     * @return
     */
    public LockDeviceValue getDeviceLocks(CommonSiteMemory commonSiteMemory,String deviceCode){
        if(commonSiteMemory != null && deviceCode != null){
            LockDeviceValue lockDeviceValue = commonSiteMemory.getVehicleDeviceLockMap().get(deviceCode);
            if(lockDeviceValue == null){
                lockDeviceValue = commonSiteMemory.getDeviceTaskLockMap().get(deviceCode);
            }
            return lockDeviceValue;
        }
        return null;
    }
}
