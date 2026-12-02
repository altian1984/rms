package com.dao.vertx;

import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.metrics.MetricsTime;
import com.dao.sfe4j.util.DynamicLogger;
import com.dao.simulator.service.SimulatorConfigService;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.event.Level;
import org.springframework.util.CollectionUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

@Slf4j
public class VerticleAbstractHandler extends AbstractVerticle{

    private long periodTimerId;

    private long delayTime = 500;

    private Integer siteId;

    private String key;

    private boolean isRunning = false;

    private boolean needSpeed = false;

    private boolean isStart = true;

    private boolean needSchedule = true;

    private long lastTime = 0;

    private long executeTime = 0;

    private int count = 0;

    private long maxIntervalTime = 0;

    private List<Runnable> tasks;

    private CommonSiteMemoryManager commonSiteMemoryManager;

    //private RMSLogService logService = new RMSLogService();

    public void setPeriodTimerId(long periodTimerId){
        this.periodTimerId = periodTimerId;
    }

    public long getPeriodTimerId(){
        return periodTimerId;
    }

    public void setDelayTime(long delayTime){
        this.delayTime = delayTime;
    }

    public long getDelayTime(){
        return delayTime;
    }

    public void setSiteId(Integer siteId){
        this.siteId = siteId;
    }

    public Integer getSiteId(){
        return siteId;
    }

    public void setTasks(List<Runnable> tasks){
        this.tasks = tasks;
    }

    public List<Runnable> getTasks(){
        return tasks;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public void setNeedSchedule(boolean needSchedule){
        this.needSchedule = needSchedule;
    }

    public VerticleAbstractHandler(Integer siteId, long delayTime, Runnable... tasks){
        this.siteId = siteId;
        this.delayTime = delayTime;
        if(tasks != null){
            this.tasks = new ArrayList<>();
            this.tasks.addAll(Arrays.asList(tasks));
        }
        commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        //logService.setLog(log);
    }
    public VerticleAbstractHandler(Integer siteId,long delayTime,boolean needSpeed,Runnable... tasks){
        this.siteId = siteId;
        this.delayTime = delayTime;
        this.needSpeed = needSpeed;
        if(tasks != null){
            this.tasks = new ArrayList<>();
            this.tasks.addAll(Arrays.asList(tasks));
        }
        commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        //logService.setLog(log);
    }

    public VerticleAbstractHandler(Integer siteId, boolean needSchedule, long delayTime, Runnable... tasks){
        this.siteId = siteId;
        this.delayTime = delayTime;
        this.needSchedule = needSchedule;
        if(tasks != null){
            this.tasks = new ArrayList<>();
            this.tasks.addAll(Arrays.asList(tasks));
        }
        commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);

        //logService.setLog(log);
    }

//    @Override
//    public void run() {
//        while (true) {
//            if(lastTime != 0){
//                DynamicLogger.debug(Util.getAsyncSitePath(null,log.getName(), Level.DEBUG,null,null,null),"线程["+tasks.get(0).getClass().getName()+","+key+"],定时时间["+getDelayTime()+"],间隔时间["+(System.currentTimeMillis()-lastTime)+"]");
//            }
//            execute();
//            lastTime = System.currentTimeMillis();
//            try {
//                sleep(getDelayTime());
//            }catch (Exception e){
//                e.printStackTrace();
//            }
//        }
//    }

    @Override
    public void start() {
        try {
            super.start();
            isStart = true;
            if(needSchedule){
                scheduleTask();
            }else{
                executeBlock();
            }
        }catch (Exception e){
            DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(), Level.ERROR,null,null,null),"线程["+tasks.get(0).getClass().getName()+","+key+"]异常:"+Util.getExceptionInfo(e));
        }

    }

    @Override
    public void stop() throws Exception {
        super.stop();
        isStart = false;
    }

    public void executeBlock(){
        String id = Util.createId(siteId,key);
        this.vertx.eventBus().localConsumer(id, message -> {
            //DynamicLogger.debug(Util.getAsyncSitePath(null,log.getName(), Level.DEBUG,null,null,null),"线程["+tasks.get(0).getClass().getName()+","+key+"],定时时间["+getDelayTime()+"],上次执行时间["+executeTime+"],收到内容["+message.body()+"]");
            long currentTime = System.currentTimeMillis();
            Object body = message.body();
            if(body != null){
                long time = Long.parseLong(String.valueOf(body));
                if(currentTime - time > 200){
                    return;
                }
            }

            long delay = delayTime;
            if(delay == 0){
                delay = 10;
            }
            long intervalTime = currentTime - lastTime;
            if(intervalTime < delay){
                return;
            }
            count += 1;
            if(lastTime > 0 && currentTime <= GlobalMemory.recordMetricsTime){
                String timeKey = Util.createId(siteId,key,"interval","time");
                MetricsTime metricsTime = GlobalMemory.metricsTimeMap.get(timeKey);
                if(metricsTime == null){
                    metricsTime = new MetricsTime(timeKey, currentTime, count, getDelayTime(), intervalTime, getDelayTime(), new HashMap<>());
                    metricsTime.setId(timeKey+"_"+metricsTime.getTime());
                    metricsTime.setSiteId(siteId);
                }else{
                    metricsTime.setTime(currentTime);
                    if(intervalTime > maxIntervalTime){
                        maxIntervalTime = intervalTime;
                        metricsTime.setMax(maxIntervalTime);
                        metricsTime.setClockTime(currentTime);
                    }
                }
                GlobalMemory.metricsTimeMap.put(timeKey,metricsTime);
            }
            execute();
        });
    }

    public void scheduleTask(){
//        long time = getDelayTime()-executeTime;
//        if(time <= 0){
//            time = 1;
//        }
        this.vertx.setTimer(getDelayTime(),id->{

            this.vertx.executeBlocking(promise->{
                try {
                    setPeriodTimerId(id);
                    execute();
                    lastTime = System.currentTimeMillis();
                }catch (Exception e){
                    DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(), Level.ERROR,null,null,null),"线程["+tasks.get(0).getClass().getName()+","+key+"]异常:"+Util.getExceptionInfo(e));
                }finally {
                    promise.complete();
                }
            },false,res->{
                if(isStart){
                    scheduleTask();
                }
            });
        });
    }


    /**
     * 需要执行的业务代码
     */
    public void execute(){
        long time = System.currentTimeMillis();
        if(needSpeed){
            try {
                int speedValue = 1;
                Object simulatorConfigService = SpringUtil.getBean(Constant.SIMULATOR_HANDLER + Constant.CONFIG);
                if (simulatorConfigService != null){
                    speedValue = ((SimulatorConfigService)simulatorConfigService).getSpeedValue(siteId);
                }
                long sleepTime = getDelayTime();
                sleepTime = sleepTime / speedValue;
                setDelayTime(sleepTime);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (!isRunning) {
            try {
                isRunning = true;
                CommonSiteMemoryManager commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
                if(commonSiteMemoryManager != null && commonSiteMemoryManager.isSystemLock()){
                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(getSiteId());
                    if(!commonSiteMemory.isDisabled()){
                        if(!CollectionUtils.isEmpty(tasks)){
                            for(Runnable runnable : tasks){
                                Util.executeTime(siteId,key,runnable);
                            }
                        }
                    }
                }
            }catch (Exception e){
                e.printStackTrace();
            }finally {
                isRunning = false;
            }
        }
        try {
            executeTime = System.currentTimeMillis()-time;
        }catch (Exception e){
            e.printStackTrace();
        }
    }
}
