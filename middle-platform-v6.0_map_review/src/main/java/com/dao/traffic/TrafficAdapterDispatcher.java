package com.dao.traffic;

import com.dao.common.BasicConstant;
import com.dao.common.log.RMSLogService;
import com.dao.dto.adapter.vehicle.AdapterResponseDTO;
import com.dao.dto.adapter.vehicle.AdapterTaskStatus;
import com.dao.dto.task.vda5050.VehicleOrder;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.task.TaskBuildService;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.vehicle.adapter.AdapterTaskBuildInter;
import com.dao.vehicle.adapter.impl.AdapterPathActionTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class TrafficAdapterDispatcher {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TaskBuildService taskBuildService;

    @Autowired
    private TrafficCommonLockService trafficCommonLockService;

    public AdapterResponseDTO sendPath(CommonSiteMemory commonSiteMemory, String vehicleCode, String vehicleModel, VehicleOrder vehicleOrder) {
        VehicleModel mode = commonSiteMemory.getVehicleModel(vehicleModel);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        if (mode != null && vehicle != null) {
            AdapterResponseDTO adapterResponseDTO = taskBuildService.sendPath(commonSiteMemory, vehicleModel, vehicleCode, mode.getAdapterType(vehicle), vehicleOrder);
            if (adapterResponseDTO != null) {
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode, vehicleModel);
                vehicleInfo.setAdapterTaskStatus(AdapterTaskStatus.HasNormalTask);
                commonSiteMemory.removeFormVehicleNextCellNoChange(vehicleCode, vehicleModel);
            }
            return adapterResponseDTO;
        }
        return null;
    }

    public AdapterResponseDTO cancelTask(CommonSiteMemory commonSiteMemory, String vehicleCode, String vehicleModel, String orderId, boolean isForce) {
        VehicleModel mode = commonSiteMemory.getVehicleModel(vehicleModel);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        if (mode != null && vehicle != null) {
            return taskBuildService.cancelTask(commonSiteMemory, vehicleModel, vehicleCode, mode.getAdapterType(vehicle), orderId, isForce);
        }
        return null;
    }

    public TrafficLockInter trafficLockInter(Integer siteId, String adapterType) {
        TrafficLockInter trafficLockInter;
        try {
            trafficLockInter = (TrafficLockInter) SpringUtil.getBean(Constant.ADAPTER_LOCK + adapterType);
            //trafficLockInter = (TrafficLockInter) SpringUtil.getBean(Constant.ADAPTER_LOCK + BasicConstant.AMR_SIMULATOR);
        } catch (Exception e) {
            rmsLogService.error(siteId, "当前未找到适配器[{}]锁格实现类，尝试寻找通用实现类", adapterType);
            trafficLockInter = trafficCommonLockService;
        }
        if (trafficLockInter == null) {
            trafficLockInter = trafficCommonLockService;
        }
        return trafficLockInter;
    }

    public AdapterResponseDTO noticeVehicleNewPathActionTask(Integer siteId, String vehicleUniqueId, String adapterType) {
        AdapterPathActionTaskService pathActionTaskService = null;
        try {
            pathActionTaskService = SpringUtil.getBean(Constant.ADAPTER_PATH_ACTION_TASK_ABUTMENT + adapterType,
                    AdapterPathActionTaskService.class);
        } catch (Exception e) {
            rmsLogService.error(siteId, "当前未找到适配器[{}]任务实现类", adapterType);
        }
        if (pathActionTaskService != null) {
            pathActionTaskService.noticeVehicleNewPathActionTask(siteId, vehicleUniqueId);
        }
        return null;
    }
}
