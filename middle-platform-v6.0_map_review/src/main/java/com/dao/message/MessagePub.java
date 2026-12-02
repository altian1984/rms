package com.dao.message;


import com.dao.entity.model.VehicleModel;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.template.service.FormTemplateService;
import com.dao.webhook.service.WebHookPushService;
import com.dao.alert.AlertCenterService;
import com.dao.common.MQConstant;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.DaoPubMonitorTopic;
import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleStatusStatisticsDTO;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vertx.STOMPoverWebsocket;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

/**
 * @author：wangrifeng
 * @date: 2020/4/20
 */
@Slf4j
@Component
public class MessagePub {


    @Autowired
    private STOMPoverWebsocket stomPoverWebsocket;


    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;


    @Autowired
    private AlertCenterService alertCenterService;

    @LazyInjectOnce
    private WebHookPushService webHookPushService;

    @LazyInjectOnce
    private FormTemplateService formTemplateService;

    private static Map<String,MessageDTO> needAck  = new NullSafeConcurrentMap<>();

    private static Map<Integer,VehicleStatusStatisticsDTO> vehicleStatusMap  = new NullSafeConcurrentMap<>();

    private static final int sendTime = 15000;

    private static Map<Integer,Integer> errorAlertNum = new NullSafeConcurrentMap<>();

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public void sendMessage(VehicleBaseDTO baseDTO, String routeKey){
        sendString(Util.GSON.toJson(baseDTO),routeKey);
    }

