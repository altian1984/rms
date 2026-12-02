package com.dao.task.dto;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.logic.Elevator;
import com.dao.memory.CommonSiteMemory;
import com.dao.scene.custom.entity.TargetAction;
import com.dao.traffic.PathActionTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BuildPathActionParam {

    @Program(code = "pathAction",name = "pathAction",desc = "子任务详情",type = ProgramConstant.OBJECT,required = true)
    private PathActionTask pathAction;

    @Program(code = "taskParams",name = "taskParams",desc = "任务可用参数",type = ProgramConstant.MAP)
    private Map<String,Object> taskParams;

    @Program(code = "aStarPathDTO",name = "aStarPathDTO",desc = "小车计算任务路径结果",type = ProgramConstant.OBJECT)
    private AStarPathDTO aStarPathDTO;

    @Program(code = "targetAngle",name = "targetAngle",desc = "小车最终点目标角度",type = ProgramConstant.INTEGER)
    private Integer targetAngle;

    @Program(code = "vehicleSpeed",name = "vehicleSpeed",desc = "小车速度",type = ProgramConstant.INTEGER)
    private Integer vehicleSpeed;

    @Program(code = "vehicle",name = "vehicle",desc = "小车详情",type = ProgramConstant.OBJECT)
    private VehicleInfo vehicle;

    @Program(code = "sourceMapScopeCode",name = "sourceMapScopeCode",desc = "起始地图路线code")
    private String sourceMapScopeCode;

    @Program(code = "targetMapScopeCode",name = "targetMapScopeCode",desc = "目标地图路线code")
    private String targetMapScopeCode;

    @Program(code = "targetAction",name = "targetAction",desc = "附加动作信息",type = ProgramConstant.OBJECT)
    private Map<String,Object> targetAction;

    @Program(code = "elevator",name = "elevator",desc = "电梯详情",type = ProgramConstant.OBJECT)
    private Elevator elevator;
}
