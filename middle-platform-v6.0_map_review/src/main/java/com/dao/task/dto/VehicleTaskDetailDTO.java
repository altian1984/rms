package com.dao.task.dto;

import com.dao.charger.entity.ChargeRecord;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.tasklog.TaskLog;
import com.dao.traffic.PathActionTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleTaskDetailDTO {
    private String currentVehicleCode;
    //车辆任务
    private VehicleTask vehicleTask;
    private ChargeRecord chargeRecord;
    //当前子任务路径
    private PathActionTask nowPath;
    private CustomTask customTask;

    private Map<String, VehicleTaskPrepare> taskFailed;

    private TaskLog currentTaskProcess;
}
