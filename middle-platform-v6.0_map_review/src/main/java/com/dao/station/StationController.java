package com.dao.station;



import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.Status;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockStationValue;
import com.dao.common.log.RMSLogService;
import com.dao.entity.load.Load;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.PassToken;
import com.dao.load.LoadService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.matrixMap.entity.logic.StationType;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.orderpool.TaskOrder;
import com.dao.orderpool.TaskOrderService;
import com.dao.scene.custom.CustomTaskService;
import com.dao.statistic.service.LoadReportService;
import com.dao.sysaction.dto.EventMessageDTO;
import com.dao.task.TaskService;
import com.dao.task.entity.VehicleTask;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 站点接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/station")
public class StationController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private StationService stationService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private TaskOrderService taskOrderService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private MatrixMapService matrixMapService;

    @Autowired
    private LoadReportService loadReportService;

    /**
     * 获取站点任务
     *
     */
    @GetMapping(value = "getStationTaskPool", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<StationTask>> getStationTaskPool() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(stationService.getStationTaskPool(siteId), HttpStatus.OK);
    }
    /**
     * 获取站点任务
     *
     */
    @PostMapping(value = "getStationTasks", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PageResponseData<StationTaskHistory>> getStationTasks(@RequestBody StationSearchParam stationSearchParam) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        stationSearchParam.setSiteId(siteId);
        return new ResponseEntity<>(stationService.getStationTasks(stationSearchParam), HttpStatus.OK);
    }

    /**
     * 获取站点模式
     *
     */
    @GetMapping(value = "getStationProxies", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<StationProxy>> getStationProxies() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(stationService.getStationProxies(siteId), HttpStatus.OK);
    }

    /**
     * 保存站点任务
     *
     */
    @PostMapping(value = "saveStationTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveStationTask(@RequestBody StationTask stationTask) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(stationTask.getStationCode(),"stationCode");
        stationTask.setSiteId(siteId);
        stationService.saveStationTask(stationTask);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 保存站点模式
     *
     */
    @PostMapping(value = "saveStationProxy", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveStationProxy(@RequestBody StationProxy stationProxy) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(stationProxy.getStationCode(),"stationCode");
        AssertUtils.checkMandatoryFailed(stationProxy.getStationProxyType(),"stationProxyType");
        stationProxy.setSiteId(siteId);
        stationService.saveStationProxy(stationProxy);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 获取站点模式check条件
     *
     */
    @GetMapping(value = "getStationProxyExpression", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<StationProxyExpression>> getStationProxyExpression() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(stationService.getStationProxyExpression(),HttpStatus.OK);
    }

    /**
     * 获取站点模式类型
     *
     */
    @GetMapping(value = "getStationProxyType", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<StationProxyType,String>> getStationProxyType() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<StationProxyType,String> map = new HashMap<>();
        for(StationProxyType stationProxyType : StationProxyType.values()){
            map.put(stationProxyType,i18nService.getValueFromI18n(stationProxyType.toString()));
        }
        return new ResponseEntity<>(map,HttpStatus.OK);
    }

    /**
     * 获取站点模式模版
     *
     */
    @PostMapping(value = "getStationProxyByStation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StationProxy> getStationProxyModel(@RequestBody Station station) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if(station != null && station.getCustomType() != null){
            try {
                StationProxyService stationProxyService = SpringUtil.getBean(Constant.STATION_PROXY+station.getCustomType(),StationProxyService.class);
                if(stationProxyService != null){
                    return new ResponseEntity<>(stationProxyService.getStationProxyByStation(siteId,station),HttpStatus.OK);
                }else{
                    throw new RMSException(ResultCode.FAILED.toString(),"当前未提供站点类型-{}的插件",station.getCustomType());
                }
            }catch (Exception e){
                rmsLogService.debug(siteId,"当前未提供站点类型-{}的插件",station.getCustomType());
                throw new RMSException(ResultCode.FAILED.toString(),"当前未提供站点类型-{}的插件",station.getCustomType());
            }
        }else{
            throw new RMSException(ResultCode.FAILED.toString(),"未提供站点或站点未配置类型");
        }
    }

    /**
     * 获取站点详情
     * @param stationCode
     * @return
     */
    @GetMapping(value = "getStationDetail", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StationDetailDTO> getStationDetail(@RequestParam String stationCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(stationService.getStationDetail(siteId,stationCode),HttpStatus.OK);
    }

    /**
     * 获取站点详情
     * @param stationCode
     * @return
     */
    @GetMapping(value = "releaseStation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity releaseStation(@RequestParam String stationCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        Station station = MatrixMapUtil.getStationByStationCode(layout,stationCode);
        if(station != null){
            StationProxyService stationProxyService = SpringUtil.getBean(Constant.STATION_PROXY+station.getCustomType(),StationProxyService.class);
            if(stationProxyService != null){
                stationProxyService.release(siteId,station);
            }
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }


    /**
     * 取消站点任务
     * @param stationTasks
     * @return
     */
    @PostMapping(value = "cancelStationTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity cancelStationTask(@RequestBody List<String> stationTasks) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if(!CollectionUtils.isEmpty(stationTasks)){
            stationService.cancelStationTask(stationTasks,siteId);
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 保存站点任务
     *
     */
    @PostMapping(value = "stationLoadCarry", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity stationLoadCarry(@RequestBody StationTask stationTask) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(stationTask.getStationCode(),"stationCode");
        stationTask.setSiteId(siteId);
        stationTask = stationService.buildLoadStationTask(siteId,stationTask);
        stationService.saveStationTask(stationTask);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 获取当前site所有站点列表
     * @return
     */
    @GetMapping(value = "/getStationList", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Station>> getStationList() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<Station> stationList = stationService.getStationList(siteId);
        return new ResponseEntity<>(stationList,HttpStatus.OK);
    }

    /**
     * 获取某个站点即将过来的任务
     * @param stationCode
     * @return
     */
    @GetMapping(value = "/getTaskFormStationCode", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<VehicleTask>> getTaskFormStationCode(@RequestParam String stationCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<VehicleTask> vehicleTaskList = stationService.getTaskFormStationCode(siteId, stationCode);
        return new ResponseEntity<>(vehicleTaskList, HttpStatus.OK) ;
    }

    /**
     * 改变站点状态
     * @param stationStatus
     * @return
     */
    @PostMapping(value = "/changeStationStatus", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity changeStationStatus(@RequestBody Map<String, Status> stationStatus){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        stationService.changeStationStatus(siteId, stationStatus);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 改变站点状态和属性
     * @param stationDetailDTOs
     * @return
     */
    @PostMapping(value = "/changeStation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity changeStation(@RequestBody Map<String,StationDetailDTO> stationDetailDTOs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        stationService.changeStationDetail(siteId, stationDetailDTOs);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取站点相关信息和小车信息
     * @param stationCode
     * @return
     */
    @GetMapping(value = "/getPDAStationByStationCode", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PDAStationDTO> getPDAStationByStationCode(@RequestParam String stationCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        PDAStationDTO pdaStationDTO = stationService.getPDAStationByStationCode(siteId, stationCode);
        return new ResponseEntity<>(pdaStationDTO,HttpStatus.OK);
    }

    /**
     * 释放车回停车点
     * @param vehicleCode
     * @param vehicleType
     * @return
     */
    @GetMapping(value = "/releaseVehicleToRest", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleTask> releaseVehicleToRest(@RequestParam String vehicleCode, @RequestParam String vehicleType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        VehicleTask vehicleTask = stationService.releaseVehicleToRest(siteId, vehicleCode, vehicleType);
        return new ResponseEntity<>(vehicleTask,HttpStatus.OK);
    }

    /**
     * 根据locationId获取点上的小车
     * @param locationId
     * @return
     */
    @GetMapping(value = "/getVehicleInfoByLocationId", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleInfo> getVehicleInfoByLocationId(@RequestParam String locationId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        VehicleInfo vehicleInfo = stationService.getVehicleInfoByLocationId(siteId, locationId);
        return new ResponseEntity<>(vehicleInfo, HttpStatus.OK);
    }

    /**
     * 发送分拣车抛货任务
     * @param pdaStationTaskDTO
     * @return
     */
    @PostMapping(value = "/pdaPutTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleInfo> pdaPutTask(@RequestBody PdaStationTaskDTO pdaStationTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        stationService.deliverTask(siteId,pdaStationTaskDTO);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 发送分拣车抛货任务
     * @param pdaStationTaskDTOJson
     * @return
     */
    @PassToken
    @PostMapping(value = "/sorterPutTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleInfo> sorterPutTask(@RequestBody String pdaStationTaskDTOJson){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        SorterGoodsPutDTO sorterGoodsPutDTO = Util.GSON.fromJson(pdaStationTaskDTOJson, SorterGoodsPutDTO.class);
        stationService.sorterPutMoveBox(siteId,sorterGoodsPutDTO);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 获取到达站点的载具
     * @param stationCode
     * @return
     */
    @GetMapping("/getArriveStationLoad")
    public ResponseEntity<Map<String,EventMessageDTO>> getArriveStationLoad(@RequestParam String stationCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String,EventMessageDTO> messageDTOMap = new HashMap<>();
        Map<String, LockStationValue> lockStationValueMap = commonSiteMemory.getStationLockMap();
        Iterator<String> stationIterator=lockStationValueMap.keySet().iterator();
        while (stationIterator.hasNext()){
            String station = stationIterator.next();
            if(!StringUtils.isEmpty(stationCode) && !station.equals(stationCode)){
                continue;
            }
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            Station s = MatrixMapUtil.getStationByStationCode(layout,station);
            if(s == null){
                continue;
            }
            LockStationValue lockStationValue = lockStationValueMap.get(station);
            if(lockStationValue != null && !CollectionUtils.isEmpty(lockStationValue.getArriveStationVehicles())){
                String vehicleId = lockStationValue.getArriveStationVehicles().get(0);
                String taskId = commonSiteMemory.getVehicleLockerKeyMap().get(vehicleId);
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                if(vehicleTask == null) {
                    vehicleTask = taskService.getTaskById(taskId);
                }
                if(vehicleTask != null) {
                    EventMessageDTO eventMessageDTO = new EventMessageDTO();
                    eventMessageDTO.setSiteId(siteId);
                    eventMessageDTO.setStationCode(station);
                    eventMessageDTO.setTaskId(vehicleTask.getTaskId());
                    eventMessageDTO.setStepTaskId(vehicleTask.getCurrentStepId().toString());
                    eventMessageDTO.setLoadCodes(vehicleTask.getLoads());
                    List<Load> loadByTask = commonSiteMemory.getLoadByTask(vehicleTask.getTaskId());
                    if (!org.apache.commons.collections.CollectionUtils.isEmpty(loadByTask)){
                        Map<String, Integer> loadAngel = new HashMap<>();
                        for (Load load : loadByTask){
                            loadAngel.put(load.getLoadCode(), load.getAngle());
                        }
                        eventMessageDTO.setLoadAngle(loadAngel);
                    }String customTaskCode = vehicleTask.getOrderId();
                    if(customTaskCode != null){
                        TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(customTaskCode);
                        StationTask stationTask = commonSiteMemory.getStationTaskMap().get(customTaskCode);
                        if(taskOrder == null && stationTask != null){
                            taskOrder = commonSiteMemory.getExecuteTaskOrder(stationTask.getOrderId());
                        }
                        if(taskOrder != null){
                            eventMessageDTO.setOrderId(taskOrder.getId());
                        }
                    }
                    eventMessageDTO.setLocationId(s.getStopLocationId());
                    messageDTOMap.put(station,eventMessageDTO);
                }
            }
        }
        return new ResponseEntity<>(messageDTOMap,HttpStatus.OK);
    }

    /**
     * 获取站点在途订单
     * @param stationCode
     * @return
     */
    @GetMapping("/getStationTaskOrder")
    public ResponseEntity<Map<String,List<TaskOrder>>> getStationTaskOrder(@RequestParam String stationCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String,List<TaskOrder>> messageDTOMap = new HashMap<>();
        Map<String, LockStationValue> lockStationValueMap = commonSiteMemory.getStationLockMap();
        Iterator<String> stationIterator=lockStationValueMap.keySet().iterator();
        while (stationIterator.hasNext()){
            String station = stationIterator.next();
            if(!StringUtils.isEmpty(stationCode) && !station.equals(stationCode)){
                continue;
            }
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            Station s = MatrixMapUtil.getStationByStationCode(layout,station);
            if(s == null){
                continue;
            }
            LockStationValue lockStationValue = lockStationValueMap.get(station);
            if(lockStationValue != null && !CollectionUtils.isEmpty(lockStationValue.getTaskOrderIds())){
                List<TaskOrder> taskOrders = new ArrayList<>();
                List<String> orderIds = lockStationValue.getTaskOrderIds();
                for(String orderId : orderIds){
                    TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(orderId);
                    if(taskOrder == null){
                        taskOrder = taskOrderService.getTaskOrderById(orderId);
                    }
                    if(taskOrder != null){
                        taskOrders.add(taskOrder);
                    }
                }
                messageDTOMap.put(station,taskOrders);
            }
        }
        return new ResponseEntity<>(messageDTOMap,HttpStatus.OK);
    }

    /**
     * 获取站点类型
     * @return
     */
    @GetMapping("/getAllStationType")
    public Map<String,String> getAllStationType(){
        List<String> stationTypes = new ArrayList<>(GlobalMemory.supportStationType.keySet());
        if(!stationTypes.contains(StationType.COMMON.toString())){
            stationTypes.add(StationType.COMMON.toString());
        }
        Map<String,String> stationTypeMap = new HashMap<>();
        String key = MessageConstant.PLATFORM_STATIONTYPE;
        for(String stationType : stationTypes){
            if(stationType.equals(StationType.NORMAL.toString())){
                continue;
            }
            String type = i18nService.getValueFromI18n(key+stationType.toString());
            stationTypeMap.put(stationType,type);
        }
        return stationTypeMap;
    }

    /**
     * 获取站点类型参数属性
     * @return
     */
    @GetMapping("/getAllStationTypeAndParam")
    public Map<String,StationTypeDTO> getAllStationTypeAndParam(){
        List<String> stationTypes = new ArrayList<>(GlobalMemory.supportStationType.keySet());
        if(!stationTypes.contains(StationType.COMMON.toString())){
            stationTypes.add(StationType.COMMON.toString());
        }
        Map<String,StationTypeDTO> stationTypeMap = new HashMap<>();
        String key = MessageConstant.PLATFORM_STATIONTYPE;
        String desc = MessageConstant.PLATFORM_STATIONTYPE_DESC;
        for(String stationType : stationTypes){
            if(stationType.equals(StationType.NORMAL.toString())){
                continue;
            }
            String type = i18nService.getValueFromI18n(key+stationType.toString());
            String stationDesc = i18nService.getValueFromI18n(desc+stationType.toString());
            StationTypeDTO stationTypeDTO = null;
            if(GlobalMemory.supportStationType.get(stationType) == null){
                stationTypeDTO = new StationTypeDTO();
            }else {
                stationTypeDTO = Util.GSON.fromJson(Util.GSON.toJson(GlobalMemory.supportStationType.get(stationType)),StationTypeDTO.class);
                Map<String, StationTypeDTO.StationTypeParam> params = stationTypeDTO.getParams();
                if (params != null){
                    for (String k : params.keySet()){
                        StationTypeDTO.StationTypeParam stationTypeParam = params.get(k);
                        String label = stationTypeParam.getLabel();
                        if (!StringUtils.isEmpty(label) && label.contains(".")){
                            String translate = i18nService.getValueFromI18n(label);
                            stationTypeParam.setLabel(translate);
                        }
                        String description = stationTypeParam.getDescription();
                        if (!StringUtils.isEmpty(description) && description.contains(".")){
                            String translate = i18nService.getValueFromI18n(description);
                            stationTypeParam.setDescription(translate);
                        }
                    }
                }
                Map<String, StationTypeDTO.StationTypeParam> bindParams = stationTypeDTO.getBindParams();
                if (bindParams != null){
                    for (String k : bindParams.keySet()){
                        StationTypeDTO.StationTypeParam stationTypeParam = bindParams.get(k);
                        String label = stationTypeParam.getLabel();
                        if (!StringUtils.isEmpty(label) && label.contains(".")){
                            String translate = i18nService.getValueFromI18n(label);
                            stationTypeParam.setLabel(translate);
                        }
                        String description = stationTypeParam.getDescription();
                        if (!StringUtils.isEmpty(description) && description.contains(".")){
                            String translate = i18nService.getValueFromI18n(description);
                            stationTypeParam.setDescription(translate);
                        }
                    }
                }
            }
            stationTypeDTO.setLabel(type);
            stationTypeDTO.setDescription(stationDesc);
            stationTypeMap.put(stationType,stationTypeDTO);
        }
        return stationTypeMap;
    }

    /**
     * 获取站点实时报表
     * @return
     */
    @GetMapping("/getRealTimeStationReport")
    public StationReport getRealTimeStationReport(@RequestParam String stationCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        return stationService.getRealTimeStationReport(siteId,stationCode);
    }
}
