package com.dao.metrics;


import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.PassToken;
import com.dao.memory.*;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.util.AssertUtils;
import com.dao.util.NullSafeConcurrentMap;
import com.dao.util.ReplaceUtil;
import com.dao.util.Util;
import jdk.nashorn.internal.ir.debug.ObjectSizeCalculator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/**
 * 监控查询
 */
@RestController
@Slf4j
@RequestMapping("/dao/metrics")
public class MetricsController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MetricsRepository metricsRepository;


    @PassToken
    @GetMapping("/getAllMetrics")
    public ResponseEntity getAllMetrics() {
        return new ResponseEntity<>(metricsRepository.findAll(),HttpStatus.OK);
    }

    @PassToken
    @GetMapping("/getCurrentMetrics")
    public ResponseEntity getCurrentMetrics() {
        return new ResponseEntity<>(GlobalMemory.metricsTimeMap,HttpStatus.OK);
    }

    @PassToken
    @GetMapping("/recordMetrics")
    public void recordMetrics(@RequestParam Integer time) {
        long recordTime = time*60*1000;
        GlobalMemory.recordMetricsMin = time;
        GlobalMemory.recordMetricsTime = System.currentTimeMillis()+recordTime;
    }

    @PassToken
    @GetMapping("/getMetricsStatus")
    public ResponseEntity getMetricsStatus() {
        Map<String,Object> map = new HashMap<>();
        String state = "finish";
        if(System.currentTimeMillis() <= GlobalMemory.recordMetricsTime){
            state = "recording";
        }
        map.put("state",state);
        map.put("recordFinishTime",GlobalMemory.recordMetricsTime);
        return new ResponseEntity<>(map,HttpStatus.OK);
    }

    @PassToken
    @GetMapping("/reset")
    public void reset() {
        GlobalMemory.metricsTimeMap = new NullSafeConcurrentMap<>();
    }
}