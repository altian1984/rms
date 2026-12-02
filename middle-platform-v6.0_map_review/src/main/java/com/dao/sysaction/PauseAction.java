package com.dao.sysaction;

import com.dao.common.lock.LockStationValue;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.WebHookTopic;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.ParamType;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.orderpool.TaskOrder;
import com.dao.simulator.service.SimulatorConfigService;
import com.dao.station.StationStopDTO;
import com.dao.station.StationTask;
import com.dao.sysaction.dto.EventCallBackDTO;
import com.dao.sysaction.dto.EventMessageDTO;
import com.dao.sysaction.dto.PauseActionDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficLockService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.webhook.entity.EventType;
import com.dao.webhook.entity.WebHookMessage;
import com.dao.webhook.eventhanlder.RMSEventBus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;

@Slf4j
@Component("PauseAction")
public class PauseAction extends SystemAction{
    private RMSLogService rmsLogService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private RMSEventBus rmsEventBus;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private TrafficLockService trafficLockService;

    @Autowired
    private TaskLogService taskLogService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public static String PAUSE_ACTION_CODE = Constant.SYSTEM_ACTION_PREFIX + PauseAction.class.getSimpleName();

    public PauseAction(){
        //暂停事件
        code = Constant.SYSTEM_ACTION_PREFIX+PauseAction.class.getSimpleName();
        name = "暂停事件";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_PAUSE_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.HARD;

        SystemActionParam key = new SystemActionParam();
        key.setCode("KEY");
        key.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_PAUSE_PARAM_KEY_DESC);
        key.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_PAUSE_PARAM_KEY_NAME);
        key.setType(ValueDataType.STRING);
        systemActionParamList.add(key);

        SystemActionParam eventCodeParam = new SystemActionParam();
        eventCodeParam.setCode(ParamType.CODE.toString());
        eventCodeParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_EVENTCODE_DESC);
        eventCodeParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_EVENTCODE_NAME);
        eventCodeParam.setType(ValueDataType.STRING);
        systemActionParamList.add(eventCodeParam);

        SystemActionParam timeActionParam = new SystemActionParam();
        timeActionParam.setCode(ParamType.TIME.toString());
        timeActionParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_PAUSE_PARAM_TIME_DESC);
        timeActionParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_PAUSE_PARAM_TIME_NAME);
        timeActionParam.setType(ValueDataType.INTEGER);
        timeActionParam.setIsSupportVariable(true);
        systemActionParamList.add(timeActionParam);
    }


    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
        if(vehicleTask != null){
            List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
            for(ActionParameter actionParameter : actionParameters){
                String value = actionParameter.getValue();
                if(value != null && value.startsWith("@")){
                    List<String> results = ReplaceUtil.getActionCodes(null,vehicleTask.getRequestParams(), vehicleTask.getActualTarget(), value);
                    if(!CollectionUtils.isEmpty(results)){
                        actionParameter.setValue(results.get(0));
                    }else{
                        actionParameter.setValue(null);
                    }
                }
            }
        }
        return vehicleAction;
    }

    @Override
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public void handler(Integer siteId, VehicleAction vehicleAction) {
        if (vehicleAction != null && !ActionState.FINISHED.equals(vehicleAction.getActionState())){
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

            PauseActionDTO vehiclePauseAction = siteMemory.getPauseActionByVehicleUniqueId(vehicleAction.getVehicleUniqueId());
            if (vehiclePauseAction == null){

                String key = null;
                String eventCode = null;
                String pauseTime = null;
                if(!CollectionUtils.isEmpty(vehicleAction.getActionParameters())){
                    for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
                        String code = actionParameter.getCode();
                        String value = actionParameter.getValue();
                        if("KEY".equals(code)){
                            key = value;
                        }
                        if(ParamType.CODE.toString().equals(code)){
                            eventCode = value;
                        }
                        if(ParamType.TIME.toString().equals(code)){
                            pauseTime = value;
                        }
                    }
                }
                boolean canPause = true;
                if(!StringUtils.isEmpty(key)){
                    String lockKey = Util.createId(siteId,"PAUSEACTION",key);
                    boolean flag = false;
                    try{
                        flag = ReentrantLockUtil.tryLock(lockKey);
                        if(flag){
                             for(PauseActionDTO pauseActionDTO : siteMemory.getPauseActionMap().values()){
                                 if(key.equals(pauseActionDTO.getKey())){
                                     canPause = false;
                                     break;
                                 }
                             }
                        }else{
                            return;
                        }
                    }finally {
                        if(flag){
                            ReentrantLockUtil.unLock(lockKey);
                        }
                    }
                }
                if(canPause){
                    rmsLogService.debug(siteId,"收到暂停事件动作:{}",Util.GSON.toJson(vehicleAction));
                    vehicleAction.setActionState(ActionState.RUNNING);
                    if(pauseTime == null){
                        pauseTime = "-1";
                    }
                    String vehicleUniqueId = vehicleAction.getVehicleUniqueId();
                    Map<String, Vehicle> vehicleMap = siteMemory.getVehicleMap();
                    Vehicle vehicle = vehicleMap.get(vehicleUniqueId);
                    VehicleTask task = siteMemory.getTaskFromExecuteByVehicleCode(vehicle.getVehicleCode(), vehicle.getVehicleModel());

                    PauseActionDTO pauseActionDTO = new PauseActionDTO();
                    pauseActionDTO.setKey(key);
                    pauseActionDTO.setVehicleUniqueId(vehicleAction.getVehicleUniqueId());
                    double pauseMills = Double.parseDouble(pauseTime)*1000;

                    Object simulatorConfigService = SpringUtil.getBean(Constant.SIMULATOR_HANDLER + Constant.CONFIG);
                    if (simulatorConfigService != null){
                        Integer speedValue = ((SimulatorConfigService)simulatorConfigService).getSpeedValue(siteId);
                        pauseMills = pauseMills/speedValue;
                        vehicleAction.setMultiSpeed(speedValue);
                    }

                    pauseActionDTO.setSysActionCode(vehicleAction.getActionType());
                    pauseActionDTO.setPauseTime((int) pauseMills);
                    siteMemory.addPauseActionMap(pauseActionDTO);
                    rmsLogService.debug(siteId, "小车[{}]开始暂停", vehicleAction.getVehicleUniqueId());
                    taskLogService.formatTaskLog(LogType.SYSTEM, task.getTaskId(), vehicle.getVehicleCode(),
                            vehicle.getVehicleType(),vehicle.getVehicleModel(),null,null,siteId,
                            TaskLogConstant.PAUSE_TASK,TaskLogConstant.PAUSE_TASK_NAME,null,
                            UserThreadLocalManager.getUserName(),"小车[{}]执行任务[{}]开始暂停",null,null, LogLevel.INFO,vehicleAction.getVehicleUniqueId(),task.getTaskId());
                    //同时推送一个暂停事件
                    VehicleInfo vehicleInfo = siteMemory.getVehicleInfoByVehicleCode(vehicle.getVehicleCode(), vehicle.getVehicleModel());
                    if(vehicleInfo != null){
                        EventMessageDTO eventMessageDTO = new EventMessageDTO();
                        eventMessageDTO.setEventCode(eventCode);
                        eventMessageDTO.setEventType(EventType.PAUSE_EVENT);
                        if (task != null){
                            eventMessageDTO.setTaskId(task.getTaskId());
                            String orderTaskId = task.getOrderId();
                            TaskOrder executeTaskOrder = siteMemory.getExecuteTaskOrder(orderTaskId);
                            if (executeTaskOrder == null){
                                StationTask stationTask = siteMemory.getStationTaskMap().get(orderTaskId);
                                if (stationTask != null){
                                    executeTaskOrder = siteMemory.getExecuteTaskOrder(stationTask.getOrderId());
                                }
                            }
                            if (executeTaskOrder != null){
                                eventMessageDTO.setOrderId(executeTaskOrder.getId());
                                eventMessageDTO.setCustomOrderCode(executeTaskOrder.getOrderCode());
                                eventMessageDTO.setCustomTaskCode(task.getCustomCode());
                            }
                        }
                        VehicleType vehicleType = siteMemory.getVehicleType(vehicleInfo.getVehicleType());
                        eventMessageDTO.setVehicleType(vehicleInfo.getVehicleType());
                        eventMessageDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                        if(vehicleType != null){
                            eventMessageDTO.setVehicleTypeName(i18nService.getValueFromI18n(vehicleType.getKey()));
                        }
                        eventMessageDTO.setSiteId(siteId);
                        eventMessageDTO.setLocationId(vehicleInfo.getCurrentLocationId());
                        eventMessageDTO.setNavId(vehicleInfo.getCurrentNaviId());
                        eventMessageDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                        eventMessageDTO.setVehicleAngle(vehicleInfo.getDirection());
                        if(vehicleInfo.getContainers() != null){
                            List<String> loadCodes = new ArrayList<>();
                            Map<String, Integer> loadAngel = new HashMap<>();
                            for(Container container : vehicleInfo.getContainers()){
                                if(container.getLoadCode() != null){
                                    loadCodes.add(container.getLoadCode());
                                }

                                if(eventMessageDTO.getLoadAngle() == null && container.getLoadAngle() != null){
                                    loadAngel.put(container.getLoadCode(),container.getLoadAngle());
                                }
                            }
                            eventMessageDTO.setLoadCodes(loadCodes);
                            eventMessageDTO.setLoadAngle(loadAngel);
                        }
                        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
                        Map<String, Station> stationMap = MatrixMapUtil.getStationByStopLocationId(layout,vehicleInfo.getCurrentLocationId());
                        if(!CollectionUtils.isEmpty(stationMap)){
                            Station station = new ArrayList<>(stationMap.values()).get(0);
                            eventMessageDTO.setStationCode(station.getCode());
                            arriveStation(station,siteMemory,vehicleAction,siteMemory.getPathActionTaskByVehicle(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel()));
                        }
                        rmsLogService.debug(siteId,"推送消息，topic的key[{}],推送消息体[{}]", WebHookTopic.PLATFORM_PAUSE.name(),Util.GSON.toJson(eventMessageDTO));
                        //推送到webHook绑定的暂停事件
                        rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_PAUSE.name(), new WebHookMessage(eventMessageDTO),
                                eventMessageDTO.getTaskId(), vehicle.getVehicleCode(), vehicle.getVehicleType(), vehicle.getVehicleModel());
                    }
                }
            }else {
                //判断暂停时间有没有到
                boolean flag =false;
                if (vehiclePauseAction.getIsPauseEnd() != null && vehiclePauseAction.getIsPauseEnd()){
                    flag = true;
                }
                if(!flag){
                    if(vehiclePauseAction.getPauseTime() > 0){
                        if (System.currentTimeMillis() - vehiclePauseAction.getTaskTime() >= vehiclePauseAction.getPauseTime()){
                            VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleAction.getVehicleUniqueId());
                            VehicleTask vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                            rmsLogService.debug(siteId, "小车[{}]执行任务[{}]暂停了[{}]毫秒，开始暂停时间[{}]", vehicleAction.getVehicleUniqueId(),vehicleTask.getTaskId(), System.currentTimeMillis() - vehiclePauseAction.getTaskTime(),vehiclePauseAction.getTaskTime());
                            flag = true;
                        }
                    }
                }
                if (flag){
                    rmsLogService.debug(siteId, "小车[{}]结束了暂停,暂停时间[{}]", vehiclePauseAction.getVehicleUniqueId(), System.currentTimeMillis() - vehiclePauseAction.getTaskTime());
                    vehiclePauseAction.setIsPauseEnd(true);
                    commonSiteMemoryService.deletePauseActionByVehicleUniqueId(vehicleAction.getVehicleUniqueId(),siteMemory);
                    trafficLockService.resumeTask(siteId, vehicleAction.getVehicleUniqueId(), null);
                    commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
                    vehicleAction.setFinishTime(System.currentTimeMillis());

                    VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleAction.getVehicleUniqueId());
                    Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
                    Map<String, Station> stationMap = MatrixMapUtil.getStationByStopLocationId(layout,vehicleInfo.getCurrentLocationId());
                    if(!CollectionUtils.isEmpty(stationMap)){
                        Station station = new ArrayList<>(stationMap.values()).get(0);
                        totalStation(station,siteMemory,vehicleAction, siteMemory.getPathActionTaskByVehicle(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel()));
                    }

                    VehicleTask vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                    if (vehicleTask != null){
                        taskLogService.formatTaskLog(LogType.SYSTEM, vehicleTask.getTaskId(), vehicleInfo.getVehicleCode(),
                                vehicleInfo.getVehicleType(),vehicleInfo.getVehicleModel(),null,null,siteId,
                                TaskLogConstant.RELEASE_TASK,TaskLogConstant.RELEASE_TASK_NAME,null,
                                UserThreadLocalManager.getUserName(),"小车[{}]暂停结束,暂停时间[{}]ms",null,null, LogLevel.INFO,vehiclePauseAction.getVehicleUniqueId(),System.currentTimeMillis() - vehiclePauseAction.getTaskTime());
                    }
                }
            }
        }
    }

    @Override
    public void eventHandler(Integer siteId, String json) {
        if (!StringUtils.isEmpty(json)){
            EventCallBackDTO eventCallBackDTO = Util.GSON.fromJson(json, EventCallBackDTO.class);
            if (eventCallBackDTO.getTaskId() == null && eventCallBackDTO.getVehicleCode() == null && eventCallBackDTO.getLoadCode() == null){
                rmsLogService.debug(siteId,"vehicleCode,TaskId,loadId都为空",json);
            }else {
                CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                VehicleTask vehicleTask = null;
                String vehicleUniqueId = null;
                if (eventCallBackDTO.getVehicleCode() != null){
                    vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(eventCallBackDTO.getVehicleCode(), eventCallBackDTO.getVehicleModel());
                    if (vehicleTask != null){
                        vehicleUniqueId = Util.createId(siteId, vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode());
                    }
                }
                if (vehicleTask == null){
                    if (eventCallBackDTO.getTaskId() != null){
                        vehicleTask = siteMemory.getTaskFromExecute(eventCallBackDTO.getTaskId());
                        if (vehicleTask != null && vehicleUniqueId == null){
                            vehicleUniqueId = Util.createId(siteId, vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode());
                        }
                    }
                }
                if (vehicleTask == null){
                    if (eventCallBackDTO.getLoadCode() != null && eventCallBackDTO.getLoadType() != null){
                        vehicleTask = siteMemory.getExecuteTaskByLoadId(eventCallBackDTO.getLoadCode(),eventCallBackDTO.getLoadType());
                        if (vehicleTask != null && vehicleUniqueId == null){
                            vehicleUniqueId = Util.createId(siteId, vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode());
                        }
                    }
                }
                if (vehicleUniqueId != null){
                    PauseActionDTO pauseVehicleAction = siteMemory.getPauseActionByVehicleUniqueId(vehicleUniqueId);
                    if (pauseVehicleAction == null){
                        rmsLogService.debug(siteId,"小车[{}]无暂停动作",vehicleUniqueId);
                        return;
                    }
                    pauseVehicleAction.setIsPauseEnd(true);
                    rmsLogService.debug(siteId,"小车[{}]手动调用接口结束暂停",vehicleUniqueId);
                }else {
                    rmsLogService.debug(siteId,"小车的唯一id为空，不能结束暂停动作");
                }

                if (vehicleTask != null){
                    //TODO task里面set otherINfo
                }
            }

        }else {
            rmsLogService.debug(siteId,"event事件的json内容为空，json:{}",json);
        }
    }

    public void arriveStation(Station station,CommonSiteMemory commonSiteMemory,VehicleAction vehicleAction,PathActionTask pathActionTask){
        try {
            StationStopDTO stationStopDTO = commonSiteMemory.getStationStopDTOMap().get(station.getCode());
            if(stationStopDTO != null){
                stationStopDTO.setNowHourCount(stationStopDTO.getNowHourCount()+1);

                Integer speed = vehicleAction.getMultiSpeed();
                if(speed == null){
                    speed = 1;
                }

                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
                long time = vehicleTask.getStartTime();
                long entTime = 0;
                for(int i = pathActionTask.getOrderNodes().size()-1;i >= 0;i--){
                    OrderNode orderNode = pathActionTask.getOrderNodes().get(i);
                    if(orderNode.getCellEventAction() != null && orderNode.getCellEventAction().containsKey(ActionType.ArriveStation.toString())){
                        entTime = orderNode.getFinishTime();
                    }
                }
                if(entTime == 0){
                    entTime = vehicleAction.getReleaseTime();
                    if(entTime == 0){
                        entTime = vehicleAction.getStartTime();
                    }
                }
                stationStopDTO.setNowArriveTime(stationStopDTO.getNowArriveTime()+(entTime-time)*speed);

                long stayTime = vehicleAction.getStartTime();
                stationStopDTO.setNowStayTime(stationStopDTO.getNowStayTime()+(stayTime-entTime)*speed);

                LockStationValue lockStationValue = commonSiteMemory.getStationLockMap().get(station.getCode());
                if(lockStationValue != null){
                    if(lockStationValue.getArriveStationVehicles().size() > stationStopDTO.getMaxVehicleCount()){
                        stationStopDTO.setMaxVehicleCount(lockStationValue.getArriveStationVehicles().size());
                    }
                }
            }

        }catch (Exception e){
            rmsLogService.error(commonSiteMemory.getSiteId(),"停止站点统计异常:{}",Util.getExceptionInfo(e));
        }
    }

    public void totalStation(Station station,CommonSiteMemory commonSiteMemory,VehicleAction vehicleAction,PathActionTask pathActionTask){
        try {
            StationStopDTO stationStopDTO = commonSiteMemory.getStationStopDTOMap().get(station.getCode());
            if(stationStopDTO != null){
                Integer speed = vehicleAction.getMultiSpeed();
                if(speed == null){
                    speed = 1;
                }

                long stayTime = vehicleAction.getStartTime();

                long stopTime = (vehicleAction.getFinishTime()-stayTime)*speed;

                stationStopDTO.setNowStopTime(stationStopDTO.getNowStopTime()+stopTime);

                if(stationStopDTO.getMaxStopTime() < stopTime){
                    stationStopDTO.setMaxStopTime(stopTime);
                }
                if(stationStopDTO.getMinStopTime() == 0 || stationStopDTO.getMinStopTime() > stopTime){
                    stationStopDTO.setMinStopTime(stopTime);
                }
            }
        }catch (Exception e){
            rmsLogService.error(commonSiteMemory.getSiteId(),"停止站点统计异常:{}",Util.getExceptionInfo(e));
        }
    }
}
