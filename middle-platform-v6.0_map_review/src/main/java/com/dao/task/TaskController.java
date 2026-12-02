package com.dao.task;


import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertType;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.entity.ChargingStrategyType;
import com.dao.charger.service.ChargeRecordService;
import com.dao.charger.service.ChargingStrategyService;
import com.dao.charger.service.IdleHoursStrategyService;
import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadCirculationRecordRepository;
import com.dao.load.LoadService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.orderpool.TaskOrder;
import com.dao.orderpool.TaskOrderRepository;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.charger.VehicleChargeService;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.TargetAction;
import com.dao.station.StationTask;
import com.dao.station.StationTaskRepository;
import com.dao.storage.StorageService;
import com.dao.sysaction.dto.EventMessageDTO;
import com.dao.sysaction.service.ActionParamService;
import com.dao.task.dto.*;
import com.dao.task.entity.*;
import com.dao.tasklog.*;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.traffic.TrafficLockService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.AssertUtils;
import com.dao.util.Constant;
import com.dao.util.MatrixMapUtil;
import com.dao.util.Util;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleService;
import com.dao.webhook.entity.EventType;
import com.dao.webhook.service.WebHookPushService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;


/**
 * 任务接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/task")
public class TaskController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private ChargingStrategyService chargingStrategyService;

    @Autowired
    private IdleHoursStrategyService idleHoursStrategyService;

    @Autowired
    private ChargeRecordService chargeRecordService;

    @Autowired
    private TrafficLockService trafficLockService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private LoadService loadService;
    
    @Autowired
    private StorageService storageService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskFailedReasonService taskFailedReasonService;
    
    @Autowired
    private LoadCirculationRecordRepository loadCirculationRecordRepository;

    @Autowired
    private TaskOrderRepository taskOrderRepository;

    @Autowired
    private StationTaskRepository stationTaskRepository;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @Autowired
    private TrafficGeometricService trafficGeometricService;

    @Autowired
    private WebHookPushService webHookPushService;

    @Autowired
    private ActionParamService actionParamService;

    @Autowired
    private AlertCenterService alertCenterService;

    /**
     * 空跑任务
     *
     * @param vehicleTaskParamDTO
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/empty-run", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleTask> vehicleEmptyRun(@RequestBody VehicleTaskParamDTO vehicleTaskParamDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleTaskParamDTO.setSiteId(siteId);
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        if (layout != null) {
            String vehicleCode = vehicleTaskParamDTO.getVehicleCode();
            String vehicleModel = vehicleTaskParamDTO.getVehicleModel();
            String targetSysId = vehicleTaskParamDTO.getToLocationId();
            String taskId = null;
            VehicleModel model = null;

            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

            if(vehicleCode == null){
                throw new RMSException(ResultCode.FAILED.getCode(),MessageConstant.PLATFORM_EXCEPTION_TASK_NOVEHICLECODE, vehicleCode);
            }

            if(vehicleModel != null){
                model = commonSiteMemory.getVehicleModel(vehicleModel);
            }

            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
            if(vehicleInfo == null){
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOTFINDVEHICLE, vehicleCode);
            }
            checkEmptyPodTargetCell(siteId, layout, targetSysId, vehicleInfo);
            if(vehicleInfo.getCurrentLocationId() != null){
                if (vehicleInfo.getCurrentLocationId().equals(targetSysId)) {
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_VEHICLEINTARGETCELL, vehicleCode);
                }
            }else {
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_VEHICLENOCELL, vehicleCode);
            }

            String customCode = null;
            if(vehicleTaskParamDTO.getVehicleWait() != null && vehicleTaskParamDTO.getVehicleWait()){
                customCode = "EMPTY_RUN_WAIT";
            }else{
                vehicleTaskParamDTO.setVehicleTaskType(VehicleTaskType.EMPTY_RUN.toString());
                customCode = customTaskService.getNormalTaskCustomCode(siteId,vehicleInfo.getId(),VehicleTaskType.EMPTY_RUN);
                if(customCode == null){
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOCUSTOMTASK, VehicleTaskType.EMPTY_RUN);
                }
            }
            CustomTaskDTO customTaskDTO = new CustomTaskDTO();
            customTaskDTO.setCode(customCode);
            customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());


            customTaskDTO.setSiteId(siteId);
            Map<String,Object> params = new HashMap<>();
            params.put("vehicle",Arrays.asList(vehicleInfo.getId()));
            params.put("appoint_vehicle",true);
            params.put("run_target",Arrays.asList(targetSysId));

            customTaskDTO.setParams(params);

            try {
                VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                if (vehicleTask != null) {
                    taskId = vehicleTask.getTaskId();
                }

                return new ResponseEntity<>(vehicleTask, HttpStatus.OK);
            }catch (Exception e){
                rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
                throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
            }

        } else {
            rmsLogService.warn(vehicleTaskParamDTO.getSiteId(), "不存在激活的地图。");
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOACTIVEMAP, siteId);
        }
    }


    /**
     * 小车回休息区
     *
     * @param vehicleTaskParamDTO
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/rest", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleTask> rest(@RequestBody VehicleTaskParamDTO vehicleTaskParamDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleTaskParamDTO.setSiteId(siteId);
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        if (layout != null) {
            String vehicleCode = vehicleTaskParamDTO.getVehicleCode();
            String vehicleModel = vehicleTaskParamDTO.getVehicleModel();
            VehicleModel model = null;

            if(vehicleCode == null){
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOVEHICLECODE, vehicleCode);
            }


            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if(vehicleModel != null){
                model = commonSiteMemory.getVehicleModel(vehicleModel);
            }

            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
            if(vehicleInfo == null){
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOTFINDVEHICLE, vehicleCode);
            }
            vehicleTaskParamDTO.setVehicleTaskType(VehicleTaskType.RUN_TO_REST.toString());
            String customCode = customTaskService.getNormalTaskCustomCode(siteId,vehicleInfo.getId(),VehicleTaskType.RUN_TO_REST);
            if(customCode == null){
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOCUSTOMTASK, vehicleCode);
            }
            CustomTaskDTO customTaskDTO = new CustomTaskDTO();
            customTaskDTO.setCode(customCode);
            customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());

            customTaskDTO.setSiteId(siteId);

            Map<String,Object> params = new HashMap<>();
            params.put("vehicle",Arrays.asList(vehicleInfo.getId()));
            params.put("appoint_vehicle",true);
            if(!CollectionUtils.isEmpty(vehicleTaskParamDTO.getBackZone())){
                params.put("rest_type",ParamType.REST.toString()+"_"+ParamType.GROUP.toString());
                params.put("rest_target",vehicleTaskParamDTO.getBackZone());
            }
            customTaskDTO.setParams(params);
            try {
                VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                return new ResponseEntity<>(vehicleTask, HttpStatus.OK);
            }catch (Exception e){
                rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
                throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
            }

        } else {
            rmsLogService.warn(vehicleTaskParamDTO.getSiteId(), "不存在激活的地图。");
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOACTIVEMAP, siteId);
        }
    }

    /**
     * 小车回休息区
     *
     * @param vehicleTaskParamDTO
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/batchRest", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleTask> batchRest(@RequestBody VehicleTaskParamDTO vehicleTaskParamDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        //ThreadPoolExecutor threadPoolExecutor = new ThreadPoolExecutor(8, GlobalMemory.vehicleInfoMap.size(), 200L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(300));

        rmsLogService.debug(siteId,"小车批量回休息区组:{}",vehicleTaskParamDTO.getBackZone());
        List<String> backZone = vehicleTaskParamDTO.getBackZone();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if ("test".equalsIgnoreCase(vehicleTaskParamDTO.getDesc()) || "test1".equalsIgnoreCase(vehicleTaskParamDTO.getDesc())) {
            List<SysCell> rests = new ArrayList<>();
            Map<String, String> lmap = new HashMap<>();
            if(!CollectionUtils.isEmpty(backZone)){
                Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                for(String back : backZone){
                    List<String> results = commonSiteMemory.getResourceGroupMembersByCode(back);
                    if(!CollectionUtils.isEmpty(results)){
                        for (String id : results) {
                            SysCell cell = layout.getSysCellMap().get(id);;
                            rests.add(cell);
                            lmap.put(id, id);
                        }
                    }
                }
            }
            if ("test1".equalsIgnoreCase(vehicleTaskParamDTO.getDesc())) {
                // 使用Comparator定义排序规则
                Comparator<SysCell> pointComparator = Comparator.comparing(SysCell::calculateDistanceToCenter).reversed().thenComparing(SysCell::getX);

                // 对List进行排序
                Collections.sort(rests, pointComparator);

            } else if ("testy".equalsIgnoreCase(vehicleTaskParamDTO.getDesc())) {
                // 使用Comparator定义排序规则
                Comparator<SysCell> pointComparator = Comparator.comparing(SysCell::calculateDistanceToYe).thenComparing(SysCell::getY).reversed().thenComparing(SysCell::getX).reversed();

                // 对List进行排序
                Collections.sort(rests, pointComparator);
            } else if ("testtai".equalsIgnoreCase(vehicleTaskParamDTO.getDesc())) {
                // 使用Comparator定义排序规则
                Comparator<SysCell> pointComparator = Comparator.comparing(SysCell::calculateDistanceToTai).thenComparing(SysCell::getY).reversed();
                // 对List进行排序
                Collections.sort(rests, pointComparator);
            }  else {
                // 使用Comparator定义排序规则
                Comparator<SysCell> pointComparator = Comparator.comparing(SysCell::getX).thenComparing(SysCell::getY);

                // 对List进行排序
                Collections.sort(rests, pointComparator);
            }

            Map<String, String> usedVehicles = new HashMap<>();
            boolean hasVehicle = false;
            for (SysCell cell : rests) {
                hasVehicle = false;
                VehicleInfo selectVehicleInfo  = null;
                int distance = -1;
                for(VehicleInfo vehicleInfo : commonSiteMemory.getVehicleInfoMap().values()){
                    if(!siteId.equals(vehicleInfo.getSiteId())){
                        continue;
                    }
//                    if (cell.getLocationId().equals(vehicleInfo.getCurrentLocationId())) {
//                        hasVehicle = true;
//                        break;
//                    }
                    if (usedVehicles.containsKey(vehicleInfo.getId())) {
                        continue;
                    }
                    int newDis = Math.abs(vehicleInfo.getX() - cell.getX())*100 + Math.abs(vehicleInfo.getY() - cell.getY());
                    if (null == selectVehicleInfo) {
                        selectVehicleInfo = vehicleInfo;
                        distance = newDis;
                    } else if (distance > newDis) {
                        selectVehicleInfo = vehicleInfo;
                        distance = newDis;
                    }
                }
                if (hasVehicle) {
                    continue;
                }

                if (!usedVehicles.containsKey(selectVehicleInfo.getId())) {
                    CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                    customTaskDTO.setCode("run_test");
                    customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());

                    customTaskDTO.setSiteId(siteId);

                    Map<String,Object> params = new HashMap<>();
                    params.put("vehicleCode",Arrays.asList(selectVehicleInfo.getVehicleCode()));
                    params.put("appoint_vehicle",true);
                    if(!CollectionUtils.isEmpty(rests)){
                        params.put("target",cell.getLocationId());
                    }
                    customTaskDTO.setParams(params);
                    try {
                        rmsLogService.debug(siteId,"发送小车[{}]回休息区任务!",selectVehicleInfo.getVehicleCode());
                        customTaskService.runCustomTask(customTaskDTO);
                    }catch (Exception e){
                        rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
                    }
                }
                usedVehicles.put(selectVehicleInfo.getId(), selectVehicleInfo.getId());
            }
        } else {
            List<String> rests = new ArrayList<>();
            if(!CollectionUtils.isEmpty(backZone)){
                for(String back : backZone){
                    List<String> results = commonSiteMemory.getResourceGroupMembersByCode(back);
                    if(!CollectionUtils.isEmpty(results)){
                        rests.addAll(results);
                    }
                }
            }
            for(VehicleInfo vehicleInfo : commonSiteMemory.getVehicleInfoMap().values()){
                if(siteId.equals(vehicleInfo.getSiteId()) && (CollectionUtils.isEmpty(vehicleTaskParamDTO.getBackVehicles()) || vehicleTaskParamDTO.getBackVehicles().contains(vehicleInfo.getId()))){
    //                threadPoolExecutor.submit(()->{
    //
    //                });
                    CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                    customTaskDTO.setCode(VehicleTaskType.RUN_TO_REST.toString());
                    customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());

                    customTaskDTO.setSiteId(siteId);

                    Map<String,Object> params = new HashMap<>();
                    params.put("vehicle",Arrays.asList(vehicleInfo.getId()));
                    params.put("appoint_vehicle",true);
                    if(!CollectionUtils.isEmpty(rests)){
                        params.put("rest_target",rests);
                    }
                    customTaskDTO.setParams(params);
                    try {
                        rmsLogService.debug(siteId,"发送小车[{}]回休息区任务!",vehicleInfo.getVehicleCode());
                        customTaskService.runCustomTask(customTaskDTO);
                    }catch (Exception e){
                        rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
                    }
                }
            }
        }

        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 小车回安全区
     *
     * @param vehicleTaskParamDTO
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/runToSafety", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleTask> runToSafety(@RequestBody VehicleTaskParamDTO vehicleTaskParamDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleTaskParamDTO.setSiteId(siteId);
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        if (layout != null) {
            String vehicleCode = vehicleTaskParamDTO.getVehicleCode();
            String vehicleModel = vehicleTaskParamDTO.getVehicleModel();

            if(vehicleCode == null){
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOVEHICLECODE, vehicleCode);
            }

            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
            if(vehicleInfo == null){
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOTFINDVEHICLE, vehicleCode);
            }
            /*checkEmptyPodTargetCell(siteId,matrixMap,targetSysId,vehicleInfo,type);
            if (vehicleInfo.getCurrentLocationId().equals(targetSysId)) {
                throw new RMSException(ResultCode.FAILED.getCode(), "platform.exception.task.vehicleInTargetCell", vehicleCode);
            }*/
            vehicleTaskParamDTO.setVehicleTaskType(VehicleTaskType.RUN_TO_SAFETY_AREA.toString());
            String customCode = customTaskService.getNormalTaskCustomCode(siteId,vehicleInfo.getId(),VehicleTaskType.RUN_TO_SAFETY_AREA);
            if(customCode == null){
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOCUSTOMTASK, vehicleCode);
            }
            CustomTaskDTO customTaskDTO = new CustomTaskDTO();
            customTaskDTO.setCode(customCode);
            customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
            Map<String,Object> params = new HashMap<>();
            params.put("vehicle",Arrays.asList(vehicleInfo.getId()));
            params.put("appoint_vehicle",true);
            customTaskDTO.setSiteId(siteId);
            try {
                VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                return new ResponseEntity<>(vehicleTask, HttpStatus.OK);
            }catch (Exception e){
                rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
                throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
            }

        } else {
            rmsLogService.warn(vehicleTaskParamDTO.getSiteId(), "不存在激活的地图。");
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOACTIVEMAP, siteId);
        }
    }

    /**
     * 无视当前电量，尝试充电
     *
     * @param vehicleTaskParamDTO
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/tryToCharge", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleTask> tryToCharge(@RequestBody VehicleTaskParamDTO vehicleTaskParamDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String vehicleCode = vehicleTaskParamDTO.getVehicleCode();
        String vehicleModel = vehicleTaskParamDTO.getVehicleModel();
        AssertUtils.checkMandatoryFailed(vehicleCode, "vehicleCode");
        try {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode,vehicleModel);
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode, vehicleModel);
            VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
            if(vehicle == null || vehicleInfo == null || model == null){
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOTFINDVEHICLE, vehicleCode);
            }

            ChargingStrategy chargingStrategy = chargingStrategyService.getChargingStrategyByVehicle(siteId, vehicle, vehicleInfo);
            if(chargingStrategy == null ){
                List<ChargingStrategy> chargingStrategys = chargingStrategyService.getChargingStrategysByVehicleUniqueId(vehicle.getId(), siteId, vehicleInfo.getVehicleType());
                if (!CollectionUtils.isEmpty(chargingStrategys)){
                    chargingStrategy = chargingStrategys.get(0);
                }else{
                    String globalId = Util.createId(siteId, "GLOBAL");
                    chargingStrategy = commonSiteMemory.getChargingStrategyById(globalId);
                }
            }else {
                String globalId = Util.createId(siteId, "GLOBAL");
                chargingStrategy = commonSiteMemory.getChargingStrategyById(globalId);
            }
            //判断用的什么类型
            ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategy.getId());
            chargingStrategy.setChargingStrategyType(chargingStrategyType);
            VehicleChargeService vehicleChargeService = adapterVehicleService.getVehicleChargeService(model.getAdapterType(vehicle));
            VehicleTask vehicleTask = vehicleChargeService.createChargeTask(siteId,vehicleCode,vehicleModel,vehicleTaskParamDTO.getIsFullCharger(), chargingStrategy, true);
            return new ResponseEntity<>(vehicleTask, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 搬运货架
     *
     * @param vehicleTaskParamDTO
     * @throws Exception
     */
    @RequestMapping(value = "/carryLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleTask> carryPodToCell(@RequestBody VehicleTaskParamDTO vehicleTaskParamDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleTaskParamDTO.setSiteId(siteId);
        vehicleTaskParamDTO.setScene(scene);
        checkCarryLoadToCellReq(vehicleTaskParamDTO);
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        if(layout != null){
            String targetSysId = vehicleTaskParamDTO.getToLocationId();
            String vehicleCode = vehicleTaskParamDTO.getVehicleCode();
            String vehicleModel = vehicleTaskParamDTO.getVehicleModel();
            String vehicleUniqueId = null;
            String taskId = null;


            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

            if(vehicleCode != null && vehicleModel != null){
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
                if(vehicleInfo == null){
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOVEHICLECODE, vehicleCode);
                }
                vehicleUniqueId = vehicleInfo.getId();
            }
            String customCode = null;
            if(vehicleTaskParamDTO.getVehicleWait() != null && vehicleTaskParamDTO.getVehicleWait()){
                if(vehicleTaskParamDTO.getPutLoad() == null || vehicleTaskParamDTO.getPutLoad()){
                    customCode = "CARRY_LOAD_DOWN_WAIT";
                }else{
                    customCode = "CARRY_LOAD_WAIT";
                }
            }else{
                vehicleTaskParamDTO.setVehicleTaskType(VehicleTaskType.CARRY_LOAD.toString());
                customCode = customTaskService.getNormalTaskCustomCode(siteId,vehicleUniqueId,VehicleTaskType.CARRY_LOAD);
                if(customCode == null){
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOCUSTOMTASK, VehicleTaskType.CARRY_LOAD);
                }
            }

            CustomTaskDTO customTaskDTO = new CustomTaskDTO();
            customTaskDTO.setCode(customCode);
            customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
            Map<String,Object> params = new HashMap<>();
            if(vehicleUniqueId != null){
                params.put("vehicle",Arrays.asList(vehicleUniqueId));
                params.put("appoint_vehicle",true);
            }
            customTaskDTO.setSiteId(siteId);

            if(vehicleTaskParamDTO.getLoadType() != null){
                params.put("fetch_load",Util.createId(siteId,vehicleTaskParamDTO.getLoadType(),vehicleTaskParamDTO.getLoadCode()));
            }else{
                params.put("fetch_load",vehicleTaskParamDTO.getLoadCode());
            }
            params.put("fetch_load_type",ParamType.LOAD.toString());
            params.put("fetch_load_target_type","FROM_"+ParamType.LOAD);
            params.put("fetch_load_storage_type","FROM_"+ParamType.LOAD);

            if(targetSysId != null){
                params.put("put_target_type",ParamType.CELL.toString());
                params.put("put_target",targetSysId);
                params.put("put_storage_type","FROM_"+ParamType.TARGET);
            } else {
                params.put("put_target_type","FROM_"+ParamType.STORE);
                params.put("put_storage_type",ParamType.STORE);
                if(vehicleTaskParamDTO.getStorageId() != null && vehicleTaskParamDTO.getStorageType() != null){
                    Storage storage = commonSiteMemory.getStorageById(Util.createId(siteId,vehicleTaskParamDTO.getStorageType(),vehicleTaskParamDTO.getStorageId()));
                    if(storage == null){
                        rmsLogService.warn(siteId, "当前site没有储位[{}][{}]", vehicleTaskParamDTO.getSiteId(),vehicleTaskParamDTO.getStorageType());
                        throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOSTORAGE, vehicleTaskParamDTO.getSiteId(),vehicleTaskParamDTO.getStorageType());
                    }
                    params.put("put_storage",storage.getId());
                }
            }


            if(!CollectionUtils.isEmpty(vehicleTaskParamDTO.getBackZone())){
                params.put("back_zone_type",ParamType.CELL.toString()+"_"+ParamType.GROUP.toString());
                params.put("back_zone",new ArrayList<>(vehicleTaskParamDTO.getBackZone()));
            }
            customTaskDTO.setParams(params);
            VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
            if (vehicleTask != null) {
                taskId = vehicleTask.getTaskId();
            }
            return new ResponseEntity<>(vehicleTask, HttpStatus.OK);
        }else {
            rmsLogService.warn(vehicleTaskParamDTO.getSiteId(), "不存在激活的地图。");
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOACTIVEMAP, siteId);
        }
    }


    /**
     * 根据小车获取当前执行的任务
     *
     * @param vehicleCode
     * @return
     * @throws Exception
     */
    @GetMapping(value = "/getVehicleCurrentTask")
    public ResponseEntity<VehicleTask> getVehicleCurrentTask(@RequestParam String vehicleCode,@RequestParam String vehicleModel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecuteByVehicleCode(vehicleCode,vehicleModel);
        return new ResponseEntity<VehicleTask>(vehicleTask,HttpStatus.OK);
    }


    /**
     * 取消任务
     *
     * @param vehicleTaskDTO
     * @return
     * @throws Exception
     */
    @PostMapping(value = "/cancelTask")
    public ResponseEntity cancelTask(@RequestBody VehicleTaskDTO vehicleTaskDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleTaskDTO.setSiteId(siteId);
        vehicleTaskDTO.setIsForce(true);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //判断是否需要切换车辆做任务
        VehicleInfo vehicleInfo = null;
        if (vehicleTaskDTO.getSwitchingVehicle() != null && vehicleTaskDTO.getSwitchingVehicle()){
            rmsLogService.debug(siteId,"原任务取消，准备切换小车做任务");
            //有货架，重新设置货架位置
            List<String> taskIdList = vehicleTaskDTO.getTaskIdList();
            String taskId = taskIdList.get(0);
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
            if(vehicleTask == null){
                vehicleTask = taskService.getTaskById(taskId);
            }
            if(vehicleTask != null){
                vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel());
                rmsLogService.debug(siteId,"原任务Id[{}]",vehicleTask.getTaskId());
                if (!StringUtils.isEmpty(vehicleTaskDTO.getLoadLocationId())){
                    rmsLogService.debug(siteId,"设置货架到目标点[{}]",vehicleTaskDTO.getLoadLocationId());
                    String loadLocationId = vehicleTaskDTO.getLoadLocationId();
                    Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                    SysCell sysCell = layout.getSysCellMap().get(loadLocationId);
                    List<Load> loadList = new ArrayList<>();
                    List<String> loads = vehicleTask.getLoads();
                    if (!CollectionUtils.isEmpty(loads)){
                        for (String loadCode : loads){
                            List<Load> loadByLoadCode = commonSiteMemory.getLoadByLoadCode(loadCode);
                            loadList.addAll(loadByLoadCode);
                        }
                    }
                    if(!CollectionUtils.isEmpty(loadList)){
                        for (Load load : loadList){
                            load.setLocationId(loadLocationId);
                            String storageType = vehicleTaskDTO.getStorageType();
                            String StorageUniqueId = Util.createId(siteId, storageType,loadLocationId);
                            load.setStorageUniqueId(StorageUniqueId);
                            if(sysCell != null){
                                load.setAreaCode(sysCell.getAreaCode());
                            }
                        }
                        loadService.saveLoad(loadList, true,true,false,siteId);
                    }

                }
                //创建新的任务
                List<String> loads = vehicleTask.getLoads();
                String loadCode = null;
                if (!CollectionUtils.isEmpty(loads)){
                    loadCode = loads.get(0);
                }
                CustomTaskDTO customTaskDTO = vehicleTask.getCustomTaskDTO();
                customTaskDTO.setTaskId(null);
                String code = customTaskDTO.getCode();
                CustomTask customTask = customTaskService.getCustomTaskByCustomCode(siteId, code);
//                CustomTask customTask = customTaskRepository.findBysiteIdAndCode(siteId, code);
                Map<String, CustomAction> customPreActions = customTask.getCustomPreActions();
                if(!CollectionUtils.isEmpty(customPreActions)){
                    String loadVariable = null;
                    String targetCellVariable = null;
                    for(CustomAction customAction : customPreActions.values()){
                        TargetAction targetAction = customAction.getTargetAction();
                        if(targetAction == null){
                            continue;
                        }
                        Map<String, AppointResource> target = targetAction.getTarget();
                        AppointResource loadResource = target.get("LOAD");
                        AppointResource targetResource = target.get("TARGET");
                        if (loadResource != null && !loadResource.getType().contains("FROM")){ //从载具获取载具
                            List<String> variables = loadResource.getCode();
                            if (!CollectionUtils.isEmpty(variables)){
                                if(!variables.get(0).contains(".")){
                                    loadVariable = variables.get(0).substring(1);
                                }

                            }
                        } else if (targetResource != null && !targetResource.getType().contains("FROM")) {
                            List<String> variables = targetResource.getCode();
                            if (!CollectionUtils.isEmpty(variables)){
                                if(!variables.get(0).contains(".")){
                                    targetCellVariable = variables.get(0).substring(1);
                                }
                            }
                        }
                    }
                    rmsLogService.debug(siteId,"继续执行任务的前置任务货架变量Id[{}]",loadVariable);
                    Integer currentStepId = vehicleTask.getCurrentStepId();
                    customTaskDTO.setCurrentStep(currentStepId);
                    Map<String, Object> actualTarget = vehicleTask.getActualTarget();
                    Map<String, Object> oldTarget = new HashMap<>();
                    if(actualTarget != null){
                        for(String key : actualTarget.keySet()){
                            if(key.contains(".")){
                                continue;
                            }
                            String[] split = key.split("-");
                            String step = split[split.length -1];
                            boolean matches = step.matches("-?\\d+(\\.\\d+)?");
                            if(matches){
                                Integer taskStep = Integer.valueOf(step);
                                if(taskStep < currentStepId){
                                    oldTarget.put(key, actualTarget.get(key));
                                }
                            }
                        }
                    }
                    customTaskDTO.setActualTarget(oldTarget);
                    customTaskDTO.setLastTaskId(vehicleTask.getTaskId());
                    Map<String, Object> params = customTaskDTO.getParams();
                    if (loadVariable != null){
                        params.put(loadVariable, loadCode);
                        rmsLogService.debug(siteId,"替换的货架变量[{}], 货架号[{}]",loadVariable, loadCode);
                    }else if (targetCellVariable != null){
                        params.put(targetCellVariable, vehicleTaskDTO.getLoadLocationId());
                        rmsLogService.debug(siteId,"替换的货架变量[{}], 货架位置[{}]",loadVariable, loadCode);
                    }
                    VehicleTask newTask = customTaskService.runCustomTask(customTaskDTO);
                    rmsLogService.debug(siteId,"创建新的任务[{}]",Util.GSON.toJson(newTask));
                    //查找老的任务挂的订单号，把老的任务id替换掉
                    String oldTaskId = vehicleTask.getTaskId();
                    Map<String, TaskOrder> executeTaskOrderMap = commonSiteMemory.getExecuteTaskOrderMap();
                    Map<String, StationTask> stationTaskMap = commonSiteMemory.getStationTaskMap();
                    List<StationTask> stationTaskList = stationTaskMap.values().stream().filter(stationTask -> stationTask.getTaskIds() != null && stationTask.getTaskIds()
                            .containsValue(oldTaskId)).collect(Collectors.toList());
                    if (CollectionUtils.isEmpty(stationTaskList)){
                        List<TaskOrder> taskOrders = executeTaskOrderMap.values().stream().filter(taskOrder -> taskOrder.getTaskIds().contains(oldTaskId))
                                .collect(Collectors.toList());
                        if (!CollectionUtils.isEmpty(taskOrders)){
                            for (TaskOrder taskOrder : taskOrders){
                                //添加不是直接替换
                                List<String> taskIds = taskOrder.getTaskIds();
                                if(!CollectionUtils.isEmpty(taskIds)){
                                    int index = taskIds.indexOf(oldTaskId);
                                    if(index >= 0 && index < taskIds.size()){
                                        taskIds.set(index,newTask.getTaskId());
                                    }else{
                                        taskIds.add(newTask.getTaskId());
                                    }
                                    taskOrder.setTaskIds(taskIds);
                                }
                            }
                            taskOrderRepository.saveAll(taskOrders);
                        }
                    }else {
                        for (StationTask stationTask : stationTaskList){
                            Map<String, String> taskIds = stationTask.getTaskIds();
                            for (String customCodeStep : taskIds.keySet()){
                                taskIds.put(customCodeStep, newTask.getTaskId());
                            }
                        }
                        stationTaskRepository.saveAll(stationTaskList);
                    }
                }
            }
            if(vehicleInfo!=null){
                if(!StringUtils.isEmpty(vehicleInfo.getVehicleCode()) && !StringUtils.isEmpty(vehicleInfo.getVehicleModel())){
                    vehicleService.maintain(siteId,vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel(),true);
                }
            }
        }
        taskService.cancelTask(vehicleTaskDTO);
        //取消任务后看需不需要清除小车锁或者注销小车
        if (vehicleTaskDTO.getSwitchingVehicle() != null && vehicleTaskDTO.getSwitchingVehicle()){
            if (!StringUtils.isEmpty(vehicleTaskDTO.getReleaseResourceMode()) && vehicleInfo != null){
                boolean flag = true;
                String cancelTaskId = vehicleTaskDTO.getTaskIdList().get(0);
                String vehicleCurrentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                if (StringUtils.isEmpty(vehicleCurrentTaskId) || !vehicleCurrentTaskId.equals(cancelTaskId)){
                    rmsLogService.debug(siteId,"小车[{}]第一次判断身上有没有任务",vehicleInfo.getId());
                    flag = false;
                }
                while (flag){
                    cancelTaskId = vehicleTaskDTO.getTaskIdList().get(0);
                    vehicleCurrentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                    if (StringUtils.isEmpty(vehicleCurrentTaskId) || !vehicleCurrentTaskId.equals(cancelTaskId)){
                        rmsLogService.debug(siteId,"小车[{}]身上还有任务[{}],不能清除锁格或者注销小车",vehicleCurrentTaskId);
                        flag = false;
                    }
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }
                //调用清除小车锁格方法
                if (StringUtils.isEmpty(vehicleCurrentTaskId) || vehicleCurrentTaskId.equals(cancelTaskId)){
                    if ("removeLock".equals(vehicleTaskDTO.getReleaseResourceMode())){
                        rmsLogService.debug(siteId,"任务[{}]调用取消小车[{}]锁格",cancelTaskId,vehicleInfo.getId());
                        vehicleService.vehicleRemoveFromMap(siteId, vehicleInfo.getId());
                    } else if ("vehicleLogout".equals(vehicleTaskDTO.getReleaseResourceMode())) {
                        rmsLogService.debug(siteId,"准备注销小车[{}]",vehicleInfo.getId());
                        vehicleService.vehicleLogout(siteId,vehicleInfo.getVehicleModel(),Arrays.asList(vehicleInfo.getId()));
                    }
                }
            }else {
                rmsLogService.debug(siteId, "小车信息[{}]为空",Util.GSON.toJson(vehicleInfo));
            }
        }

        List<AlertCenter> saveList = new ArrayList<>();
        if(!CollectionUtils.isEmpty(vehicleTaskDTO.getTaskIdList())){
            vehicleTaskDTO.getTaskIdList().forEach(taskId->{
                AlertCenter alertCenter = alertCenterService.deleteAlertCenter(AlertType.TASK_ALERT,null,null,taskId,null, commonSiteMemory);
                if(null!= alertCenter){
                    alertCenter.setIsDismissed(true);
                    alertCenter.setUpdateTime(LocalDateTime.now());
                    alertCenter.setDismissedTime(LocalDateTime.now());
                    alertCenter.setDismissedUserName(UserThreadLocalManager.getUserName());
                    alertCenter.setUpdatedByUser(UserThreadLocalManager.getUserName());
                    saveList.add(alertCenter);
                    VehicleTask vehicleTask = taskRepository.findByTaskId(taskId);
                    if(vehicleTask!=null){
                        //判断如果任务对应的小车 不存在告警 则清除告警标记
                        Boolean b = commonSiteMemory.checkVehicleAlertCenter(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType());
                        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
                        if(b!=null && !b && vehicleWorkStatusDTO!=null){
                            vehicleWorkStatusDTO.setAlertItemLevel(null);
                        }
                    }
                }
                taskLogService.formatTaskLog(LogType.SYSTEM,taskId,null,null,null,null,null,
                        siteId, TaskLogConstant.CANCEL_LOG_ID,TaskLogConstant.CANCEL_LOG_NAME,null,UserThreadLocalManager.getUserName(),null,null,null, LogLevel.INFO);

                GlobalMemory.deleteDeviceTaskByTaskId(taskId);
                rmsLogService.trace(siteId,"删除任务[{}]关联设备任务",taskId);
            });
        }
        if(!CollectionUtils.isEmpty(saveList)){
            alertCenterRepository.saveAll(saveList);
        }
        return new ResponseEntity<VehicleTask>(HttpStatus.OK);
    }

    /**
     * 重制任务优先级
     * @return
     */
    @PostMapping(value = "/resetTaskPriority")
    public ResponseEntity resetTaskPriority(@RequestBody VehicleTaskParamDTO vehicleTaskParamDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String taskId = vehicleTaskParamDTO.getTaskId();
        if(taskId == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "修改任务优先级未传入任务id");
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(vehicleTaskParamDTO.getTaskId());
        if(vehicleTask != null){
            vehicleTask.setJobPriority(vehicleTaskParamDTO.getJobPriority());
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取任务类型
     * @return
     */
    @GetMapping(value = "/getTaskType")
    public ResponseEntity<Map<String,String>> getTaskType() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<CustomTask> customTasks = customTaskService.getAllCustomTaskBySiteId(siteId);
        customTasks.addAll(new ArrayList<>(GlobalMemory.customTaskMap.values()));
        Map<String,String> taskTypes = new HashMap<>();
        for (CustomTask vehicleTaskType : customTasks){
            if(!taskTypes.containsKey(vehicleTaskType.getCode())){
                String value = i18nService.getValueFromI18n(vehicleTaskType.getName());
                taskTypes.put(vehicleTaskType.getCode(), value);
            }
        }
        return new ResponseEntity(taskTypes,HttpStatus.OK);
    }

    /**
     * 查询任务排程池任务
     *
     * @return
     */
    @RequestMapping(value = "/getPipeLineTaskList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<VehicleTask>> getPipLineTaskList() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<VehicleTask> pipLineTaskList = taskService.getPipeLineTaskList(siteId);
            return new ResponseEntity(pipLineTaskList, HttpStatus.OK);
        }catch (Exception e){
            rmsLogService.error(siteId,"获取等待队列失败!失败原因:", Util.getExceptionInfo(e));
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 批量更新任务排程池内任务的优先级
     *
     * @param vehicleTaskDTO
     * @return
     */
    @RequestMapping(value = "/batchUpdatePipeLineTaskPriority", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchUpdatePipeLineTaskPriority(@RequestBody VehicleTaskDTO vehicleTaskDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleTaskDTO.setSiteId(siteId);
        taskService.batchUpdatePipeLineTaskPriority(vehicleTaskDTO);
        return new ResponseEntity(HttpStatus.OK);
    }


    /**
     * 查询执行任务
     *
     * @return
     */
    @RequestMapping(value = "/getExecutingTaskList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<VehicleTask>> getExecutingTaskList() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<VehicleTask> executeTaskList = taskService.getExecuteTasksList(siteId);

            /*List<TaskTimeDTO> taskTimeList = trafficService.getTaskNeedTime(siteId, null, null);
            if (CollectionUtils.isEmpty(taskTimeList)||CollectionUtils.isEmpty(list)){
                return list;
            }else {
                Map<String, TaskTimeDTO> taskTimeDTOMap = taskTimeList.stream().collect(Collectors.toMap(TaskTimeDTO::getRobotId, x -> x));
                Long time;
                TaskTimeDTO taskTimeDTO;
                for (AGVTask agvTask : list) {
                    taskTimeDTO = taskTimeDTOMap.get(agvTask.getCurrentRobotId());
                    if (taskTimeDTO!=null){
                        time = taskTimeDTO.getTaskNeedTime();
                        agvTask.setPredictEndTime(time);
                    }
                }
                return list;
            }*/
            return new ResponseEntity(executeTaskList,HttpStatus.OK);
        }catch (Exception e){
            rmsLogService.error(siteId,"获取执行队列失败,失败原因:",Util.getExceptionInfo(e));
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询任务详情（如果任务是充电任务，将充电记录也查出来封装返回出去）
     *
     * @param taskId
     * @return
     */
    @RequestMapping(value = "/vehicleTaskDetail", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleTaskDetailDTO> vehicleTaskDetail(@RequestParam String taskId) {
        AssertUtils.checkMandatoryFailed(taskId, "taskId");
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        VehicleTaskDetailDTO detailDTO = taskService.getTaskDetailDTO(siteId,taskId);

        return new ResponseEntity<>(detailDTO, HttpStatus.OK);
    }

    /**
     * 分页查询任务记录
     * @param param
     * @return
     */
    @RequestMapping(value = "/vehicleTaskInfo", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PageResponseData<VehicleTaskDataHistory>> vehicleTaskInfo(@RequestBody VehicleTaskSearchParam param) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AtomicReference<PageResponseData<VehicleTaskDataHistory>> pageResponseData = new AtomicReference<>();
        Util.executeTime(siteId,"vehicleTaskInfo",()->{
            try {
                param.setSiteId(siteId);
                pageResponseData.set(taskService.getVehicleTask(param));
            } catch (Exception e) {
                rmsLogService.apiError(param.getSiteId(), e, Util.getExceptionInfo(e));
                throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
            }
        });
        return new ResponseEntity<>(pageResponseData.get(), HttpStatus.OK);
    }

    /**
     * 根据id删除历史任务
     * @param ids
     * @return
     */
    @RequestMapping(value = "/deleteHistoryTask", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteHistoryTask(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            taskService.deleteHistoryTaskByIds(ids);
            return new ResponseEntity(ids, HttpStatus.OK);
        }catch(Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 检查任务的目标点
     *
     * @param layout
     * @param targetSysId
     */
    private boolean checkEmptyPodTargetCell(Integer siteId, Layout layout, String targetSysId, VehicleInfo vehicleInfo) {

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //检测点位是否存在
        SysCell sysCell = layout.getSysCellMap().get(targetSysId);
        if (sysCell == null) {
            rmsLogService.warn(siteId, "vehicleCode[{}]不能到达目标点Cell[{}],该点不存在", vehicleInfo.getVehicleCode(), targetSysId);
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_NOPOINTINMAP, vehicleInfo.getVehicleCode(), targetSysId);
        }

        //获取所有不是该vehicle指定的临时不可走点
        List<String> tempLockCellId = null;
        if (StringUtils.isEmpty(vehicleInfo.getVehicleCode())) {
            Set<String> temporaryLockCells = commonSiteMemory.getAllTemporaryLockCellsBySiteId();
            tempLockCellId = new ArrayList<>(temporaryLockCells);
        } else {
            tempLockCellId = commonSiteMemory.getTemporaryLockCellsWhichNotLockedByVehicle(vehicleInfo);
        }

        if (tempLockCellId.contains(sysCell.getLocationId())) {
            rmsLogService.warn(siteId, "vehicleCode[{}]不能到达目标点Cell[{}],该位置为临时不可走点", vehicleInfo.getVehicleCode(), targetSysId);
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_TASK_TEMPORARILYPOINT, vehicleInfo.getVehicleCode(), targetSysId);
        }

        return true;
    }

    /**
     * 暂停任务
     * @param taskId
     * @return
     */
    @GetMapping(value = "/pauseTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity pauseTask(@RequestParam String taskId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if(!StringUtils.isEmpty(taskId)){
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            siteMemory.getPauseTaskMap().add(taskId);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 恢复暂停任务
     * @param resumeTaskDTO
     * @return
     */
    @PostMapping(value = "/resumePauseTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity resumePauseTask(@RequestBody ResumeTaskDTO resumeTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(resumeTaskDTO.getTaskId() == null && resumeTaskDTO.getLoadCode() == null && resumeTaskDTO.getVehicleCode() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "任务Id，小车Id和载具Id不能都为空");
        }
        String taskId = null;
        if (resumeTaskDTO.getTaskId() != null){
            VehicleTask taskFromExecute = siteMemory.getTaskFromExecute(resumeTaskDTO.getTaskId());
            if (taskFromExecute != null){
                taskId = resumeTaskDTO.getTaskId();
            }else{
                throw new RMSException(ResultCode.FAILED.getCode(), "当前系统任务[{}]不在执行!",resumeTaskDTO.getTaskId());
            }
        }
        if (resumeTaskDTO.getVehicleCode() != null){
            VehicleTask currentTask = siteMemory.getTaskFromExecuteByVehicleCode(resumeTaskDTO.getVehicleCode(), resumeTaskDTO.getVehicleModel());
            if (currentTask != null){
                taskId = currentTask.getTaskId();
            }else{
                throw new RMSException(ResultCode.FAILED.getCode(), "当前系统小车[{}]任务不存在!",resumeTaskDTO.getVehicleCode());
            }
        }

        if (resumeTaskDTO.getLoadCode() != null && resumeTaskDTO.getLoadType() != null){
            VehicleTask currentTask = siteMemory.getExecuteTaskByLoadId(resumeTaskDTO.getLoadCode(),resumeTaskDTO.getLoadType());
            if (currentTask != null){
                taskId = currentTask.getTaskId();
            }else{
                throw new RMSException(ResultCode.FAILED.getCode(), "当前系统载具[{}]任务不存在!",resumeTaskDTO.getLoadCode());
            }
        }
        taskService.resumePauseTask(siteId,taskId);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 释放任务
     * @param resumeTaskDTO
     * @return
     */
    @PostMapping(value = "/release", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity release(@RequestBody ResumeTaskDTO resumeTaskDTO){
        return resumePauseTask(resumeTaskDTO);
    }

    /**
     * 查询暂停任务列表
     *
     * @return
     */
    @GetMapping(value = "/getPauseTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<EventMessageDTO>> getPauseTask(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<EventMessageDTO> pathActionTasks = new ArrayList<>();
        if (commonSiteMemory != null){
            Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
            Iterator<Map.Entry<String, PathActionTask>> taskIterator = pathActionTaskMap.entrySet().iterator();
            while (taskIterator.hasNext()) {
                Map.Entry<String, PathActionTask> taskEntry = taskIterator.next();
                if (null != taskEntry && null != taskEntry.getValue()) {
                    PathActionTask pathActionTask = taskEntry.getValue();
                    if (TaskStatus.Pause.equals(pathActionTask.getTaskStatus())) {
                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(pathActionTask.getVehicleUniqueId());
                        if(vehicleInfo != null){
                            EventMessageDTO eventMessageDTO = new EventMessageDTO();
                            eventMessageDTO.setEventType(EventType.PAUSE_EVENT);
                            eventMessageDTO.setTaskId(pathActionTask.getTaskId());
                            VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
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
                                        if(eventMessageDTO.getLoadAngle() == null && container.getLoadAngle() != null){
                                            loadAngel.put(container.getLoadCode(),container.getLoadAngle());
                                        }
                                    }
                                }
                                eventMessageDTO.setLoadCodes(loadCodes);
                                eventMessageDTO.setLoadAngle(loadAngel);
                            }
                            Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                            Map<String, Station> stationMap = MatrixMapUtil.getStationByStopLocationId(layout,vehicleInfo.getCurrentLocationId());
                            if(!CollectionUtils.isEmpty(stationMap)){
                                Station station = new ArrayList<>(stationMap.values()).get(0);
                                eventMessageDTO.setStationCode(station.getCode());
                            }
                            pathActionTasks.add(eventMessageDTO);
                        }
                    }
                }
            }
        }
        return new ResponseEntity(pathActionTasks, HttpStatus.OK);
    }

    private void checkCarryLoadToCellReq(VehicleTaskParamDTO vehicleTaskParamDTO) throws RMSException {
        AssertUtils.checkMandatoryFailed(vehicleTaskParamDTO, "vehicleTaskParamDTO");
        AssertUtils.checkMandatoryFailed(vehicleTaskParamDTO.getSiteId(), "siteId");
        AssertUtils.checkSiteIdIsValid(vehicleTaskParamDTO.getSiteId(),vehicleTaskParamDTO.getScene());
        AssertUtils.checkMandatoryFailed(vehicleTaskParamDTO.getLoadCode(), "loadCode");
        AssertUtils.checkMandatoryFailed(vehicleTaskParamDTO.getLoadType(), "loadType");
    }

    /**
     * 获取等待和执行的任务
     * @return
     */
    @GetMapping(value = "/getTaskPool", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<TaskPoolDTO>> getTaskPool(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            List<TaskPoolDTO> taskPool = taskService.getTaskPool(siteId);
            return new ResponseEntity(taskPool, HttpStatus.OK);
        }catch(Exception e){
            rmsLogService.error(siteId,"获取任务池任务失败,失败原因:[{}]",Util.getExceptionInfo(e));
            throw  new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMS_EXCEPTION_TASK_POOL_FAIL);
        }
    }

    /**
     * 等待队列的任务未执行原因
     *
     * @return
     */
    @GetMapping(value = "/getTaskFailedReasonById", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, VehicleTaskPrepare>> getTaskFailedReasonById(@RequestParam String taskId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        Map<String, VehicleTaskPrepare> vehicleTaskPrepareMap;
        try {
            String scene = SiteIdThreadLocalManager.getScene();
            AssertUtils.checkUserSiteAuth(siteId,scene);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            vehicleTaskPrepareMap = taskFailedReasonService.getTaskFailedReasonById(commonSiteMemory,taskId);
        }catch(Exception e){
            rmsLogService.error(siteId,"获取任务池任务失败,失败原因:[{}]",Util.getExceptionInfo(e));
            throw  new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMS_EXCEPTION_TASK_POOL_FAIL);
        }
        return new ResponseEntity(vehicleTaskPrepareMap, HttpStatus.OK);
    }

    /**
     * 改变自定义任务参数
     * @param customTaskDTO
     * @return
     */
    @PostMapping(value = "/changeTaskParams", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity changeTaskParams(@RequestBody CustomTaskDTO customTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        taskService.changeTaskParams(siteId,customTaskDTO.getTaskId(),customTaskDTO.getParams());
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 任务重算
     * @param reExecuteTaskDTO
     * @return
     */
    @PostMapping(value = "/reExecuteTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity reExecuteTask(@RequestBody ResumeTaskDTO reExecuteTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if(reExecuteTaskDTO != null && reExecuteTaskDTO.getTaskId() != null && reExecuteTaskDTO.getVehicleCode() != null && reExecuteTaskDTO.getVehicleModel() != null){
            trafficLockService.reExecuteTaskForLogin(siteId,Util.createId(reExecuteTaskDTO.getVehicleModel(),reExecuteTaskDTO.getVehicleCode()),reExecuteTaskDTO.getTaskId());
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取任务的资源使用情况
     * @return
     */
    @GetMapping(value = "/getTaskCurrentUse", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TaskResourceDTO> getTaskCurrentUse(@RequestParam String taskId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            TaskResourceDTO taskResourceDTO = taskService.getTaskCurrentUse(siteId,taskId);
            return new ResponseEntity<>(taskResourceDTO, HttpStatus.OK);
        }catch(Exception e){
            rmsLogService.error(siteId,"获取任务使用资源情况失败,失败原因:[{}]",Util.getExceptionInfo(e));
            throw e;
        }
    }

    /**
     * 查询小车任务实时交互数据
     *
     * @param vehicleCode
     * @param vehicleType
     * @param taskId
     * @return
     */
    @GetMapping("/getVehicleInteractiveData/{vehicleCode}/{vehicleType}/{taskId}")
    public ResponseEntity<VehicleTaskInteractiveData> getVehicleInteractiveData(@PathVariable("vehicleCode") String vehicleCode,
                                                                                @PathVariable("vehicleType") String vehicleType,
                                                                                @PathVariable("taskId") String taskId) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleType) || StringUtils.isEmpty(taskId)) {
            rmsLogService.warn(siteId,"getVehicleInteractiveData parameter is null: vehicle[{}], "
                            + "vehicleType[{}], taskId[{}]", vehicleCode, vehicleType, taskId);
            return new ResponseEntity<>(HttpStatus.OK);
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            String key = siteId + Constant.HYPHEN + vehicleType + Constant.HYPHEN + vehicleCode;
            VehicleTaskInteractiveData vehicleTaskInteractiveData = commonSiteMemory.getInteractiveData(key);
            if (taskId.endsWith(vehicleTaskInteractiveData.getTaskId())) {
                return new ResponseEntity<>(vehicleTaskInteractiveData, HttpStatus.OK);
            }
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @GetMapping("/getTaskStrategyValue")
    public Map<String,Object> getTaskStrategyValue(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        return null;
    }
}

