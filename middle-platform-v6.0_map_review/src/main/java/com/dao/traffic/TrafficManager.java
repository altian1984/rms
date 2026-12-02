package com.dao.traffic;


import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 任务生命周期执行管理
 */
@Component
@Slf4j
public class TrafficManager {

    private static final String TASK_EXECUTE_QUEUE = "TRAFFIC_TASK_Vehicle";

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TrafficLockService trafficLockService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;


    public void doTaskLoop(Integer siteId) {
        Map<String, PathActionTask> pathActionTaskMap;
        if (commonSiteMemoryManager.isSystemLock()) {
            try {
                //锁定siteId的锁
                long timCost = System.currentTimeMillis();

                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

                pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

                trafficLockService.doTrafficManagement(siteId, pathActionTaskMap);
                long endTime = System.currentTimeMillis();
                if (endTime - timCost > 200) {
                    rmsLogService.trace(siteId,"锁格线程执行site"+siteId+"轮训costTime:" + (endTime - timCost));
                }
            } catch (Exception e) {
                rmsLogService.errorOnly(siteId, e, "任务锁格线程执行锁格阶段,发生错误[{}]", Util.getExceptionInfo(e));
            }
        }
    }
}
