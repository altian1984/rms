package com.dao.task.dto;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.vehicle.VehicleInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MapScopeParam {

    @Program(code = "vehicle",name = "vehicle",desc = "小车详情",type = ProgramConstant.OBJECT)
    private VehicleInfo vehicle;
    @Program(code = "areaCode",name = "areaCode",desc = "地图逻辑区")
    private String areaCode;
}