    public void sendUiMessage(Integer siteId){
        if(!commonSiteMemoryManager.isSystemLock()){
            return;
        }
        boolean sendUiLog = formTemplateService.getParamValue(siteId, "All", "sendUiLog", false);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Vehicle> vehicleMap = commonSiteMemory.getVehicleMap();
        if(vehicleMap != null){
            List<MonitorVehicleDTO> monitorVehicleDTOS = new ArrayList<>();
            Iterator iter = vehicleMap.keySet().iterator();
            while (iter.hasNext()) {
                String id = (String)iter.next();
                Vehicle vehicle = vehicleMap.get(id);
                if(vehicle.getSiteId() == null || !vehicle.getSiteId().equals(siteId)){
                    continue;
                }
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicle.getVehicleCode(),vehicle.getVehicleModel());
                VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicle.getVehicleType());
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicle.getVehicleCode(),vehicle.getVehicleModel());
                if(vehicleInfo != null && vehicleWorkStatusDTO != null && vehicleModel != null && vehicleType != null){
                    MonitorVehicleDTO monitorVehicleDTO = new MonitorVehicleDTO();
                    monitorVehicleDTO.setRId(vehicleInfo.getId());
                    monitorVehicleDTO.setLcd(vehicleInfo.getCurrentLocationId());
                    monitorVehicleDTO.setX(vehicleInfo.getX());
                    monitorVehicleDTO.setY(vehicleInfo.getY());
                    monitorVehicleDTO.setNx(vehicleInfo.getNx());
                    monitorVehicleDTO.setNy(vehicleInfo.getNy());
                    monitorVehicleDTO.setRD(vehicleInfo.getDirection());
                    monitorVehicleDTO.setNRd(vehicleInfo.getNaviDirection());
                    monitorVehicleDTO.setR(vehicle.getVehicleCode());
                    monitorVehicleDTO.setA(vehicleInfo.getAreaCode());
                    //monitorVehicleDTO.setMp(vehicleInfo.getCurrentMapId());
                    monitorVehicleDTO.setM(vehicle.getMaintain());
                    monitorVehicleDTO.setB(vehicleInfo.getBattery());
                    monitorVehicleDTO.setRT(vehicleType.getCode());
                    monitorVehicleDTO.setCs(vehicleModel.getCoordinateSystemType());
//                    monitorVehicleDTO.setIc3(vehicleType.getVehicleModel().getIcon3D());
//                    if(vehicleType.getVehicleModel().getIcon() != null){
//                        monitorVehicleDTO.setIc(vehicleType.getVehicleModel().getIcon());
//                    }else{
//                        monitorVehicleDTO.setIc("latent");
//                    }
                    monitorVehicleDTO.setAP(vehicleInfo.getActionProgressMap());
                    monitorVehicleDTO.setMt(vehicle.getVehicleModel());
                    monitorVehicleDTO.setStatus(vehicleWorkStatusDTO.getVehicleStatus(),vehicleWorkStatusDTO.getOnlineStatus());
                    monitorVehicleDTO.setHp(!vehicleInfo.getIsEmpty());
                    //monitorVehicleDTO.setSf();
                    monitorVehicleDTO.setError(vehicleWorkStatusDTO.getAlertItemLevel());
                    monitorVehicleDTO.setL(vehicleInfo.getContainers());
                    monitorVehicleDTO.setT(vehicleWorkStatusDTO.getIsHighTemperature());
                    monitorVehicleDTO.setSp(vehicleInfo.getSpeed());
//                    if(vehicle.getAutoChooseVehicle() != null){
//                        monitorVehicleDTO.setMly(vehicle.getAutoChooseVehicle());
//                    }else{
//                        monitorVehicleDTO.setMly(true);
//                    }
                    monitorVehicleDTO.setTime(Util.getTimeString());
                     if(vehicle.getAutoCharge() != null){
                        monitorVehicleDTO.setAc(vehicle.getAutoCharge());
                    }else{
                        monitorVehicleDTO.setAc(true);
                    }
                    monitorVehicleDTOS.add(monitorVehicleDTO);
                }
            }
            if (CollectionUtils.isNotEmpty(monitorVehicleDTOS)) {
                stomPoverWebsocket.sendToTopic("ui_monitor_vehicle." + Util.getMonitorPrefix(siteId),Util.GSON.toJson(monitorVehicleDTOS));
                if(sendUiLog){
                    rmsLogService.trace(siteId, "发送小车实时消息：{}", Util.GSON.toJson(monitorVehicleDTOS));
                }
                //rmsLogService.debug(siteId, "发送小车实时消息：{}", Util.GSON.toJson(monitorVehicleDTOS));
//                rmsLogService.trace(siteId,"发送UI小车消息monitorVehicleDTO总条数:{}", monitorVehicleDTOS.size());
            }
        }

    }

