package com.dao.common.lock;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.vehicle.VehicleInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockTargetLocationParam {

    @Program(code = "locationId",name = "locationId",desc = "地图点位")
    private String locationId;
    @Program(code = "taskId",name = "taskId",desc = "任务id")
    private String taskId;
    @Program(code = "targetAngle",name = "targetAngle",desc = "到点目标角度",type = ProgramConstant.INTEGER)
    private Integer targetAngle;
    @Program(code = "vehicle",name = "vehicle",desc = "小车详情",type = ProgramConstant.OBJECT)
    private VehicleInfo vehicle;
    @Program(code = "lockFlag",name = "lockFlag",desc = "是否锁中",type = ProgramConstant.BOOLEAN)
    private Boolean lockFlag;
}
