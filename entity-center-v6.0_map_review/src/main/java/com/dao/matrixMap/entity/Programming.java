package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.dto.base.vda5050.ArriveStatus;
import com.dao.dto.base.vda5050.VehicleAction;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
public class Programming implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "locations",name = "locations",desc = "action数组,点位编程",type = ProgramConstant.MAP)
    Map<String, List<VehicleAction>> locations;

    @Program(code = "relations",name = "relations",desc = "action数组,路线编程",type = ProgramConstant.MAP)
    Map<String, List<VehicleAction>> relations;

    Map<String, List<VehicleAction>> arriveZone;

    Map<String, List<VehicleAction>> outZone;

    @Transient
    Map<String, Map<String,List<VehicleAction>>> operateCells;

    @Transient
    Map<String, Map<String, Map<ArriveStatus,List<VehicleAction>>>> operateRelations;
}