//    /**
//     * 推送当前site所有小车状态统计 消息到前端
//     * @param siteId
//     */
//    public void sendVehicleStatusUiMessage(Integer siteId){
//        if(!commonSiteMemoryManager.isSystemLock()){
//            return;
//        }
//        VehicleStatusStatisticsDTO newStatistic = vehicleService.getVehicleStatusStatistics(siteId);
//        VehicleStatusStatisticsDTO oldStatistic = vehicleStatusMap.get(siteId);
//        //如果当前统计的所有小车状态发生变化则进行推送
//        if (newStatistic!=null) {
//            boolean isPush = false;
//            if(oldStatistic == null){
//                isPush = true;
//            }else{
//                if(newStatistic.getStandbySize()!= oldStatistic.getStandbySize() ||
//                    newStatistic.getChargingSize()!= oldStatistic.getChargingSize() ||
//                    newStatistic.getIdleSize()!= oldStatistic.getIdleSize() ||
//                    newStatistic.getUnReadySize()!= oldStatistic.getUnReadySize() ||
//                    newStatistic.getUnUseSize()!= oldStatistic.getUnUseSize() ||
//                    newStatistic.getWorkingSize()!= oldStatistic.getWorkingSize() ){
//                    isPush = true;
//                }
//            }
//            if(isPush){
//                stomPoverWebsocket.sendToTopic("ui_monitor_vehicle_status." + Util.getMonitorPrefix(siteId),Util.GSON.toJson(newStatistic));
//                vehicleStatusMap.put(siteId,newStatistic);
//            }
//        }
//    }

    /**
     * 推送当前site所有告警数量
     * @param siteId
     */
    public void sendVehicleStatusUiMessage(Integer siteId){
        if(!commonSiteMemoryManager.isSystemLock()){
            return;
        }
        int errorNum = alertCenterService.getErrorAlertCenterCount(siteId);
        Integer oldErrorNum = errorAlertNum.get(siteId);
        boolean isPush;
        if(oldErrorNum == null){
            isPush = true;
        }else{
            //如果当前统计的所有小车状态发生变化则进行推送
            isPush = errorNum != oldErrorNum;
        }
        if(isPush){
            stomPoverWebsocket.sendToTopic(DaoPubMonitorTopic.MONITOR_ERROR_ALERT_CENTER + Util.getMonitorPrefix(siteId),Util.GSON.toJson(errorNum));
            errorAlertNum.put(siteId,errorNum);
        }
    }

    public void sendOneVehicle(VehicleInfo vehicleInfo){
        Integer siteId = vehicleInfo.getSiteId();
        String vehicleCode = vehicleInfo.getVehicleCode();
        String vehicleModelCode = vehicleInfo.getVehicleModel();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode,vehicleModelCode);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleModelCode);
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        if(vehicleWorkStatusDTO == null || vehicleWorkStatusDTO.getVehicleStatus()==null || vehicleType == null || vehicleModel == null){
            return;
        }
        List<MonitorVehicleDTO> monitorVehicleDTOS = new ArrayList<>();
        MonitorVehicleDTO monitorVehicleDTO = new MonitorVehicleDTO();
        monitorVehicleDTO.setRId(vehicleInfo.getId());
        monitorVehicleDTO.setLcd(vehicleInfo.getCurrentLocationId());
        monitorVehicleDTO.setX(vehicleInfo.getX());
        monitorVehicleDTO.setY(vehicleInfo.getY());
        monitorVehicleDTO.setNx(vehicleInfo.getNx());
        monitorVehicleDTO.setNy(vehicleInfo.getNy());
        monitorVehicleDTO.setRD(vehicleInfo.getDirection());
        monitorVehicleDTO.setNRd(vehicleInfo.getNaviDirection());
        monitorVehicleDTO.setR(vehicle.getVehicleCode());
        monitorVehicleDTO.setA(vehicleInfo.getAreaCode());
        //monitorVehicleDTO.setMp(vehicleInfo.getCurrentMapId());
        monitorVehicleDTO.setM(vehicle.getMaintain());
        monitorVehicleDTO.setB(vehicleInfo.getBattery());
        monitorVehicleDTO.setRT(vehicleType.getCode());
//        if(vehicleType.getVehicleModel().getIcon() != null){
//            monitorVehicleDTO.setIc(vehicleType.getVehicleModel().getIcon());
//        }else{
//            monitorVehicleDTO.setIc("latent");
//        }

        monitorVehicleDTO.setCs(vehicleModel.getCoordinateSystemType());
//        monitorVehicleDTO.setIc3(vehicleType.getVehicleModel().getIcon3D());
        monitorVehicleDTO.setAP(vehicleInfo.getActionProgressMap());
        monitorVehicleDTO.setMt(vehicle.getVehicleModel());
        monitorVehicleDTO.setStatus(vehicleWorkStatusDTO.getVehicleStatus(),vehicleWorkStatusDTO.getOnlineStatus());
        monitorVehicleDTO.setHp(!vehicleInfo.getIsEmpty());
        //monitorVehicleDTO.setSf();
        monitorVehicleDTO.setError(vehicleWorkStatusDTO.getAlertItemLevel());
        monitorVehicleDTO.setL(vehicleInfo.getContainers());
        monitorVehicleDTO.setT(vehicleWorkStatusDTO.getIsHighTemperature());
