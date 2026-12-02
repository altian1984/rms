package com.dao.matrixMap.entity;

import com.dao.dto.base.vda5050.ArriveStatus;
import com.dao.dto.base.vda5050.VehicleAction;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ProgrammingAction {

    private List<VehicleAction> normalActions;//add/delete/params

    private Map<String, VehicleAction> updateActions;

    private Map<ArriveStatus,Integer> loadAngle;//载具位姿
}
