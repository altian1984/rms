package com.dao.vehicle.error;

import com.dao.alert.entity.AlertCenter;
import com.dao.dto.msg.vda5050.VehicleErrorDTO;
import com.dao.memory.CommonSiteMemory;

public interface VehicleErrorHandlerBase {

    /**
     * 记录小车错误 包括记录小车错误 任务日志 告警
     *
     * @param vehicleErrorDTO
     */
    void record(VehicleErrorDTO vehicleErrorDTO);

    void handle(AlertCenter alertCenter, CommonSiteMemory commonSiteMemory);
}