package com.dao.webhook.service;

import com.dao.alert.entity.AlertType;
import com.dao.common.ChargerStatusEnum;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.Status;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.WebHookTopic;
import com.dao.entity.device.DeviceStatus;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.init.SpringContextUtil;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.MonitorLoadDTO;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.orderpool.OrderStatusChangeDTO;
import com.dao.station.PushStationDTO;
import com.dao.sysaction.dto.EventMessageDTO;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogService;
import com.dao.traffic.estop.entity.EStopType;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.Util;
import com.dao.vertx.WebClientVerticle;
import com.dao.webhook.dto.*;
import com.dao.webhook.entity.*;
import com.dao.webhook.repository.WebHookRepository;
import com.squareup.okhttp.OkHttpClient;
import com.squareup.okhttp.Request;
import com.squareup.okhttp.RequestBody;
import com.squareup.okhttp.Response;
import io.vertx.core.buffer.Buffer;
import io.vertx.ext.web.client.HttpRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
@Slf4j
public class WebHookService {

    @Autowired
    private WebHookRepository webHookRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    public static final String Bearer = " Bearer ";

    private RMSLogService rmsLogService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private WebClientVerticle webClientVerticle;
    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    /**
     * 保存WebHook
     * @param webHook
     * @return
     */
    public WebHook saveWebHook(WebHook webHook) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(webHook.getSiteId());
        List<WebHook> webHookList=commonSiteMemory.getWebHookList();
        String userName = UserThreadLocalManager.getUserName();
        if(webHook.getId() != null){
            webHook.setUpdatedByUser(userName);
            webHook.setUpdateTime(LocalDateTime.now());
            if(CollectionUtils.isEmpty(webHookList)){
                webHookList = new ArrayList<>();
            }else{
                webHookList.removeIf(item->webHook.getId().equals(item.getId()));
            }
        }else{
            if(CollectionUtils.isEmpty(webHookList)){
                webHookList = new ArrayList<>();
            }
            webHook.setCreatedByUser(userName);
            webHook.setCreateTime(LocalDateTime.now());
        }
        WebHook saveResult = webHookRepository.save(webHook);
        webHookList.add(saveResult);
        commonSiteMemory.setWebHookList(webHookList);

        List<WebHook> allWebHook = webHookRepository.findAllBySiteId(webHook.getSiteId());