//                    if(vehicle.getAutoChooseVehicle() != null){
//                        monitorVehicleDTO.setMly(vehicle.getAutoChooseVehicle());
//                    }else{
//                        monitorVehicleDTO.setMly(true);
//                    }
        monitorVehicleDTO.setTime(Util.getTimeString());
        if(vehicle.getAutoCharge() != null){
            monitorVehicleDTO.setAc(vehicle.getAutoCharge());
        }else{
            monitorVehicleDTO.setAc(true);
        }
        monitorVehicleDTO.setSp(vehicleInfo.getSpeed());
        monitorVehicleDTOS.add(monitorVehicleDTO);
        stomPoverWebsocket.sendToTopic("ui_monitor_vehicle." + Util.getMonitorPrefix(siteId),Util.GSON.toJson(monitorVehicleDTOS));
        boolean sendUiLog = formTemplateService.getParamValue(siteId, "All", "sendUiLog", false);
        if(sendUiLog){
            rmsLogService.trace(siteId, "发送小车实时消息：{}", Util.GSON.toJson(monitorVehicleDTOS));
        }
    }

    public void sendVehicleRemove(Vehicle vehicle){
        List<MonitorVehicleDTO> monitorVehicleDTOS = new ArrayList<>();
        MonitorVehicleDTO monitorVehicleDTO = new MonitorVehicleDTO();
        monitorVehicleDTO.setLcd("-1");
        monitorVehicleDTO.setR(vehicle.getVehicleCode());
        monitorVehicleDTO.setRId(vehicle.getId());
        monitorVehicleDTO.setM(false);
        monitorVehicleDTO.setRT(vehicle.getVehicleType());
        monitorVehicleDTOS.add(monitorVehicleDTO);
        monitorVehicleDTO.setTime(Util.getTimeString());
        stomPoverWebsocket.sendToTopic("ui_monitor_vehicle." + Util.getMonitorPrefix(vehicle.getSiteId()),Util.GSON.toJson(monitorVehicleDTOS));
    }


    /**
     * 路径
     */
    /*public void sendPathActions(PathActionTaskDTO pathActionTaskDTO) {
        sendMessage(pathActionTaskDTO,Util.getPrefix(pathActionTaskDTO.getVehicleType(),MQConstant.COORDINATOR_TRAFFIC_RCS_PATH_ACTION));

    }*/

    /**
     * 地图改变
     * @param cachedMapDTO
     */
