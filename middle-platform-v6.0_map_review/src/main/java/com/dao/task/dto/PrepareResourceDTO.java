package com.dao.task.dto;


import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PrepareResourceDTO {

    //可用正常状态小车
    private List<String> canUseVehicles = new ArrayList<>();

    //工作中的小车
    private List<String> workingVehicles = new ArrayList<>();

    //小车状态
    private Map<String, VehicleWorkStatusDTO> vehicleStatuses = new HashMap<>();

    //储位上的载具
    private Map<String,List<String>> storageLoads = new HashMap<>();

    //点位上的载具
    private Map<String,List<String>> locationLoads = new HashMap<>();
}
