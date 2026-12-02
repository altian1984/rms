package com.dao.vertx;

import com.dao.common.log.RMSLogService;
import com.dao.memory.GlobalMemory;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class OldVerticleService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public void addVerticle(Integer siteId,String key,VerticleAbstractHandler verticleAbstractHandler){
        String id = Util.createId(siteId,key);
        verticleAbstractHandler.setKey(id);
//        DeploymentOptions deploymentOptions = new DeploymentOptions().setWorker(true);
//        Future<String> deployed = GlobalMemory.vertx.deployVerticle(verticleAbstractHandler, deploymentOptions);
//        deployed.onSuccess(s -> {
//            GlobalMemory.verticleMap.put(id,verticleAbstractHandler);
//            GlobalMemory.verticleDeployMap.put(id, s);
//            rmsLogService.debug(siteId,"开启[{}][{}]worker!",key,GlobalMemory.verticleDeployMap.get(id));
//        });
        //verticleAbstractHandler.setName(id);
        verticleAbstractHandler.start();
        GlobalMemory.verticleMap.put(id,verticleAbstractHandler);
        GlobalMemory.verticleDeployMap.put(id, id);
        rmsLogService.debug(siteId,"开启[{}][{}]worker!",key,GlobalMemory.verticleDeployMap.get(id));
    }

    public void removeVerticle(Integer siteId,String key){
        String id = Util.createId(siteId,key);
        String verticleId = GlobalMemory.verticleDeployMap.get(id);
        if (verticleId!= null) {
            GlobalMemory.vertx.undeploy(verticleId);
            GlobalMemory.verticleMap.remove(id);
            GlobalMemory.verticleDeployMap.remove(id);
            GlobalMemory.vertxTimeDTOMap.remove(id);
            rmsLogService.debug(siteId,"关闭[{}][{}]worker!",key,verticleId);
        }
    }

//    public boolean hasVerticle(Integer siteId,String key){
//        VerticleAbstractHandler verticleAbstractHandler = getVerticle(siteId,key);
//        return verticleAbstractHandler != null && verticleAbstractHandler.isAlive();
//    }

    public VerticleAbstractHandler getVerticle(Integer siteId,String key){
        String id = Util.createId(siteId,key);
        return GlobalMemory.verticleMap.get(id);
    }
}
