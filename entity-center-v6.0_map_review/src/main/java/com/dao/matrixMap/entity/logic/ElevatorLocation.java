package com.dao.matrixMap.entity.logic;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class ElevatorLocation implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "open",name = "open",desc = "进入电梯路线",type = ProgramConstant.LIST)
    private List<String> open;

    @Program(code = "close",name = "close",desc = "离开电梯路线",type = ProgramConstant.LIST)
    private List<String> close;


}