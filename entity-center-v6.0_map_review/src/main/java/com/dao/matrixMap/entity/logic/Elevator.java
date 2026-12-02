package com.dao.matrixMap.entity.logic;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@Program(code = "elevator",name = "elevator",desc = "电梯",type = ProgramConstant.OBJECT)
public class Elevator implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "name",name = "name",desc = "电梯名称")
    private String name;

    @Program(code = "code",name = "code",desc = "电梯code")
    private String code;

    /**
     * 电梯关联多个逻辑区的点位（key：areaCode）
     */
    @Program(code = "logicLocations",name = "logicLocations",desc = "logicLocation数组,电梯关联多个逻辑区的点位",type = ProgramConstant.MAP)
    private Map<String, LogicLocation> logicLocations;

    /**
     * 电梯内部点
     */
    @Program(code = "interiorCell",name = "interiorCell",desc = "电梯内部点",type = ProgramConstant.LIST)
    private List<String> interiorCell;

    /**
     * 电梯类型
     */
    @Program(code = "elevatorType",name = "elevatorType",desc = "电梯类型")
    private ElevatorType elevatorType = ElevatorType.Normal;

    private Map<String,Object> additional;
    /**
     * 仿真参数编码
     */
    private String simulatorParameterCode = "GLOBAL";
}