package com.dao.resource.service;

import com.dao.common.topic.DaoPubMonitorTopic;
import com.dao.entity.load.Load;
import com.dao.load.LoadService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.message.MessagePub;
import com.dao.resource.entity.CustomTaskTrigger;
import com.dao.resource.repository.CustomTaskTriggerRepository;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.simulator.service.SimulatorConfigService;
import com.dao.task.entity.VehicleTask;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import jdk.nashorn.api.scripting.ScriptObjectMirror;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

@Data
@Slf4j
@Service
public class CustomTriggerFunctionService {


    public Integer siteId;

    public String triggerId;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private LoadService loadService;

    @Autowired
    private CustomTaskTriggerRepository customTaskTriggerRepository;

    @Autowired
    private MessagePub messagePub;

    public void deleteLoadByLocationId(String locationId) {

        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<Load> loads = siteMemory.getAllLoadByLocationId(locationId);
        if (!CollectionUtils.isEmpty(loads)) {
            List<String> list = loads.stream().map(Load::getId).collect(Collectors.toList());
            LoadService loadService = SpringUtil.getBean(LoadService.class);
            loadService.deleteLoad(list, siteId);
        }
    }

    public void deleteLoadById(String loadId) {
        if (!StringUtils.isEmpty(loadId)) {
            List<String> list = Arrays.asList(loadId);
            LoadService loadService = SpringUtil.getBean(LoadService.class);
            loadService.deleteLoad(list, siteId);
        }
    }

    public Load getLoadByLocationId(String locationId) {
        Load load = null;
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<Load> loads = siteMemory.getAllLoadByLocationId(locationId);
        if (!CollectionUtils.isEmpty(loads)) {
            load = loads.get(0);
        }
        return load;
    }

    public Map<String, Object> getTriggerMemory() {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Object> map = siteMemory.getCustomTriggerMemory(triggerId);
        return map == null ? new HashMap<>() : map;
    }


    public void saveTriggerMemory(String key, Object value) {

        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Object> map = siteMemory.getCustomTriggerMemory(triggerId);
        if (CollectionUtils.isEmpty(map)) {
            map = new NullSafeConcurrentMap<>();
        }
        map.put(key, value);
        siteMemory.saveCustomTriggerMemory(triggerId, map);
    }

    public void removeTriggerMemory(String key) {

        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Object> map = siteMemory.getCustomTriggerMemory(triggerId);
        if (!CollectionUtils.isEmpty(map)) {
            map.remove(key);
        }
    }

    public void sendLoadMessage(String loadId,String loadCode,String locationId,Integer downTime,Integer time,Integer intvalTime){
        Map<String,Object> message = new HashMap<>();
        message.put("siteId",siteId);
        message.put("loadId",loadId);
        message.put("loadCode",loadCode);
        message.put("locationId",locationId);
        message.put("time",time);
        message.put("intvalTime",intvalTime);
        if(downTime != null && time != null){
            message.put("downTime",(time-downTime)/1000);
        }else{
            message.put("downTime",0);
        }
        messagePub.sendString(Util.GSON.toJson(message), DaoPubMonitorTopic.LOAD_TRIGGER_TIME + Util.getMonitorPrefix(siteId));
    }

    public String runCustomTask(String taskCode, Map<String, Object> obj) {
        CustomTaskDTO customTaskDTO = new CustomTaskDTO();
        customTaskDTO.setSiteId(siteId);
        customTaskDTO.setCode(taskCode);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        CustomTaskTrigger customTaskTrigger = siteMemory.getCustomTaskTriggerById(triggerId);

        customTaskDTO.setCreateCode(customTaskTrigger.getOperator());
        customTaskDTO.setCreateLink(customTaskTrigger.getTaskLink());
        customTaskDTO.setTriggerId(customTaskTrigger.getId());
        Map<String,Object> params = new HashMap<>();
        for(Map.Entry<String,Object> entry : obj.entrySet()){
            params.put(entry.getKey(),convertToJavaIntArray(entry.getValue()));
        }
        customTaskDTO.setParams(params);
        CustomTaskService customTaskService = SpringUtil.getBean(CustomTaskService.class);
        try {
            VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
            Integer finishedCount = customTaskTrigger.getFinishedCount();
            Integer roundTaskCount = customTaskTrigger.getRoundTaskCount();
            if (!siteMemory.getIsWarmUp()) {
                finishedCount += 1;
                roundTaskCount += 1;
            }
            customTaskTrigger.setFinishedCount(finishedCount);
            customTaskTrigger.setRoundTaskCount(roundTaskCount);
            customTaskTrigger.setLastSendTime(System.currentTimeMillis());
            siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
            customTaskTriggerRepository.save(customTaskTrigger);
            return vehicleTask.getTaskId();
        } catch (Exception e) {

        }
        return null;
    }

    private Object convertToJavaIntArray(Object jsArray) {
        if (!(jsArray instanceof ScriptObjectMirror)) {
            return jsArray;
        }
        ScriptObjectMirror som = (ScriptObjectMirror) jsArray;
        try {
            int length = ((Number) som.get("length")).intValue(); // 获取JS数组长度
            List<Object> arr = new ArrayList<>();
            for (int i = 0; i < length; i++) {
                arr.add(som.get(String.valueOf(i))); // 遍历获取元素并转换
            }
            return arr;
        }catch (Exception e){
            e.printStackTrace();
        }
        return jsArray;
    }

    public Integer getSimulatorSpeed() {
        Integer speedValue = null;
        Object simulatorConfigService = SpringUtil.getBean(Constant.SIMULATOR_HANDLER + Constant.CONFIG);
        if (simulatorConfigService != null) {
            speedValue = ((SimulatorConfigService) simulatorConfigService).getSpeedValue(siteId);
        } else {
            speedValue = 1;
        }
        return speedValue;
    }

    public String greet(String name) {
        return "Hello, " + name + "!";
    }


}