        List<MappingRelation> allRelation = new ArrayList<>();
        for (WebHook item : allWebHook){
            List<MappingRelation> MappingRelation = item.getUrlMappingRelation();
            MappingRelation.forEach(mappingRelation -> mappingRelation.setId(item.getId()));
            allRelation.addAll(MappingRelation);
        }
        this.saveRegisterTopic(allRelation, commonSiteMemory, webHook.getSiteId());
        return saveResult;
    }

    public void saveRegisterTopic(List<MappingRelation> allRelation, CommonSiteMemory commonSiteMemory, Integer siteId){
        Map<String, List<MappingRelation>> collect = allRelation.stream().collect(Collectors.groupingBy(MappingRelation::getTopic, Collectors.toList()));
        RegisterMessage registerMessage;
        for (String topic : collect.keySet()){
            registerMessage = new RegisterMessage();
            registerMessage.setSiteId(siteId);
            registerMessage.setTopic(topic);
            List<MappingRelation> mappingRelations = collect.get(topic);
            Set<BindRelation> abstractMessageList = new HashSet<>();
            BindRelation bindRelation;
            for (MappingRelation mappingRelation : mappingRelations){
                bindRelation = new BindRelation();
                bindRelation.setBindId(mappingRelation.getId());
                bindRelation.setType(MessageType.WebHookEvent);
                abstractMessageList.add(bindRelation);
            }
            registerMessage.setMappingRelation(new ArrayList<>(abstractMessageList));
            commonSiteMemory.saveRegisterTopic(topic, registerMessage);
        }
    }

    /**
     * 根据id查询
     * @param id
     * @return
     */
    public WebHook getWebHookById(String id) {
        WebHook webHook = webHookRepository.findAllById(id);
        return webHook;
    }

    /**
     * 根据id删除
     * @param ids
     */
    public void deleteAllByIds(List<String> ids,Integer siteId) {
        webHookRepository.deleteByIdIn(ids);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<WebHook> webHookList=commonSiteMemory.getWebHookList();
        if(!CollectionUtils.isEmpty(webHookList) && !CollectionUtils.isEmpty(ids)){
            webHookList.removeIf(item->ids.contains(item.getId()));
        }
    }

    /**
     * 获取所有webHook
     */
    public List<WebHook> getAllWebHook(Integer siteId) {
        return webHookRepository.findAllBySiteId(siteId);
    }

    /**
     * 获取所有webHook
     */
    public List<WebHookTopicDTO> getAllQueue() {
        List<WebHookTopic> list = new ArrayList<>();
        list.addAll(Arrays.asList(WebHookTopic.values()));
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        String nameKey = MessageConstant.PLATFORM_WEBHOOK_TOPIC_NAME;
        String descKey = MessageConstant.PLATFORM_WEBHOOK_TOPIC_DESC;
        WebHookTopicDTO webHookTopicDTO;
        List<WebHookTopicDTO> webHookTopicDTOList = new ArrayList<>();
        for (WebHookTopic webHookTopic : list){
            webHookTopicDTO = new WebHookTopicDTO();
            String translateNameKey = nameKey + webHookTopic.toString();
            String translateNameValue = i18nService.getValueFromI18nByLanguage(translateNameKey, userLanguage);
            webHookTopicDTO.setWebHookTopic(webHookTopic.toString());
            webHookTopicDTO.setName(translateNameValue);
            String translateDescKey = descKey + webHookTopic.toString();
            String translateDescValue = i18nService.getValueFromI18nByLanguage(translateDescKey, userLanguage);
            webHookTopicDTO.setDesc(translateDescValue);
            //事件消息
            if (WebHookTopic.PLATFORM_CUSTOM_EVENT_MESSAGE.equals(webHookTopic)){
                EventMessageDTO eventMessageDTO = new EventMessageDTO();
                eventMessageDTO.setLocationId("K1");
                eventMessageDTO.setVehicleCode("1");
                eventMessageDTO.setTaskId("62e0b1723081276a18555bea");
                eventMessageDTO.setStepTaskId("2");
                eventMessageDTO.setLoadCodes(Arrays.asList("235","7593"));
                Map<String, Integer> map = new HashMap<>();
                map.put("235", 0);
                map.put("7593", 180);
                eventMessageDTO.setLoadAngle(map);
                eventMessageDTO.setOrderId("MS20250402");
                eventMessageDTO.setCustomOrderCode("MS20250402");
                eventMessageDTO.setCustomTaskCode("GOODS_TO_PERSON");
                eventMessageDTO.setStationCode("16_90");
                eventMessageDTO.setEventType(EventType.CELL_EVENT);
                String payload = Util.GSON.toJson(eventMessageDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //暂停事件
            if (WebHookTopic.PLATFORM_PAUSE.equals(webHookTopic)){
                EventMessageDTO eventMessageDTO = new EventMessageDTO();
                eventMessageDTO.setLocationId("K1");
                eventMessageDTO.setVehicleCode("1");
                eventMessageDTO.setTaskId("62e0b1723081276a18555bea");
                eventMessageDTO.setLoadCodes(Arrays.asList("235","7593"));
                eventMessageDTO.setEventType(EventType.PAUSE_EVENT);
                String payload = Util.GSON.toJson(eventMessageDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //充电桩状态
            if(WebHookTopic.PLATFORM_CHARGER_STATE_CHANGE.equals(webHookTopic)){
                ChargeStatePushDTO chargeStatePushDTO = new ChargeStatePushDTO();
                chargeStatePushDTO.setChargerId(5);
                chargeStatePushDTO.setChargerStatusEnum(ChargerStatusEnum.CHARGING);
                String payload = Util.GSON.toJson(chargeStatePushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //载具流转变化
            if(WebHookTopic.PLATFORM_LOAD_CELL_CHANGE.equals(webHookTopic)){
                LoadChangePushDTO loadChangePushDTO = new LoadChangePushDTO();
                loadChangePushDTO.setTaskId("62e0b1723081276a18555bea");
                loadChangePushDTO.setLoadCode("25");
                loadChangePushDTO.setLoadType("LOAD_TYPE_LatentJackingLoadType");
                loadChangePushDTO.setSourceCode("S2_CGROUND_81");
                loadChangePushDTO.setSourceType("GROUND");
                loadChangePushDTO.setTargetCode("0");
                loadChangePushDTO.setTargetType("LATENT");
                loadChangePushDTO.setVehicleCode("2");
                loadChangePushDTO.setVehicleType("latent");
                MonitorLoadDTO monitorLoadDTO = new MonitorLoadDTO();
//                monitorLoadDTO.setId("S_1_LOAD_TYPE_LatentJackingLoadType_25");
//                monitorLoadDTO.setLoadCode("25");
//                monitorLoadDTO.setLocationId("1");
//                monitorLoadDTO.setAngle(180);
//                monitorLoadDTO.setW(100);
//                monitorLoadDTO.setH(200);
//                monitorLoadDTO.setVt("latent");
//                monitorLoadDTO.setVId("1");
//                monitorLoadDTO.setLt("LOAD_TYPE_LatentJackingLoadType");
                String payload = Util.GSON.toJson(loadChangePushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //告警中心推送
            if (WebHookTopic.PLATFORM_PROBLEM_CHANGE.equals(webHookTopic)){
                AlertMessagePushDTO alertMessagePushDTO = new AlertMessagePushDTO();
                alertMessagePushDTO.setAlertType(AlertType.VEHICLE_ALERT);
                alertMessagePushDTO.setTaskId("62e0b1723081276a18555bed");
                alertMessagePushDTO.setReportTime(LocalDateTime.now().toInstant(ZoneOffset.ofHours(8)).toEpochMilli());
                alertMessagePushDTO.setSiteId(SiteIdThreadLocalManager.getSiteId());
                alertMessagePushDTO.setVehicleCode("1");
                alertMessagePushDTO.setErrorContent("故障ID[0x3010],故障状态[0],故障数据1[0],故障数据2[1]");
                alertMessagePushDTO.setErrorCode("3010");
                alertMessagePushDTO.setErrorName("急停触发和解除");
                String payload = Util.GSON.toJson(alertMessagePushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //储位变化
            if (WebHookTopic.PLATFORM_STORE_CHANGE.equals(webHookTopic)){
                StoreChangePushDTO storeChangePushDTO = new StoreChangePushDTO();
                storeChangePushDTO.setStoreCode("Store_Group_1");
                storeChangePushDTO.setLoadCode("99");
                storeChangePushDTO.setSiteId(SiteIdThreadLocalManager.getSiteId());
                String payload = Util.GSON.toJson(storeChangePushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //车辆颜色变化
            if (WebHookTopic.PLATFORM_VEHICLE_COLOUR_CHANGE.equals(webHookTopic)){
                VehicleTaskChange vehicleTaskChange = new VehicleTaskChange();
                vehicleTaskChange.setVehicleType("latent");
                vehicleTaskChange.setTaskId("62e0b1723081276a18555bed");
                vehicleTaskChange.setVehicleStatus(VehicleStatus.Working);
                vehicleTaskChange.setVehicleCode("1");
                ArrayList<Container> containerList = new ArrayList();
                Container container = new Container();
                container.setContainerType("latent");
                container.setLoadCode("25");
                container.setIndex(0);
                container.setLoadType("LOAD_TYPE_LatentJackingLoadType");
                container.setLoadUniqueId("XXXA-12-AX");
                container.setLoadAngle(0);
                containerList.add(container);
                vehicleTaskChange.setContainers(containerList);
                List<String> groupNames = new ArrayList<>();
                groupNames.add("vehicleGroup-A");
                vehicleTaskChange.setResourceGroupNames(groupNames);
                String payload = Util.GSON.toJson(vehicleTaskChange);
                webHookTopicDTO.setPayload(payload);
            }
            //车辆实时监控
            if (WebHookTopic.PLATFORM_VEHICLE_REALTIME_INFO.equals(webHookTopic)){
                VehicleInfoChange vehicleInfoChange = new VehicleInfoChange();
                vehicleInfoChange.setX(1000);
                vehicleInfoChange.setY(2000);
                vehicleInfoChange.setVehicleType("latent");
                vehicleInfoChange.setBrand("MUSHINY");
                vehicleInfoChange.setDirection(0);
                vehicleInfoChange.setVehicleCode("1");
                vehicleInfoChange.setCurrentCellId(50);
                vehicleInfoChange.setCurrentLocationId("50");
                String payload = Util.GSON.toJson(vehicleInfoChange);
                webHookTopicDTO.setPayload(payload);
            }
            //任务变化
            if (WebHookTopic.PLATFORM_TASK_STATUS_CHANGE.equals(webHookTopic)){
                TaskStatePushDTO taskStatePushDTO = new TaskStatePushDTO();
                taskStatePushDTO.setTaskStatus(TaskStatus.Executing);
                List<Integer> targetCells = new ArrayList<>();
                targetCells.add(100);
                targetCells.add(89);
                //taskStatePushDTO.setTargetCell(targetCells);
                taskStatePushDTO.setTaskId("62e0b1723081276a18555bed");
                taskStatePushDTO.setVehicleCode("1");
                taskStatePushDTO.setCustomOrderCode("EMPTY_RUN");
                taskStatePushDTO.setCustomCode("EMPTY_RUN");
                String payload = Util.GSON.toJson(taskStatePushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //车辆故障
            if (WebHookTopic.PLATFORM_VEHICLE_ERROR_REPORT.equals(webHookTopic)){
                VehicleErrorPushDTO vehicleErrorPushDTO = new VehicleErrorPushDTO();
                vehicleErrorPushDTO.setSiteId(SiteIdThreadLocalManager.getSiteId());
                vehicleErrorPushDTO.setErrorName("Error in straight line");
                vehicleErrorPushDTO.setErrorCode("2005");
                vehicleErrorPushDTO.setErrorContent("Error in straight line");
                vehicleErrorPushDTO.setVehicleCode("1");
                vehicleErrorPushDTO.setErrorTime(LocalDateTime.now().toInstant(ZoneOffset.ofHours(8)).toEpochMilli());
                String payload = Util.GSON.toJson(vehicleErrorPushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //车辆电池
            if (WebHookTopic.PLATFORM_VEHICLE_POWER_INFO.equals(webHookTopic)){
                VehicleBatteryPushDTO vehicleBatteryPushDTO = new VehicleBatteryPushDTO();
                vehicleBatteryPushDTO.setBattery(99);
                vehicleBatteryPushDTO.setVoltage((float) 51.3);
                vehicleBatteryPushDTO.setVehicleCode("1");
                vehicleBatteryPushDTO.setSiteId(SiteIdThreadLocalManager.getSiteId());
                String payload = Util.GSON.toJson(vehicleBatteryPushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //分区急停
            if (WebHookTopic.PLATFORM_PARTITION_ESTOP.equals(webHookTopic)){
                EStopPushDTO eStopPushDTO = new EStopPushDTO();
                eStopPushDTO.setActivated(false);
                eStopPushDTO.setCode("Site1Logic2");
                eStopPushDTO.setGroup("Group-A");
                eStopPushDTO.setMapId("62df9baa8927e67441c69151");
                eStopPushDTO.setName("EStop-1");
                eStopPushDTO.setAreaCode("1");
                eStopPushDTO.setEstopType(EStopType.Area);
                eStopPushDTO.setSiteId(SiteIdThreadLocalManager.getSiteId());
                String payload = Util.GSON.toJson(eStopPushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //任务详情变化
            if (WebHookTopic.PLATFORM_TASK_DETAIL.equals(webHookTopic)){
                TaskDetailPushDTO taskDetailPushDTO = new TaskDetailPushDTO();
                taskDetailPushDTO.setTaskId("62df9baa8927e67441c69151");
                taskDetailPushDTO.setCustomName("carry_task");
                taskDetailPushDTO.setLoads(Arrays.asList("24"));
                taskDetailPushDTO.setTaskStatus(TaskStatus.Executing);
                taskDetailPushDTO.setCustomOrderCode("xxxxx");
                taskDetailPushDTO.setCreatedByUser("xxx");
                taskDetailPushDTO.setCreateTime(LocalDateTime.now().plusSeconds(-60));
                taskDetailPushDTO.setLoadType("LOAD_TYPE_LatentJackingLoadType");
                taskDetailPushDTO.setCurrentVehicleCode("1");
                taskDetailPushDTO.setVehicleType("latent");
                taskDetailPushDTO.setUpdatedByUser("xxx");
                taskDetailPushDTO.setUpdateTime(LocalDateTime.now().plusSeconds(-10));
                List<SubTaskPushDTO> subTaskList = new ArrayList<>();
                SubTaskPushDTO subTaskPushDTO = new SubTaskPushDTO();
                subTaskPushDTO.setLoad(Arrays.asList("1"));
                subTaskPushDTO.setSubTaskName("carryToStore");
                subTaskPushDTO.setSubTaskUpdateTime(LocalDateTime.now().plusSeconds(-10));
                subTaskPushDTO.setStorage(Arrays.asList("33"));
                subTaskPushDTO.setTargetCell("33");
                subTaskPushDTO.setSubTaskStatus(TaskStatus.Executing);
                subTaskList.add(subTaskPushDTO);
                taskDetailPushDTO.setSubTaskList(subTaskList);
                String payload = Util.GSON.toJson(taskDetailPushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            //小车急停按钮变化
            if (WebHookTopic.PLATFORM_VEHICLE_SCRAM.equals(webHookTopic)){
                VehicleScramStatus vehicleScramStatus = new VehicleScramStatus();
                vehicleScramStatus.setVehicleType("latent");
                vehicleScramStatus.setVehicleCode("1");
                vehicleScramStatus.setVehicleScram("1");
                String payload = Util.GSON.toJson(vehicleScramStatus);
                webHookTopicDTO.setPayload(payload);
            }
            //自定义消息
//            if (WebHookTopic.PLATFORM_CUSTOM_MESSAGE.equals(webHookTopic)){
//                CustomMessage customMessage = new CustomMessage();
//                customMessage.setName("custom message");
//                customMessage.setBody("custom message");
//                String payload = Util.GSON.toJson(customMessage);
//                webHookTopicDTO.setPayload(payload);
//            }
            if (WebHookTopic.PLATFORM_ORDER_STATUS_CHANGE.equals(webHookTopic)){
                OrderStatusChangeDTO taskStatePushDTO = new OrderStatusChangeDTO();
                taskStatePushDTO.setOrderStatus(TaskStatus.Executing.toString());
                taskStatePushDTO.setSiteId(1);
                taskStatePushDTO.setOrderId("62df9baa8927e67441c69151");
                taskStatePushDTO.setCustomOrderCode("TO20240812");
                taskStatePushDTO.setLoadCode("1");
                taskStatePushDTO.setStationCode("1_90");
                String payload = Util.GSON.toJson(taskStatePushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            if (WebHookTopic.PLATFORM_STATION_STATUS_CHANGE.equals(webHookTopic)){
                PushStationDTO pushStationDTO = new PushStationDTO();
                pushStationDTO.setStationCode("1_90");
                pushStationDTO.setStatus(Status.STOP);
                pushStationDTO.setId("62df9baa8927e67441c69151");
                pushStationDTO.setAngle(90);
                pushStationDTO.setStopLocationId("1");
                pushStationDTO.setMaxVehicle(10);
                pushStationDTO.setTaskQuantity(1);
                String payload = Util.GSON.toJson(pushStationDTO);
                webHookTopicDTO.setPayload(payload);
            }
            if (WebHookTopic.PLATFORM_DEVICE_STATUS_CHANGE.equals(webHookTopic)){
                DeviceMessagePushDTO pushDTO = new DeviceMessagePushDTO();
                pushDTO.setDeviceId("S_1_roller");
                pushDTO.setDeviceStatus(DeviceStatus.NORMAL);
                pushDTO.setStatusMap(null);
                pushDTO.setReportTime(System.currentTimeMillis());
                String payload = Util.GSON.toJson(pushDTO);
                webHookTopicDTO.setPayload(payload);
            }
            webHookTopicDTOList.add(webHookTopicDTO);
        }

        Map<String,WebHookInterface> webHookInterfaceMap = SpringContextUtil.getApplicationContext().getBeansOfType(WebHookInterface.class);
        if(!CollectionUtils.isEmpty(webHookInterfaceMap)){
            for(WebHookInterface webHookInterface : webHookInterfaceMap.values()){
                try {
                    List<WebHookTopicDTO> webHookTopicDTOS = webHookInterface.getQueues();
                    webHookTopicDTOList.addAll(webHookTopicDTOS);
                }catch (Exception e){
                    rmsLogService.error(null,"获取web队列异常:{}",Util.getExceptionInfo(e));
                }
            }
        }
        return webHookTopicDTOList;
    }

    public static Object replace(Object o,String expression){
        Map<String,Object> l = new HashMap<>();
        if(expression.startsWith("[")){
            if(o instanceof List){
                List<Object> list = (List<Object>)o;
                String key = null;
                for(int i = 1;i < expression.length();i++){
                    String next = expression.substring(i,i+1);
                    if(next.startsWith("]")){
                        key = expression.substring(1,i);
                        break;
                    }
                }
                if(key != null){
                    if(key.equals("?")){
                        //查询整个数组
                        return list;
                    }else{
                        String[] indexs = key.split(",");
                        List<Object> result = new ArrayList<>();
                        for(String index : indexs){
                            Integer i = Integer.parseInt(index);
                            if(i < list.size()){
                                result.add(list.get(i));
                            }
                        }
                        return result;
                    }
                }else{
                    return o;
                }
            }else{
                return null;
            }
        }else if(expression.startsWith(".")){
            if(o instanceof Map){
                Map<String,Object> map = (Map<String,Object>)o;
                String key = null;
                for(int i = 1;i < expression.length();i++){
                    String next = expression.substring(i,i+1);
                    if(next.startsWith("[") || next.startsWith(">")
                            || next.startsWith("<") || next.startsWith("=")
                            || next.startsWith(".") || next.startsWith(";")){
                        key = expression.substring(1,i);
                        break;
                    }
                }
                return map.get(key);
            }else{
                return o;
            }
        }else{
            return o;
        }
    }

    public static void main(String[] args) {

//        Object msg = "{\n" +
//                "    \"vehicleCode\": \"2\",\n" +
//                "    \"taskId\": \"6585221bd1404970aa13925d\",\n" +
//                "    \"taskStatus\": \"Executing\"\n" +
//                "}";
//        String expression = "a = 2;msg.vehicleCode == a";
//        expression = expression.trim();
//        ScriptEngineManager scriptEngineManager = new ScriptEngineManager();
//        ScriptEngine engine = scriptEngineManager.getEngineByName("JavaScript");
//        List<Object> r = new ArrayList<>();
//
//        int start = 0;
//
//
//        String result
//        int msgIndex = expression.indexOf("msg");
//        while (msgIndex != -1){
//
//            int expressionIndex = msgIndex+3;
//            Object o = msg;
//            while (expressionIndex < expression.length()){
//                String paramKey = expression.substring(expressionIndex);
//                if(paramKey.startsWith("[")){
//                    if(o instanceof List){
//                        List<Object> list = (List<Object>)o;
//                        int keyIndex = 0;
//                        String key = null;
//                        for(int i = 1;i < paramKey.length();i++){
//                            String next = paramKey.substring(i,i+1);
//                            if(next.startsWith("]")){
//                                key = paramKey.substring(1,i);
//                                keyIndex = i;
//                                break;
//                            }
//                        }
//                        if(key != null){
//                            expressionIndex = expressionIndex + keyIndex;
//                            if(key.equals("?")){
//                                //查询整个数组
//                                o = list;
//                            }else{
//                                String[] indexs = key.split(",");
//                                List<Object> result = new ArrayList<>();
//                                for(String index : indexs){
//                                    Integer i = Integer.parseInt(index);
//                                    if(i < list.size()){
//                                        result.add(list.get(i));
//                                    }
//                                }
//                                o = result;
//                            }
//                        }else{
//                            return;
//                        }
//                    }else{
//                        return;
//                    }
//                }else if(expression.startsWith(".")){
//                    if(o instanceof Map){
//                        Map<String,Object> map = (Map<String,Object>)o;
//                        String key = null;
//                        for(int i = 1;i < expression.length();i++){
//                            String next = expression.substring(i,i+1);
//                            if(next.startsWith("[") || next.startsWith(">")
//                                    || next.startsWith("<") || next.startsWith("=")
//                                    || next.startsWith(".") || next.startsWith(";")){
//                                key = expression.substring(1,i);
//                                break;
//                            }
//                        }
//                        return map.get(key);
//                    }else{
//                        result = expression.substring();
//                    }
//                }else{
//                    ms=ms+1;
//                }
//            }
//
//            String nextMsg = expression.substring(msgIndex+3);
//            int nextMsgIndex = nextMsg.indexOf("msg");
//            if(nextMsgIndex == -1){
//                msgIndex = -1;
//            }else{
//                msgIndex = msgIndex+3+nextMsgIndex;
//            }
//
//        }
//
//
//        while(expression.contains("msg")){
//            boolean isArray = false;
//            int m =  expression.indexOf("msg");
//            if(m != -1){
//                m += 3;
//                int paramIndex = m;
//                for(int i = m;i < expression.length();i++){
//                    String next = expression.substring(i-1,i);
//                    if(next.startsWith(" ") || next.startsWith(">") || next.startsWith("<") || next.startsWith("=") || next.startsWith(".contains") || next.startsWith(".equals") || next.startsWith(";")){
//                        paramIndex = i-1;
//                        break;
//                    }
//                }
//                String paramKey = expression.substring(m,paramIndex);
//
//                if(!StringUtils.isEmpty(paramKey)){
//                    if(paramKey.startsWith("[")){
//                        String key = null;
//                        for(int i = 1;i < paramKey.length();i++){
//                            String next = paramKey.substring(i,i+1);
//                            if(next.startsWith("]")){
//                                key = paramKey.substring(0,i);
//                                break;
//                            }
//                        }
//                        if(key != null){
//                            if(key.equals("?")){
//                                //查询整个数组
//                            }else{
//                                String[] indexs = key.split(",");
//                                for(String index : indexs){
//
//                                }
//                            }
//                        }else{
//                            return;
//                        }
//                    }else{
//                        return;
//                    }
//                }
//
//                if(!StringUtils.isEmpty(paramKey)){
//                    expression = expression.replace(paramKey,"null");
//                }
//            }
//
//
//            int index = expression.indexOf("@");
//            if(index != -1){
//                int paramIndex = index;
//                for(int i = index+1;i < expression.length();i++){
//                    String next = expression.substring(i-1,i);
//                    if(next.startsWith(" ") || next.startsWith(">") || next.startsWith("<") || next.startsWith("=") || next.startsWith(".equals") || next.startsWith(";")){
//                        paramIndex = i-1;
//                        break;
//                    }
//                }
//                String paramKey = expression.substring(index,paramIndex);
//                if(!StringUtils.isEmpty(paramKey)){
//                    expression = expression.replace(paramKey,"null");
//                }
//            }
//        }
//        Object result = engine.eval(expression);
//        if(result instanceof Boolean){
//            return result;
//        }else{
//            return true;
//        }
    }

    /**
     * 推送信息到mqWebhook到绑定地址
     */
    public List<String> sendWebHookMessage(Integer siteId, WebHook webHook, String message, String topic, String taskId, String vehicleCode, String vehicleType, String adapterType){
        if(null == webHook) return null;
        Map<String, String> headers = webHook.getHeaders();
        String token = headers.get("token");
        String url = webHook.getUrl();
        List<String> urlList = new ArrayList<>();
        String baseUrl = webHook.getUrl();
        List<MappingRelation> urlMappingRelation = webHook.getUrlMappingRelation();
        for (MappingRelation mappingRelation : urlMappingRelation){
            if (topic.equals(mappingRelation.getTopic())){
                url = baseUrl + mappingRelation.getAddress();
                urlList.add(url);
            }
        }

        if(CollectionUtils.isEmpty(urlList)) return null;
        List<String> results = new ArrayList<>();
        for (String sendUrl : urlList){
            try {
                String result = sendMessage(siteId,taskId,vehicleCode,vehicleType,adapterType,topic,sendUrl,token,webHook,message,0);
                results.add(result);
            }catch (Exception e){
                results.add(Util.getExceptionInfo(e));
            }
        }
        return results;
    }

    public String sendMessage(Integer siteId,String taskId,String vehicleCode,String vehicleType,String vehicleModel,String topic,String sendUrl,String token,WebHook webHook,String message,int i){
        rmsLogService.debug(siteId,"准备发送对方http请求，地址[{}],内容[{}]",sendUrl,message);
        HttpRequest<Buffer> httpRequest = webClientVerticle.client().postAbs(sendUrl)
                .timeout(webHook.getTimeOut()*1000);
        if(token != null){
            httpRequest.bearerTokenAuthentication(token);
        }
        if(!CollectionUtils.isEmpty(webHook.getHeaders())){
            for (Map.Entry<String, String> entry : webHook.getHeaders().entrySet()) {
                if (!entry.getKey().equals("token")){
                    httpRequest.putHeader(entry.getKey(), entry.getValue());
                }
            }
        }
        httpRequest.putHeader("Content-Type","application/json");
        AtomicReference<String> resultMessage = new AtomicReference<>();
        httpRequest.sendBuffer(Buffer.buffer(message)).onSuccess(res->{
            GlobalMemory.vertx.executeBlocking(f->{
                Object result = res.body().toJson();
                resultMessage.set(Util.GSON.toJson(result));
                rmsLogService.debug(siteId,"对方地址[{}]返回请求的信息体[{}]",sendUrl,result);
                //记录到任务日志中
                String descKey = MessageConstant.PLATFORM_WEBHOOK_TOPIC_NAME;
                taskLogService.formatTaskLog(LogType.SYSTEM, taskId, vehicleCode,
                        vehicleType,vehicleModel,null,null,siteId,
                        topic,descKey+topic,null,
                        UserThreadLocalManager.getUserName(),"webHook请求地址[{}],请求内容[{}],返回内容[{}]",null,null, LogLevel.INFO,sendUrl,message,result);
            },false);

        }).onFailure(res->{
            GlobalMemory.vertx.executeBlocking(f->{
                rmsLogService.debug(siteId,"请求地址[{}]失败:{}",sendUrl,Util.getExceptionInfo(res));
                String descKey = MessageConstant.PLATFORM_WEBHOOK_TOPIC_NAME;
                taskLogService.formatTaskLog(LogType.SYSTEM, taskId, vehicleCode,
                        vehicleType,vehicleModel,null,null,siteId,
                        topic,descKey+topic,null,
                        UserThreadLocalManager.getUserName(),"webHook请求地址[{}],请求内容[{}],请求失败,失败信息[{}]",null,null, LogLevel.INFO,sendUrl,message,Util.getExceptionInfo(res));
                if(i + 1 < webHook.getTryCount()){
                    webClientVerticle.getVertx().setTimer(500L,h->{
                        sendMessage(siteId, taskId, vehicleCode, vehicleType,vehicleModel, topic, sendUrl, token, webHook, message, i+1);
                    });
                }else{
                    resultMessage.set(Util.getExceptionInfo(res));
                }
            },false);
        });
        return resultMessage.get();
    }


                    /**
                     * 推送信息到mqWebhook到绑定地址
                     */
    public List<String> sendMQWebHookMessage(Integer siteId, WebHook webHook, String message, String topic, String taskId, String vehicleCode, String vehicleType, String vehicleModel){
        if(null == webHook) return null;
        Map<String, String> headers = webHook.getHeaders();
        String token = headers.get("token");
        String url = webHook.getUrl();
        List<String> urlList = new ArrayList<>();
        String baseUrl = webHook.getUrl();
        List<MappingRelation> urlMappingRelation = webHook.getUrlMappingRelation();
        for (MappingRelation mappingRelation : urlMappingRelation){
            if (topic.equals(mappingRelation.getTopic())){
                url = baseUrl + mappingRelation.getAddress();
                urlList.add(url);
            }
        }

        if(CollectionUtils.isEmpty(urlList)) return null;
        List<String> responseEntities = new ArrayList<>();
        WebHookResponseDTO webHookResponseDTO;
        for (String sendUrl : urlList){
            int retryCount = webHook.getTryCount(); // 设置重试次数
            int currentRetry = 0;
            while (currentRetry < retryCount) {
                currentRetry++;
                rmsLogService.debug(siteId, "推送MQ[{}]发送请求，url:[{}], message:[{}]", topic, sendUrl, message);
                try {
                    OkHttpClient client = new OkHttpClient();
                    client.setConnectTimeout(webHook.getTimeOut(), TimeUnit.SECONDS);
                    client.setReadTimeout(webHook.getTimeOut(), TimeUnit.SECONDS);
                    com.squareup.okhttp.MediaType mediaType = com.squareup.okhttp.MediaType.parse("application/json");
                    RequestBody requestBody = RequestBody.create(mediaType, message);
                    Request.Builder builder = new Request.Builder()
                            .url(sendUrl)
                            .addHeader("Authorization", Bearer + token)
                            .post(requestBody);
                    for (Map.Entry<String, String> entry : headers.entrySet()) {
                        if (!entry.getKey().equals("token")){
                            builder.addHeader(entry.getKey(), entry.getValue());
                        }
                    }
                    Request request = builder.build();
                    Response response = null;
                    String responseBody = null;
                    rmsLogService.debug(siteId,"准备发送对方http请求，地址[{}],内容[{}]",url,message);
                    response = client.newCall(request).execute();
                    responseBody = response.body().string();
                    responseEntities.add(responseBody);
                    rmsLogService.debug(siteId,"对方地址[{}]返回请求的信息体[{}]",url,responseBody);
                    //记录到任务日志中
                    String descKey = MessageConstant.PLATFORM_WEBHOOK_TOPIC_NAME;
                    taskLogService.formatTaskLog(LogType.WEBHOOK, taskId, vehicleCode,
                            vehicleType,vehicleModel,null,null,siteId,
                            topic,descKey+topic,null,
                            UserThreadLocalManager.getUserName(),"webHook请求地址[{}],请求内容[{}],返回内容[{}]",null,null, LogLevel.INFO,url,message,responseBody);
                    break; // 请求成功，退出重试循环
                }catch(Exception e){
                    rmsLogService.error(siteId, "推送MQ[{}],url:[{}],失败[{}]", topic, url,Util.getExceptionInfo(e));
                    responseEntities.add(e.getMessage());
                    //记录到任务日志中
                    String descKey = MessageConstant.PLATFORM_WEBHOOK_TOPIC_NAME;
                    taskLogService.formatTaskLog(LogType.WEBHOOK, taskId, vehicleCode,
                            vehicleType,vehicleModel,null,null,siteId,
                            topic,descKey+topic,null,
                            UserThreadLocalManager.getUserName(),"webHook请求地址[{}],请求内容[{}],请求失败,失败信息[{}]",null,null, LogLevel.INFO,url,message,Util.getExceptionInfo(e));
                    if (currentRetry < retryCount) {
                        // 休眠一段时间后进行重试
                        try {
                            Thread.sleep(500); // 休眠500毫秒
                        } catch (InterruptedException ex) {
                            throw new RuntimeException(ex);
                        }
                    }
                }
            }
        }
        return responseEntities;
    }

    /**
     * webHook示例测试
     * @param siteId
     * @param testWebHooKDTO
     */
    public List<String> testWebHook(Integer siteId, TestWebHooKDTO testWebHooKDTO) {
        WebHook webHook = new WebHook();
        webHook.setUrl(testWebHooKDTO.getUrl());
        webHook.setHeaders(testWebHooKDTO.getHeaders());
        webHook.setTimeOut(5);
        webHook.setTryCount(1);
        List<MappingRelation> mappingRelations = new ArrayList<>();
        mappingRelations.add(testWebHooKDTO.getUrlMappingRelation());
        webHook.setUrlMappingRelation(mappingRelations);
        MappingRelation urlMappingRelation = testWebHooKDTO.getUrlMappingRelation();
        WebHookTopicDTO webHookTopicDTO = testWebHooKDTO.getWebHookTopicDTO();
//        List<MappingRelation> urlMappingRelation = webHook.getUrlMappingRelation();
//        Map<String, List<MappingRelation>> collect = urlMappingRelation.stream().collect(Collectors.groupingBy(MappingRelation::getTopic, Collectors.toList()));
//        List<WebHookResponseDTO> responseList = new ArrayList<>();
//        if (!CollectionUtils.isEmpty(collect)){
//            for (String topic : collect.keySet()){
//                List<WebHookResponseDTO> responseEntities = this.sendMQWebHookMessage(siteId, webHook, webHookTopicDTO.getPayload(), topic);
//                responseList.addAll(responseEntities);
//            }
//        }
        List<String> responseEntities = this.sendWebHookMessage(siteId, webHook, webHookTopicDTO.getPayload(), urlMappingRelation.getTopic(), null, null,null,null);
        return responseEntities;
    }
}