//    public void sendMapChange(CachedMapDTO cachedMapDTO){
//        sendString(Util.GSON.toJson(cachedMapDTO),MQConstant.COORDINATOR_MAP_CHANGE);
//    }

    /**
     * 充电桩状态改变
     *
     * @param message
     * @param siteId
     */
    public void sendChargerStatusChange(Map<String, Object> message, Integer siteId) {
        sendString(Util.GSON.toJson(message), MQConstant.COORDINATOR_CHARGER_STATUS + ".s" + siteId);
    }

    /**
     * 充电桩绑定
     *
     * @param siteId
     * @param mapChargerCode
     * @param iconStatus 图标状态
     * @param chargerId
     * @param id
     * @param mergeStatusIndex 合并状态（用于前端显示对应颜色）
     */
    public void sendChargerBound(Integer siteId, String mapChargerCode, Integer iconStatus, String chargerId,
                                 String id, int mergeStatusIndex){
        Map<String, Object> sendMessage = new HashMap<>(2);
        sendMessage.put("s", mergeStatusIndex);
        sendMessage.put("i", iconStatus);
        sendMessage.put("c", mapChargerCode);
        sendMessage.put("cId", chargerId);
        sendMessage.put("id", id);
        stomPoverWebsocket.sendToTopic("ui_monitor_charger." + Util.getMonitorPrefix(siteId), Util.GSON.toJson(sendMessage));
    }

    /**
     * 充电桩改变
     *
     * @param siteId
     * @param mapChargerCode
     * @param iconStatus 图标状态
     * @param mergeStatusIndex 合并状态（用于前端显示对应颜色）
     */
    public void sendChargerChange(Integer siteId, String mapChargerCode, Integer iconStatus, int mergeStatusIndex){
        Map<String, Object> sendMessage = new HashMap<>(2);
        sendMessage.put("i", iconStatus);
        sendMessage.put("s", mergeStatusIndex);
        sendMessage.put("c", mapChargerCode);
        stomPoverWebsocket.sendToTopic("ui_monitor_charger." + Util.getMonitorPrefix(siteId), Util.GSON.toJson(sendMessage));
    }

    /**
     * 回执
     */
    /*public void sendAck(PathActionTask pathActionTask,String status,long msgId,String routeKey){
        BaseAckDTO baseAckDTO = new BaseAckDTO();
        baseAckDTO.setStatus(status);
        baseAckDTO.setTaskId(pathActionTask.getTaskId()+"-"+pathActionTask.getStep());
        baseAckDTO.setTimeStamp(pathActionTask.getLastSendTime());
        baseAckDTO.setMsgId(msgId);
        baseAckDTO.setVehicleCode(pathActionTask.getVehicleCode());
        baseAckDTO.setClusterIndex(pathActionTask.getClusterIndex());
        baseAckDTO.setSiteId(pathActionTask.getSiteId());
        sendMessage(baseAckDTO,Util.getPrefix(pathActionTask.getVehicleType(),routeKey));
    }*/

    public void sendByte(byte[] data,String routeKey){
        MessageDTO messageDTO = new MessageDTO();
        messageDTO.setMsgId(String.valueOf(System.currentTimeMillis()));
        messageDTO.setMessageBody(data);
        messageDTO.setKey(routeKey);
        messageDTO.setTimeStamp(System.currentTimeMillis());
        /*Message message = new Message(data,new MessageProperties());
        rabbitTemplate.send("amq.topic",routeKey,message);*/
        needAck.put(messageDTO.getMsgId(),messageDTO);
        rmsLogService.trace(null,"发送消息[{}],内容{}!",routeKey,Util.GSON.toJson(messageDTO));
        sendString(Util.GSON.toJson(messageDTO),routeKey);
    }

    public void cancelSend(VehicleBaseDTO data, String routeKey){
        long msgId = System.currentTimeMillis();
        MessageDTO messageDTO = new MessageDTO();
        messageDTO.setMsgId(String.valueOf(msgId));
        messageDTO.setBaseDTO(data);
        messageDTO.setKey(routeKey);
        messageDTO.setTimeStamp(System.currentTimeMillis());
        needAck.put(messageDTO.getMsgId(),messageDTO);
        data.setMsgId(msgId);
        sendString(Util.GSON.toJson(data),routeKey);
    }

    public void sendString(String data,String routeKey){
        rmsLogService.trace(null,"发送消息[{}],内容{}!",routeKey,data);
        stomPoverWebsocket.sendToTopic(routeKey,data);
        webHookPushService.pushEStop(data, routeKey);
    }

    public void messageAck(VehicleBaseDTO baseDTO, String vehicleType, String routeKey, String msgKey){
        MessageDTO messageDTO = new MessageDTO();
        if(baseDTO.getMsgId() != null){
            messageDTO.setMsgId(baseDTO.getMsgId().toString());
        }
        messageDTO.setBaseDTO(baseDTO);
        messageDTO.setKey(routeKey);
        messageDTO.setTimeStamp(System.currentTimeMillis());
        needAck.put(msgKey,messageDTO);
    }

    public void removeAck(String msgId){
        if(needAck.get(msgId) != null){
            needAck.remove(msgId);
        }
    }

    public MessageDTO getMessageDTO(String msgId){
        return needAck.get(msgId);
    }

}
