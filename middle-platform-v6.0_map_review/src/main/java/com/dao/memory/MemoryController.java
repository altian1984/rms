package com.dao.memory;


import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.PassToken;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.util.AssertUtils;
import com.dao.util.ReentrantLockUtil;
import com.dao.util.ReplaceUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.openjdk.jol.info.GraphLayout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.reflect.Field;
import java.util.*;

/**
 * 内存查询
 */
@RestController
@Slf4j
@RequestMapping("/dao/memory")
public class MemoryController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 获取site内存
     * @return
     */
    @GetMapping("/getSiteMemory")
    public ResponseEntity getSiteMemory(@RequestParam(required = false) String key) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(key == null){
            return new ResponseEntity<>(commonSiteMemory,HttpStatus.OK);
        }else{
            return new ResponseEntity<>(ReplaceUtil.getObjectValue(commonSiteMemory,key),HttpStatus.OK);
        }
    }

    /**
     * 获取内存大小
     * @return
     */
    @GetMapping("/getMemoryCount")
    public ResponseEntity<Map<String,String>> getMemoryCount(@RequestParam String memoryType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        Map<String,String> map = new HashMap<>();
        Field[] fields = null;
        switch (memoryType) {
            case "Global":
                fields = GlobalMemory.class.getDeclaredFields();
                break;
            case "Site":
                fields = CommonSiteMemory.class.getDeclaredFields();
                break;
            case "Map":
                fields = MapMemory.class.getDeclaredFields();
                break;
            case "Common":
                fields = CommonSiteMemoryManager.class.getDeclaredFields();
        }
        if(fields != null){
            for(Field field : fields){
                try {
                    //String s = Util.GSON.toJson(o);

                    Object o = null;
                    if(memoryType.equals("Site")){
                        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                        o = ReplaceUtil.getObjectValue(commonSiteMemory,field.getName());
                    }else if(memoryType.equals("Common")){
                        o = ReplaceUtil.getObjectValue(commonSiteMemoryManager,field.getName());
                    }else{
                        o = field.get("");
                    }
                    long size = 0;
                    if(o != null){
                        size = GraphLayout.parseInstance(o).totalSize();
                    }
                    double count = size/1024;
                    count = Math.round(count * 1000) / 1000.0;
                    if(count >= 1024){
                        count = count/1024;
                        count = Math.round(count * 1000) / 1000.0;
                        map.put(field.getName(),count+"MB");
                    }else{
                        map.put(field.getName(),count+"KB");
                    }
                } catch (Exception e) {
                    rmsLogService.error(null, Util.getExceptionInfo(e));
                }
            }
        }
        return new ResponseEntity<>(map,HttpStatus.OK);
    }

    /**
     * 获取内存大小
     * @return
     */
    @PassToken
    @GetMapping("/getAllMemoryCount")
    public ResponseEntity<Map<String,Map<String,String>>> getAllMemoryCount() {

        Map<String,Map<String,String>> results = new HashMap<>();

        Map<String,String> global = getMemoryCount("Global").getBody();
        results.put("Global",global);

        Map<String,String> map = getMemoryCount("Map").getBody();
        results.put("Map",map);

        Map<String,String> common = getMemoryCount("Common").getBody();
        results.put("Common",common);

        for(Integer siteId : commonSiteMemoryManager.getSiteIds()){
            Map<String,String> site = new HashMap<>();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Field[] fields = CommonSiteMemory.class.getDeclaredFields();
            if(fields != null){
                for(Field field : fields){
                    try {
                        //String s = Util.GSON.toJson(o);
                        Object o = ReplaceUtil.getObjectValue(commonSiteMemory,field.getName());
                        long size = 0;
                        if(o != null){
                            size = GraphLayout.parseInstance().totalSize();
                        }

                        double count = size/1024;
                        count = Math.round(count * 1000) / 1000.0;
                        if(count >= 1024){
                            count = count/1024;
                            count = Math.round(count * 1000) / 1000.0;
                            site.put(field.getName(),count+"MB");
                        }else{
                            site.put(field.getName(),count+"KB");
                        }
                    } catch (Exception e) {
                        rmsLogService.error(null, Util.getExceptionInfo(e));
                    }
                }
            }
            results.put("site"+siteId,site);
        }

        try {
            MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
            MemoryUsage heapMemoryUsage = memoryMXBean.getHeapMemoryUsage();
            MemoryUsage nonHeapMemoryUsage = memoryMXBean.getNonHeapMemoryUsage();

            Map<String,String> heapMemory = new HashMap<>();
            heapMemory.put("Max",getSize(heapMemoryUsage.getMax()));
            heapMemory.put("Used",getSize(heapMemoryUsage.getUsed()));
            heapMemory.put("Committed",getSize(heapMemoryUsage.getCommitted()));
            results.put("heapMemory",heapMemory);

            Map<String,String> noHeapMemory = new HashMap<>();
            noHeapMemory.put("Max",getSize(nonHeapMemoryUsage.getMax()));
            noHeapMemory.put("Used",getSize(nonHeapMemoryUsage.getUsed()));
            noHeapMemory.put("Committed",getSize(nonHeapMemoryUsage.getCommitted()));
            results.put("noHeapMemory",noHeapMemory);
        }catch (Exception e){
            rmsLogService.error(null,"获取内存异常:{}",Util.getExceptionInfo(e));
        }




        return new ResponseEntity<>(results,HttpStatus.OK);
    }

    public static void main(String[] args) {
        CommonSiteMemory commonSiteMemory = new CommonSiteMemory(1);
        commonSiteMemory.getCustomTaskMap().put("1",new CustomTask());
        Field[] fields = commonSiteMemory.getClass().getDeclaredFields();
        for(Field field : fields){
            try {
                field.setAccessible(true);
                //String s = Util.GSON.toJson(o);
                long size = GraphLayout.parseInstance(ReplaceUtil.getObjectValue(commonSiteMemory,field.getName())).totalSize();
                double count = size/1024;
                count = Math.round(count * 1000) / 1000.0;
                if(count >= 1024){
                    count = count/1024;
                    count = Math.round(count * 1000) / 1000.0;
                    System.out.println(field.getName()+":"+count+"MB");
                }else{
                    System.out.println(field.getName()+":"+count+"KB");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        long size = 1024*1024;

        double count = size/1024;
        count = Math.round(count * 1000) / 1000.0;
        if(count >= 1024){
            count = count/1024;
            count = Math.round(count * 1000) / 1000.0;
            System.out.println(count+"mb");
        }else{
            System.out.println(count+"kb");
        }
    }

    /**
     * 获取通用内存
     * @return
     */
    @GetMapping("/getCommonMemory")
    public ResponseEntity getCommonMemory(@RequestParam(required = false) String key) {
        if(key != null){
            return new ResponseEntity<>(ReplaceUtil.getObjectValue(commonSiteMemoryManager,key),HttpStatus.OK);
        }
        return new ResponseEntity<>(commonSiteMemoryManager,HttpStatus.OK);
    }

    /**
     * 获取全局内存
     * @return
     */
    @PassToken
    @GetMapping("/getGlobalMemory")
    public ResponseEntity getGlobalMemory(@RequestParam(required = false) String key) {
        Map<String,Object> map = new HashMap<>();
        Field[] fields = GlobalMemory.class.getDeclaredFields();
        for(Field field : fields){
            try {
                if(key != null && key.equals(field.getName()) && (key.equals("verticleDeployMap") || key.equals("logPaths") || key.equals("vertxTimeDTOMap"))){
                    return new ResponseEntity<>(field.get(""),HttpStatus.OK);
                }
                if(!field.getName().contains("log")
                        && !field.getName().contains("Pool")
                        && !field.getName().contains("vert")
                        && !field.getName().contains("deviceAdapterMap")
                        && !field.getName().contains("metricRegistry")
                        && !field.getName().contains("scheduledReporter")
                        && !field.getName().contains("tfLockSysMap")
                        && !field.getName().contains("geometric")
                        && !field.getName().contains("bean")){
                    if(key != null && key.equals(field.getName())){
                        return new ResponseEntity<>(field.get(""),HttpStatus.OK);
                    }else{
                        Object o = field.get("");
                        //String s = Util.GSON.toJson(o);
                        map.put(field.getName(),o);
                    }
                }

            } catch (Exception e) {
                rmsLogService.error(null, Util.getExceptionInfo(e));
            }
        }
        return new ResponseEntity<>(map,HttpStatus.OK);
    }

    /**
     * 获取地图内存
     * @return
     */
    @GetMapping("/getMapMemory")
    public ResponseEntity getMapMemory(@RequestParam(required = false) String key) {
        Map<String,Object> map = new HashMap<>();
        Field[] fields = MapMemory.class.getDeclaredFields();
        for(Field field : fields){
            try {
                if(!field.getName().contains("log") && !field.getName().contains("Pool")){
                    if(key != null && key.equals(field.getName())){
                        return new ResponseEntity<>(field.get(""),HttpStatus.OK);
                    }
                    Object o = field.get("");
                    //String s = Util.GSON.toJson(o);
                    map.put(field.getName(),o);
                }
            } catch (Exception e) {
                rmsLogService.error(null, Util.getExceptionInfo(e));
            }
        }
        return new ResponseEntity<>(map,HttpStatus.OK);
    }

    @GetMapping("/getSystemLock")
    public ResponseEntity getSystemLock() {
        Map<String,Object> map = new HashMap<>();
        map.put("ReentrantLock", ReentrantLockUtil.getReentrantLockMap().keySet());
        map.put("ReentrantLockThread", ReentrantLockUtil.getReentrantLockThreadMap());
        return new ResponseEntity<>(map,HttpStatus.OK);
    }

    /**
     * 获取线程
     * @return
     */
    @PassToken
    @GetMapping("/getThread")
    public ThreadDTO getThread(){
        ThreadGroup currentGroup = Thread.currentThread().getThreadGroup();
        int noThreads = currentGroup.activeCount();
        Thread[] lstThreads = new Thread[noThreads];
        currentGroup.enumerate(lstThreads);
        ThreadDTO threadDTO = new ThreadDTO();
        threadDTO.setSize(lstThreads.length);
        Map<String,String> s = new HashMap<>();
        for (int i = 0; i < noThreads; i++)
            s.put(lstThreads[i].getName(),lstThreads[i].getState().toString());
        threadDTO.setThreads(s);
        return threadDTO;
    }

    public String getSize(long size){
        double count = size/1024;
        count = Math.round(count * 1000) / 1000.0;
        String result = null;
        if(count >= 1024){
            count = count/1024;
            count = Math.round(count * 1000) / 1000.0;
            result = count+"MB";
        }else{
            result = count+"KB";
        }
        return result;
    }
}