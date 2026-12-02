package com.dao.task.dto;

import com.dao.common.ProgramConstant;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BuildPathParam {

    @Program(code = "isEmpty",name = "isEmpty",desc = "小车是否是空车",type = ProgramConstant.BOOLEAN)
    private Boolean isEmpty;

    @Program(code = "vehicle",name = "vehicle",desc = "小车详情信息",type = ProgramConstant.OBJECT,required = true)
    private VehicleInfo vehicle;

    @Program(code = "vehicleCurrentDirection",name = "vehicleCurrentDirection",type = ProgramConstant.INTEGER,desc = "小车当前角度")
    private Integer vehicleCurrentDirection;

    @Program(code = "taskId",name = "taskId",desc = "任务id",required = true)
    private String taskId;

    @Program(code = "startLocationId",name = "startLocationId",desc = "任务起始点",required = true)
    private String startLocationId;

    @Program(code = "targetLocationId",name = "targetLocationId",desc = "任务目标点",required = true)
    private String targetLocationId;

    @Program(code = "mapScopeCode",name = "mapScopeCode",desc = "地图路线code")
    private String mapScopeCode;

    @Program(code = "passPoints",name = "passPoints",desc = "任务必经点",type = ProgramConstant.LIST)
    private List<String> passPoints;

    @Program(code = "nochange",name = "nochange",desc = "任务重算信息",type = ProgramConstant.LIST)
    private VehicleNoChangeDTO nochange;
}
