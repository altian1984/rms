package com.dao.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LockAreaDTO {
    private List<LockVehicleValueDTO> vehicles = new ArrayList<>();
    private List<LockVehicleValueDTO> taskIds = new ArrayList<>();
    private String areaCode;
    private Long lockedTimestamp = System.currentTimeMillis();
}
