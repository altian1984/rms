package com.dao.metrics;


import com.dao.memory.GlobalMemory;
import com.dao.template.service.FormTemplateService;
import com.dao.util.Util;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MetricsMessage {

    private FormTemplateService formTemplateService;

    private MetricsRepository metricsRepository;

    public boolean debugJson;
    private boolean hasSeriesData;

    public MetricsMessage() {
        this.debugJson = false;
    }

    public boolean hasSeriesData() {
        return this.hasSeriesData;
    }

    public void resetRequest() {
        this.hasSeriesData = false;
    }

    public void saveTime(String name, long clockTime, Integer count, double min, double max, double mean, Map<String,Object> others){
        this.hasSeriesData = true;
        MetricsTime metricsTime = new MetricsTime(name, clockTime, count, min, max, mean, others);
        String id = name+"_"+metricsTime.getTime();
        metricsTime.setId(id);
        Integer siteId = Util.regexSiteId(name);
        metricsTime.setSiteId(siteId);
        GlobalMemory.metricsTimeMap.put(name,metricsTime);
    }

    public void build(FormTemplateService formTemplateService,MetricsRepository metricsRepository){
        this.formTemplateService = formTemplateService;
        this.metricsRepository = metricsRepository;
    }

    public void sendRequest(){
        //性能监控15s记录一次数据库
//        if(System.currentTimeMillis()-GlobalMemory.lastRecordMetricsTime >= 15000){
//            if(!CollectionUtils.isEmpty(GlobalMemory.metricsTimeMap)){
//                List<MetricsTime> message = new ArrayList<>(GlobalMemory.metricsTimeMap.values());
//                GlobalMemory.vertx.executeBlocking(f->{
//                    metricsRepository.saveAll(message);
//                },false);
//            }
//        }
    }
}
