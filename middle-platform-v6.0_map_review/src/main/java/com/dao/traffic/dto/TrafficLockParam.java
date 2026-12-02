package com.dao.traffic.dto;

import com.dao.common.lock.LockStoreCellValue;
import com.dao.common.lock.TemporaryLockCellValue;
import com.dao.entity.lock.LockCell;
import com.dao.traffic.area.entity.LArea;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class TrafficLockParam {
    int noChangeTimeout = 5000;
    int vehicleNochangeLockTimeout = 120000;
    int maxLockDistance = 6000;
    boolean activeLockEdge = true;
    int eStopDistance = 500;
    Map<String, LockNextConflictDTO> lockNextConflictVehicleMap;
    Map<String, TemporaryLockCellValue> tempLockLocationIds;
    Map<String, LockCell> targetLockedLocations;
    Map<String, LockStoreCellValue> storeLocationLockeMap;
    List<LArea> lAreaList;
    boolean activeGiveWayLock = false;
    Map<String, String> eStopLocationIdMap;
    Integer vehicleWidthOffset = 0;
    boolean driveAway = false;
    String checkConflictWithCircle = "Skip";
    boolean changeTaskWaitLock = false;
    boolean canReExecuteInTunnel = false;
    boolean canReExecute = false;

}
