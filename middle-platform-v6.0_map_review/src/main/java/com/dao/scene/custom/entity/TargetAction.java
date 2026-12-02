package com.dao.scene.custom.entity;


import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.resource.entity.AppointResource;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class TargetAction {

    //目标资源 点/资源组/货架
    @Program(code = "target",name = "target",desc = "任务节点目标资源",type = ProgramConstant.MAP)
    private Map<String,AppointResource> target;

    private Boolean loadIsFull;

    //任务起始点动作
    @Program(code = "firstActions",name = "firstActions",desc = "action数组,任务起始点动作",type = ProgramConstant.LIST)
    private List<VehicleAction> firstActions;

    //任务起始点下一个点动作
    @Program(code = "afterFirstActions",name = "afterFirstActions",desc = "action数组,任务起始点下一个点动作",type = ProgramConstant.LIST)
    private List<VehicleAction> afterFirstActions;

    //任务最后一个点动作
    @Program(code = "lastActions",name = "lastActions",desc = "action数组,任务最后一个点动作",type = ProgramConstant.LIST)
    private List<VehicleAction> lastActions;

    //任务最后一个点前一个点动作
    @Program(code = "beforeLastActions",name = "beforeLastActions",desc = "action数组,任务最后一个点前一个点动作",type = ProgramConstant.LIST)
    private List<VehicleAction> beforeLastActions;
}
