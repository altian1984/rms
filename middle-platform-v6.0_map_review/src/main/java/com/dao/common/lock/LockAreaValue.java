package com.dao.common.lock;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 *
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LockAreaValue {
    private List<String> vehicleUniqueIds = new ArrayList<>();
    private Map<String,String> taskVehicleUniqueIds = new HashMap<>();
    private String areaCode;
    private Long lockedTimestamp = System.currentTimeMillis();
}
