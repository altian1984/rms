package com.dao.vertx;

import com.dao.common.log.RMSLogService;
import com.dao.memory.GlobalMemory;
import com.dao.util.Util;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Future;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Iterator;

@Slf4j
@Service
public class VerticleService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public void addVerticle(Integer siteId,String key,VerticleAbstractHandler verticleAbstractHandler){
        String id = Util.createId(siteId,key);
        verticleAbstractHandler.setKey(key);
        verticleAbstractHandler.setNeedSchedule(false);
        DeploymentOptions deploymentOptions = new DeploymentOptions().setWorker(true).setWorkerPoolName("dao");
        Future<String> deployed = GlobalMemory.vertx.deployVerticle(verticleAbstractHandler, deploymentOptions);
        deployed.onSuccess(s -> {
            GlobalMemory.verticleMap.put(id,verticleAbstractHandler);
            GlobalMemory.verticleDeployMap.put(id, s);
            rmsLogService.debug(siteId,"开启[{}][{}]worker!",key,GlobalMemory.verticleDeployMap.get(id));
        });
        GlobalMemory.vertx.setPeriodic(verticleAbstractHandler.getDelayTime(),f->{
            String time = String.valueOf(System.currentTimeMillis());
            //rmsLogService.debug(null,"[{}]-[{}]开始推送消息:{}",f,id,time);
            try {
                GlobalMemory.vertx.eventBus().send(id,time);
            }catch (Exception e){
                //rmsLogService.error(null,"[{}]-[{}]推送消息异常:{}",f,id,Util.getExceptionInfo(e));
            }

            //rmsLogService.debug(null,"[{}]-[{}]完成推送消息:{}",f,id,time);
        });
//        verticleAbstractHandler.setName(id);
//        verticleAbstractHandler.start();
//        GlobalMemory.verticleMap.put(id,verticleAbstractHandler);
//        GlobalMemory.verticleDeployMap.put(id, id);
       // rmsLogService.debug(siteId,"开启[{}][{}]worker!",key,GlobalMemory.verticleDeployMap.get(id));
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

    public void removeVerticle(Integer siteId){
        String id = Util.createId(siteId);
        try {
            Iterator<String> iterator = GlobalMemory.verticleDeployMap.keySet().iterator();
            while (iterator.hasNext()){
                String key = iterator.next();
                if(key != null && key.startsWith(id)){
                    String verticleId = GlobalMemory.verticleDeployMap.get(key);
                    if (verticleId!= null) {
                        GlobalMemory.vertx.undeploy(verticleId);
                        GlobalMemory.verticleMap.remove(key);
                        GlobalMemory.vertxTimeDTOMap.remove(key);
                        iterator.remove();
                        rmsLogService.debug(siteId,"关闭[{}][{}]worker!",key,verticleId);
                    }
                }
            }
        }catch (Exception e){
            rmsLogService.error(siteId,"关闭worker失败{}!",Util.getExceptionInfo(e));
        }

    }

    public boolean hasVerticle(Integer siteId,String key){
        VerticleAbstractHandler verticleAbstractHandler = getVerticle(siteId,key);
        return verticleAbstractHandler != null;
    }

    public VerticleAbstractHandler getVerticle(Integer siteId,String key){
        String id = Util.createId(siteId,key);
        return GlobalMemory.verticleMap.get(id);
    }
}
