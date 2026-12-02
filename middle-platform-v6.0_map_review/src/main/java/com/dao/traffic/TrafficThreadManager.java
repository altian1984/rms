package com.dao.traffic;

import com.dao.vertx.VerticleAbstractHandler;
import com.dao.vertx.VerticleService;
import com.dao.webhook.service.WebHookPushService;
import com.dao.alert.AlertCenterService;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.ThreadType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class TrafficThreadManager {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TrafficManager taskManager;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TrafficTaskService trafficTaskService;

    @Autowired
    private AlertCenterService alertCenterService;

    @Autowired
    private WebHookPushService webHookPushService;

    @Autowired
    private VerticleService verticleService;

    public void startTaskLoop(Integer siteId) {
        if (siteId == null) {
            return;
        }

        if(!verticleService.hasVerticle(siteId,ThreadType.LOCK.toString())){
            VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,5,()->taskManager.doTaskLoop(siteId));
            verticleService.addVerticle(siteId,ThreadType.LOCK.toString(),verticleAbstractHandler);
        }
        if(!verticleService.hasVerticle(siteId,ThreadType.VEHICLE_UI.toString())){
            VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,100,()->trafficTaskService.sendVehicleUiMessage(siteId));
            verticleService.addVerticle(siteId,ThreadType.VEHICLE_UI.toString(),verticleAbstractHandler);
        }
        if(!verticleService.hasVerticle(siteId,ThreadType.ALERTCENTER_PUSH.toString())){
            VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,1000,()->alertCenterService.broadCastWarningInfo(siteId));
            verticleService.addVerticle(siteId,ThreadType.ALERTCENTER_PUSH.toString(),verticleAbstractHandler);
        }
        if(!verticleService.hasVerticle(siteId,ThreadType.WEBHOOK_VEHICLE_PUSH.toString())){
            VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,300,()->webHookPushService.judgeVehicleInfoIsChangedAndPush(siteId));
            verticleService.addVerticle(siteId,ThreadType.WEBHOOK_VEHICLE_PUSH.toString(),verticleAbstractHandler);
        }
    }

}
