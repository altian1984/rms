package com.dao.traffic;


import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.tasklog.LogLevel;
import com.dao.traffic.log.RunningLogService;
import com.dao.translate.MessageConstant;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;


/**
 * 路径锁格服务
 *
 * @author：AlexTian
 * @date: 2020/3/29
 */
@Slf4j
@Service
public class TrafficLockCommonService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private RunningLogService runningLogService;

    public boolean validatePathActionTask(Integer siteId, String vehicleUniqueId, PathActionTask pathActionTask) {
        if (null == pathActionTask) {
            rmsLogService.error(siteId, "小车[{}]任务为Null不能执行锁格", vehicleUniqueId);
            runningLogService.saveTrafficLockRunningLog(siteId, vehicleUniqueId, LogLevel.ERROR, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_EMPTY,
                    Arrays.asList(String.valueOf(siteId)), null);
            return false;
        }
        return true;
    }

    public boolean validateOrderNodes(Integer siteId, String vehicleUniqueId, PathActionTask pathActionTask, List<OrderNode> orderNodes) {
        if (CollectionUtils.isEmpty(orderNodes)) {
            rmsLogService.error(siteId, "小车[{}]执行任务ID:[{}]的路径协议为空,任务不能执行锁格.",
                    pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
            runningLogService.saveTrafficLockRunningLog(siteId, vehicleUniqueId, LogLevel.ERROR, pathActionTask, MessageConstant.PLATFORM_TRAFFIC_LOCK_TASK_PATH_EMPTY,
                    Arrays.asList(pathActionTask.getVehicleCode(), pathActionTask.getTaskId()), null);
            return false;
        }
        return true;
    }
}
