package com.dao.traffic;

import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.traffic.dto.TrafficLockParam;

import java.util.Map;

public interface TrafficLockInter {

    void unlockNode(PathActionTask pathActionTask, int orderNodesSize, TrafficLockParam trafficLockParam, CommonSiteMemory commonSiteMemory);

    boolean lockNodes(PathActionTask pathActionTask, VehicleInfo vehicleInfo, int orderNodesSize, TrafficLockParam trafficLockParam,
              Map<String, PathActionTask> pathActionTaskMap, CommonSiteMemory commonSiteMemory);

    boolean reExecuteTaskForLogin(Integer siteId, String vehicleUniqueId, String taskId);
}
