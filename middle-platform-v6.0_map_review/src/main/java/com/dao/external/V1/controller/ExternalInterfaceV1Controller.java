package com.dao.external.V1.controller;

import com.dao.common.BaseResult;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.external.V1.dto.*;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadRepository;
import com.dao.load.LoadService;
import com.dao.load.LoadSpecificationRepository;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.orderpool.LoadOrderDTO;
import com.dao.orderpool.TaskOrderService;
import com.dao.resource.service.ResourceGroupService;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.sorting.GoodsBindService;
import com.dao.station.PdaStationTaskDTO;
import com.dao.station.StationService;
import com.dao.storage.StorageRepository;
import com.dao.storage.StorageService;
import com.dao.sysaction.SystemActionDispatcher;
import com.dao.sysaction.dto.EventCallBackDTO;
import com.dao.task.TaskRepository;
import com.dao.task.TaskService;
import com.dao.task.dto.PathTaskDTO;
import com.dao.task.dto.TaskPoolDTO;
import com.dao.task.dto.VehicleTaskDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleDetailDTO;
import com.dao.vehicle.dto.VehicleMoveOutDTO;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.AbstractServiceImpl;
import com.dao.vehicle.service.VehicleService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 对外接口（版本1）
 */
@RestController
@RequestMapping("/dao/interface/{version}")
@Slf4j
public class ExternalInterfaceV1Controller {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TaskService taskService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private AbstractServiceImpl abstractService;

    @Autowired
    private LoadService loadService;
    
    @Autowired
    private LoadRepository loadRepository;

    @Autowired
    private StorageRepository storageRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private StorageService storageService;

    @Autowired
    private SystemActionDispatcher systemActionDispatcher;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private LoadSpecificationRepository loadSpecificationRepository;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StationService stationService;

    @Autowired
    private GoodsBindService goodsBindService;

    @Autowired
    private TaskOrderService taskOrderService;

    @Autowired
    private VehicleService vehicleService;

    /**
     * 任务查询
     * 根据任务Id获取任务详情 <br>
     * 请求示例：/dao/interface/V1/getTaskDetailByTaskId?taskId=6061bd2293800c388c8d6b49
     * @param taskId 任务Id
     * @return
     */
    @RequestMapping(value = "/getTaskDetailByTaskId", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<TaskDTO> getTaskDetailByTaskId(@RequestParam String taskId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = siteMemory.getTaskFromPipelineByTaskId(taskId);
        if(vehicleTask == null){
            vehicleTask = siteMemory.getTaskFromExecute(taskId);
        }
        if (vehicleTask == null){
            vehicleTask = taskService.getTaskById(taskId);
        }
        if (vehicleTask == null) {
            vehicleTask = taskService.getTaskHistoryById(taskId);
            if(vehicleTask == null){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.task.taskNotExist",taskId);
            }
        }
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setTaskId(vehicleTask.getTaskId());
        taskDTO.setTaskStatus(vehicleTask.getTaskStatus().toString());
        taskDTO.setCustomName(vehicleTask.getCustomName());
        taskDTO.setCreateTime(vehicleTask.getCreateTime());
        taskDTO.setUpdateTime(vehicleTask.getUpdateTime());
        taskDTO.setOrderNumber(vehicleTask.getOrderId());
        taskDTO.setJobPriority(vehicleTask.getJobPriority());
        Map<Integer, Map<String, PathTaskDTO>> vehicleStepTaskList = vehicleTask.getVehicleStepTasks();
        Map<String, List<String>> loadIds = vehicleTask.getLoadIds();
        Map<String, List<String>> storeCellIds = vehicleTask.getStoreCellIds();
        List<SubTaskDTO> subTaskDTOS = new ArrayList<>();
        SubTaskDTO subTaskDTO;
        if (!CollectionUtils.isEmpty(vehicleStepTaskList)){
            for (Integer taskIndex : vehicleStepTaskList.keySet()){
                Map<String, PathTaskDTO> stringPathActionTaskMap = vehicleStepTaskList.get(taskIndex);
                for (String customCode : stringPathActionTaskMap.keySet()){
                    subTaskDTO = new SubTaskDTO();
                    PathTaskDTO pathActionTask = stringPathActionTaskMap.get(customCode);
                    subTaskDTO.setTaskStatus(pathActionTask.getTaskStatus().toString());
                    subTaskDTO.setCreateTime(pathActionTask.getCreateTime());
                    subTaskDTO.setUpdateTime(pathActionTask.getUpdateTime());
                    subTaskDTO.setTargetLocationId(pathActionTask.getTargetLocationId());
                    String loadMapKey = customCode + "-" +taskIndex;
                    List<String> loads = loadIds.get(loadMapKey);
                    subTaskDTO.setLoads(loads);
                    List<String> storages = storeCellIds.get(customCode);
                    subTaskDTO.setStorages(storages);
                    subTaskDTOS.add(subTaskDTO);
                }
            }
        }
        taskDTO.setSubTaskList(subTaskDTOS);
        List<TaskPoolDTO> taskPoolList = taskService.getTaskPool(siteId);
        TaskPoolDTO taskPoolDTO = taskPoolList.stream().filter(taskPool -> taskId.equals(taskPool.getTaskId())).findFirst().orElse(null);
        if(!ObjectUtils.isEmpty(taskPoolDTO)){
            Map<String, VehicleTaskPrepare> vehicleTaskPrepares = taskPoolDTO.getVehicleTaskPrepares();
            if (!CollectionUtils.isEmpty(vehicleTaskPrepares)){
                List<TaskFailedDTO> taskFailedDTOList = new ArrayList<>();
                TaskFailedDTO taskFailedDTO;
                for (String vehicleUniqueId : vehicleTaskPrepares.keySet()){

                    VehicleTaskPrepare vehicleTaskPrepare = vehicleTaskPrepares.get(vehicleUniqueId);
                    for(Map.Entry<String,String> entry:vehicleTaskPrepare.getFailedReasonKeys().entrySet()){
                        String key = entry.getKey();
                        String value = entry.getValue();
                        List<String> params = vehicleTaskPrepare.getFailedReasonParams().get(key);
                        String translateValue = i18nService.getValueFromI18nByLanguage(value, UserThreadLocalManager.getUserLanguage());
                        if(translateValue != null){
                            if(CollectionUtils.isEmpty(params)){
                                params = new ArrayList<>();
                            }
                            List<String> reasonParam = new ArrayList<>();
                            for(String param: params){
                                String translateParam = i18nService.getValueFromI18nByLanguage(param, UserThreadLocalManager.getUserLanguage());
                                if(translateParam == null){
                                    translateParam = "";
                                }
                                reasonParam.add(translateParam);
                            }
                            FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
                            taskFailedDTO = new TaskFailedDTO();
                            taskFailedDTO.setVehicleUniqueId(vehicleUniqueId);
                            taskFailedDTO.setTaskFailedReason(ft.getMessage());
                            taskFailedDTOList.add(taskFailedDTO);
                        }
                    }
                }
                taskDTO.setTaskFailedReasonList(taskFailedDTOList);
            }
        }
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(), taskDTO);
    }

    /**
     * 任务取消
     * 取消生成的任务<br>
     * 请求示例:<br>
     * { <br>
     *  "taskId":"6061bd2293800c388c8d6b49", <br>
     *  "isWaitVehicleReply":true,<br>
     *  "isDeleteNew":true<br>
     * }<br>
     * @param cancelTaskDTO
     * @return
     */
    @RequestMapping(value = "/cancelTasks", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<String> cancelTask(@RequestBody CancelTaskDTO cancelTaskDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String taskId = cancelTaskDTO.getTaskId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
        if (vehicleTask == null) {
            //在执行队列看一下
            vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
            if (vehicleTask == null) {
                //执行队列没有则找数据库
                vehicleTask = taskRepository.findByTaskId(taskId);
            }
            if (vehicleTask == null) {
                return new BaseResult<>(ResultCode.FAILED.getCode(), i18nService.getValueFromI18n("platform.external.interface.taskNotFount"), cancelTaskDTO.getTaskId());
            }
            VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
            vehicleTaskDTO.setTaskIdList(Arrays.asList(cancelTaskDTO.getTaskId()));
            vehicleTaskDTO.setIsForce(cancelTaskDTO.getIsWaitVehicleReply());
            vehicleTaskDTO.setSiteId(siteId);
            taskService.cancelTask(vehicleTaskDTO);
            taskLogService.formatTaskLog(LogType.SYSTEM,taskId,null,null,null,null,null,
                    siteId, TaskLogConstant.CANCEL_LOG_ID,TaskLogConstant.CANCEL_LOG_NAME,null,UserThreadLocalManager.getUserName(),null,null,null, LogLevel.INFO);
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), i18nService.getValueFromI18n("platform.external.interface.cancelSuccess"), cancelTaskDTO.getTaskId());
        } else {
            if (!TaskStatus.New.equals(vehicleTask.getTaskStatus())) {
                return new BaseResult<>(ResultCode.FAILED.getCode(), i18nService.getValueFromI18n("platform.external.interface.taskNotNew"), cancelTaskDTO.getTaskId());
            }
            VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
            vehicleTaskDTO.setTaskIdList(Arrays.asList(cancelTaskDTO.getTaskId()));
            vehicleTaskDTO.setIsForce(cancelTaskDTO.getIsWaitVehicleReply());
            vehicleTaskDTO.setSiteId(siteId);
            vehicleTaskDTO.setTaskIsNew(true);
            taskService.cancelTask(vehicleTaskDTO);
            taskLogService.formatTaskLog(LogType.SYSTEM,taskId,null,null,null,null,null,
                    siteId, TaskLogConstant.CANCEL_LOG_ID,TaskLogConstant.CANCEL_LOG_NAME,null,UserThreadLocalManager.getUserName(),null,null,null, LogLevel.INFO);
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), i18nService.getValueFromI18n("platform.external.interface.cancelSuccess"), cancelTaskDTO.getTaskId());
        }
    }

    /**
     * 任务恢复
     * 恢复暂停的任务(taskId和vehicleCode、vehicleModel以及loadCode、loadType，三种恢复方式传一种即可)<br>
     * 请求示例:<br>
     * {<br>
     * "taskId":"6061bd2293800c388c8d6b49"<br>
     * "vehicleCode":"23",<br>
     * "vehicleModel":"latent",<br>
     * "loadCode":"1",<br>
     * "loadType":"LOAD_TYPE_LatentJackingLoadType"<br>
     * }<br>
     * @param recoveryTaskDTO
     * @return
     */
    @RequestMapping(value = "/recoveryTask", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult recoveryTask(@RequestBody RecoveryTaskDTO recoveryTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        EventCallBackDTO eventCallBackDTO = new EventCallBackDTO();
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (recoveryTaskDTO.getTaskId() != null){
            VehicleTask vehicleTask = siteMemory.getTaskFromExecute(recoveryTaskDTO.getTaskId());
            if (vehicleTask == null){
                return new BaseResult(ResultCode.FAILED.getCode(), i18nService.getValueFromI18n("platform.external.interface.taskNotInExecute"));
            }
        }
        if (recoveryTaskDTO.getVehicleCode() != null && recoveryTaskDTO.getVehicleModel() != null){
            Vehicle vehicle = siteMemory.getVehicleByVehicleCode(recoveryTaskDTO.getVehicleCode(), recoveryTaskDTO.getVehicleModel());
            eventCallBackDTO.setVehicleCode(recoveryTaskDTO.getVehicleCode());
            eventCallBackDTO.setVehicleModel(vehicle.getVehicleModel());
        }
        eventCallBackDTO.setTaskId(recoveryTaskDTO.getTaskId());
        eventCallBackDTO.setLoadCode(recoveryTaskDTO.getLoadCode());
        eventCallBackDTO.setLoadType(recoveryTaskDTO.getLoadType());
        String recoveryJson = Util.GSON.toJson(eventCallBackDTO);
        systemActionDispatcher.sysEventHandler(SiteIdThreadLocalManager.getSiteId(), "PauseAction", recoveryJson);
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
    }

    /**
     * 任务释放
     * 释放工作站任务(taskId和vehicleCode、vehicleModel以及loadCode、loadType，三种释放方式传一种即可)<br>
     * 请求示例:<br>
     * {<br>
     * "taskId":"6061bd2293800c388c8d6b49"<br>
     * "vehicleCode":"23",<br>
     * "vehicleModel":"latent",<br>
     * "loadCode":"1",<br>
     * "loadType":"LOAD_TYPE_LatentJackingLoadType"<br>
     * }<br>
     * @param recoveryTaskDTO
     * @return
     */
    @RequestMapping(value = "/releaseTask", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult releaseTask(@RequestBody RecoveryTaskDTO recoveryTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        EventCallBackDTO eventCallBackDTO = new EventCallBackDTO();
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (recoveryTaskDTO.getTaskId() != null){
            VehicleTask vehicleTask = siteMemory.getTaskFromExecute(recoveryTaskDTO.getTaskId());
            eventCallBackDTO.setVehicleCode(vehicleTask.getCurrentVehicleCode());
            eventCallBackDTO.setVehicleModel(vehicleTask.getVehicleModel());
        }else {
            eventCallBackDTO.setVehicleCode(recoveryTaskDTO.getVehicleCode());
            eventCallBackDTO.setVehicleModel(recoveryTaskDTO.getVehicleModel());
        }
        eventCallBackDTO.setTaskId(recoveryTaskDTO.getTaskId());
        eventCallBackDTO.setLoadCode(recoveryTaskDTO.getLoadCode());
        eventCallBackDTO.setLoadType(recoveryTaskDTO.getLoadType());
        String recoveryJson = Util.GSON.toJson(eventCallBackDTO);
        systemActionDispatcher.sysEventHandler(SiteIdThreadLocalManager.getSiteId(), "PauseAction", recoveryJson);
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
    }

    /**
     * 车辆查询
     * 根据小车Id获取小车的信息<br>
     * 请求示例：/dao/interface/V1/getVehicleById?vehicleCode=1&vehicleType=latent
     * @param vehicleCode 车辆id
     * @param vehicleModel 车辆模型
     * @return
     */
    @RequestMapping(value = "/getVehicleByCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<com.dao.external.V1.dto.VehicleDetailDTO> getVehicleByVehicleCode(@RequestParam String vehicleCode, @RequestParam String vehicleModel){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            VehicleDetailDTO vehicleDetail = abstractService.getVehicleDetailByVehicleCode(siteId, vehicleCode, vehicleModel);
            VehicleInfo vehicleInfo = vehicleDetail.getVehicleInfo();
            Vehicle vehicle = vehicleDetail.getVehicle();
            VehicleWorkStatusDTO vehicleWorkStatusDTO = vehicleDetail.getVehicleWorkStatusDTO();
            com.dao.external.V1.dto.VehicleDetailDTO vehicleDetailDTO =  new com.dao.external.V1.dto.VehicleDetailDTO();
            vehicleDetailDTO.setBattery(vehicleInfo.getBattery());
            vehicleDetailDTO.setBrand(vehicle.getBrand());
            List<Container> containers = vehicleInfo.getContainers();
            List<String> loadNames = containers.stream().map(Container::getLoadTypeName).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(loadNames)){
                vehicleDetailDTO.setContainers(loadNames);
            }
            vehicleDetailDTO.setDirection(vehicleInfo.getDirection());
            vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
            vehicleDetailDTO.setVehicleModel(vehicle.getVehicleModel());
            vehicleDetailDTO.setAutoCharge(vehicle.getAutoCharge());
            vehicleDetailDTO.setBatteryTemperature(vehicleInfo.getBatteryTemperature());
            vehicleDetailDTO.setBatteryVoltage(vehicleInfo.getBatteryVoltage());
            vehicleDetailDTO.setCurrentLocationId(vehicleInfo.getCurrentLocationId());
            vehicleDetailDTO.setIsMaintain(vehicle.getMaintain());
            vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
            vehicleDetailDTO.setVehicleStatus(vehicleWorkStatusDTO.getVehicleStatus());
            List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.VEHICLE.toString(),vehicle.getId(),siteId);
            List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
            vehicleDetailDTO.setResourceGroupNames(groupNames);
            vehicleDetailDTO.setAdapterTaskStatus(vehicleInfo.getAdapterTaskStatus());
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),vehicleDetailDTO);
        }
        return  new BaseResult<>(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc());
    }

    /**
     * 所有车辆查询
     * 查询当前site的所有小车信息
     * @return
     */
    @RequestMapping(value = "/getVehicles", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<com.dao.external.V1.dto.VehicleDetailDTO>> getAllVehicleInfo(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
            List<VehicleInfo> vehicleInfoList = vehicleInfoMap.values().stream().filter(vehicleInfo -> siteId.equals(vehicleInfo.getSiteId())).collect(Collectors.toList());
            List<com.dao.external.V1.dto.VehicleDetailDTO> vehicleDetailDTOList = new ArrayList<>();
            com.dao.external.V1.dto.VehicleDetailDTO vehicleDetailDTO;
            for (VehicleInfo info : vehicleInfoList){
                VehicleDetailDTO vehicleDetail = abstractService.getVehicleDetailByVehicleCode(siteId, info.getVehicleCode(), info.getVehicleModel());
                VehicleInfo vehicleInfo = vehicleDetail.getVehicleInfo();
                Vehicle vehicle = vehicleDetail.getVehicle();
                VehicleWorkStatusDTO vehicleWorkStatusDTO = vehicleDetail.getVehicleWorkStatusDTO();
                vehicleDetailDTO =  new com.dao.external.V1.dto.VehicleDetailDTO();
                vehicleDetailDTO.setBattery(vehicleInfo.getBattery());
                vehicleDetailDTO.setBrand(vehicle.getBrand());
                List<Container> containers = vehicleInfo.getContainers();
                List<String> loadNames = containers.stream().map(Container::getLoadTypeName).collect(Collectors.toList());
                if (!CollectionUtils.isEmpty(loadNames)){
                    vehicleDetailDTO.setContainers(loadNames);
                }
                vehicleDetailDTO.setDirection(vehicleInfo.getDirection());
                vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
                vehicleDetailDTO.setVehicleModel(vehicle.getVehicleModel());
                vehicleDetailDTO.setAutoCharge(vehicle.getAutoCharge());
                vehicleDetailDTO.setBatteryTemperature(vehicleInfo.getBatteryTemperature());
                vehicleDetailDTO.setBatteryVoltage(vehicleInfo.getBatteryVoltage());
                vehicleDetailDTO.setCurrentLocationId(vehicleInfo.getCurrentLocationId());
                vehicleDetailDTO.setIsMaintain(vehicle.getMaintain());
                vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
                vehicleDetailDTO.setVehicleStatus(vehicleWorkStatusDTO.getVehicleStatus());
                List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.VEHICLE.toString(),vehicle.getId(),siteId);
                List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
                vehicleDetailDTO.setResourceGroupNames(groupNames);
                vehicleDetailDTO.setAdapterTaskStatus(vehicleInfo.getAdapterTaskStatus());
                vehicleDetailDTOList.add(vehicleDetailDTO);
            }
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(), vehicleDetailDTOList);
        }
        return  new BaseResult<>(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc());
    }

    /**
     * 载具查询
     * 根据载具Id查询载具信息<br>
     * 请求示例：/dao/interface/V1/getLoadById?id=6061bd2293800c388c8d6b49
     * @param id
     * @return
     */
    @RequestMapping(value = "/getLoadById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<LoadInformationDTO> getLoadInformation(@RequestParam String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Load byLoadId = loadRepository.findByIdAndSiteId(id, siteId);
        if (byLoadId == null){
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),"platform.external.interface.loadNotFount");
        }
        LoadInformationDTO loadInformationDTO = new LoadInformationDTO();
        LoadSpecification loadSpecification = loadSpecificationRepository.findBySiteIdAndCode(siteId, byLoadId.getLoadSpecificationCode());
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LoadType loadType = commonSiteMemory.getLoadType(loadSpecification.getLoadTypeCode());
        loadInformationDTO.setLoadTypeName(i18nService.getValueFromI18n(loadType.getName()));
        loadInformationDTO.setLoadCode(byLoadId.getLoadCode());
        loadInformationDTO.setAngle(byLoadId.getAngle());
        loadInformationDTO.setDisabled(byLoadId.getDisabled());
        loadInformationDTO.setLength(loadSpecification.getLength());
        loadInformationDTO.setWidth(loadSpecification.getWidth());
        loadInformationDTO.setHeight(loadSpecification.getHeight());
        loadInformationDTO.setLocationId(byLoadId.getLocationId());
        loadInformationDTO.setStorageCode(byLoadId.getStorageUniqueId());
        List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.LOAD.toString(),byLoadId.getId(),siteId);
        List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
        loadInformationDTO.setResourceGroups(groupNames);
        loadInformationDTO.setCreateTime(byLoadId.getCreateTime());
        loadInformationDTO.setUpdateTime(byLoadId.getUpdateTime());
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),loadInformationDTO);
    }

    /**
     * 所有载具查询
     * 查询当前site的所有载具信息
     * @return
     */
    @RequestMapping(value = "/getLoads", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<LoadInformationDTO>> getAllLoadInformation(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<Load> allLoadWithoutPaging = loadService.getAllLoadWithoutPaging(siteId);
        List<LoadInformationDTO> loadInformationDTOList = new ArrayList<>();
        LoadInformationDTO loadInformationDTO;
        for (Load load : allLoadWithoutPaging){
            loadInformationDTO = new LoadInformationDTO();
            LoadSpecification loadSpecification = loadSpecificationRepository.findBySiteIdAndCode(siteId, load.getLoadSpecificationCode());
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            LoadType loadType = commonSiteMemory.getLoadType(loadSpecification.getLoadTypeCode());
            loadInformationDTO.setLoadTypeName(i18nService.getValueFromI18n(loadType.getName()));
            loadInformationDTO.setLoadCode(load.getLoadCode());
            loadInformationDTO.setAngle(load.getAngle());
            loadInformationDTO.setDisabled(load.getDisabled());
            loadInformationDTO.setLength(loadSpecification.getLength());
            loadInformationDTO.setWidth(loadSpecification.getWidth());
            loadInformationDTO.setHeight(loadSpecification.getHeight());
            loadInformationDTO.setLocationId(load.getLocationId());
            loadInformationDTO.setStorageCode(load.getStorageUniqueId());
            List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.LOAD.toString(),load.getId(),siteId);
            List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
            loadInformationDTO.setResourceGroups(groupNames);
            loadInformationDTO.setCreateTime(load.getCreateTime());
            loadInformationDTO.setUpdateTime(load.getUpdateTime());
            loadInformationDTOList.add(loadInformationDTO);
        }
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),loadInformationDTOList);
    }

    /**
     * 载具更新
     * 根据载具的Id更新载具信息<br>
     * 请求示例:<br>
     *{ <br>
     *  "locationId":1<br>
     *  "id":"6061bd2293800c388c8d6b49" <br>
     *  "disabled":false<br>
     *}<br>
     * @param loadDTO
     * @return
     */
    @RequestMapping(value = "/updateLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<LoadDTO> updateLoad(@RequestBody LoadDTO loadDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        AssertUtils.checkMandatoryFailed(loadDTO.getId(), "id");
        AssertUtils.checkMandatoryFailed(loadDTO.getLocationId(), "locationId");
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Load load = loadRepository.findByIdAndSiteId(loadDTO.getId(), siteId);
        if (load == null){
            return new BaseResult(ResultCode.FAILED.getCode(), i18nService.getValueFromI18n("platform.external.interface.loadNotFount"),loadDTO);
        }else {
            load.setDisabled(loadDTO.getDisabled());
            load.setLocationId(loadDTO.getLocationId());

            List<Load> loadList = new ArrayList<>();
            loadList.add(load);
            List<Load> loads = loadService.saveLoad(loadList,true,true,false,siteId);
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),loadDTO);
        }

    }

    /**
     * 储位查询
     * 根据储位Id查询储位信息<br>
     * 请求示例：/dao/interface/V1/getStorageById?id=6061bd2293800c388c8d6b49
     * @return
     */
    @RequestMapping(value = "/getStorageById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<StorageInformationDTO> getStorageInformation(@RequestParam String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        Storage storage = storageRepository.findByIdAndSiteId(id, siteId);
        StorageInformationDTO storageInformationDTO = new StorageInformationDTO();
        if (storage != null){
            storageInformationDTO.setStorageType(storage.getStorageType());
            String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE + storage.getStorageType();
            String value = i18nService.getValueFromI18nByLanguage(storageKey,userLanguage);
            storageInformationDTO.setStorageTypeName(value);
            storageInformationDTO.setCode(storage.getCode());
            storageInformationDTO.setLocationId(storage.getLocationId());
            List<Load> loadList = loadRepository.findByLocationIdAndSiteId(storage.getLocationId(), siteId);
            if (CollectionUtils.isEmpty(loadList)){
                List<StorageLoadInfoDTO> storageLoadInfoDTOList = new ArrayList<>();
                StorageLoadInfoDTO storageLoadInfoDTO;
                for (Load load : loadList){
                    storageLoadInfoDTO = new StorageLoadInfoDTO();
                    storageLoadInfoDTO.setLoadCode(load.getLoadCode());
                    LoadSpecification loadSpecification = loadSpecificationRepository.findBySiteIdAndCode(siteId, load.getLoadSpecificationCode());
                    if (loadSpecification != null){
                        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                        LoadType loadType = commonSiteMemory.getLoadType(loadSpecification.getLoadTypeCode());
                        storageLoadInfoDTO.setLoadType(loadType.getCode());
                        storageLoadInfoDTO.setLoadTypeName(i18nService.getValueFromI18n(loadType.getName()));
                    }
                    storageLoadInfoDTOList.add(storageLoadInfoDTO);
                }
                storageInformationDTO.setStorageLoadInfoDTOList(storageLoadInfoDTOList);
            }
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),storageInformationDTO);
        }else {
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),"platform.external.interface.storageNotFount");
        }
    }

    /**
     * 所有储位查询
     * 查询当前siteId的所有储位信息
     * @return
     */
    @RequestMapping(value = "/getStorages", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<StorageInformationDTO>> getAllStorageInformation(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        List<Storage> allStorage = storageRepository.findAllBySiteId(siteId);
        List<StorageInformationDTO> storageInformationDTOS = new ArrayList<>();
        for (Storage storage : allStorage){
            StorageInformationDTO storageInformationDTO = new StorageInformationDTO();
            storageInformationDTO.setStorageType(storage.getStorageType().toString());
            String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE + storage.getStorageType().toString();
            String value = i18nService.getValueFromI18nByLanguage(storageKey,userLanguage);
            storageInformationDTO.setStorageTypeName(value);
            storageInformationDTO.setCode(storage.getCode());
            storageInformationDTO.setLocationId(storage.getLocationId());
            List<Load> loadList = loadRepository.findByLocationIdAndSiteId(storage.getLocationId(), siteId);
            if (!CollectionUtils.isEmpty(loadList)){
                List<StorageLoadInfoDTO> storageLoadInfoDTOList = new ArrayList<>();
                StorageLoadInfoDTO storageLoadInfoDTO;
                for (Load load : loadList){
                    storageLoadInfoDTO = new StorageLoadInfoDTO();
                    storageLoadInfoDTO.setLoadCode(load.getLoadCode());
                    LoadSpecification loadSpecification = loadSpecificationRepository.findBySiteIdAndCode(siteId, load.getLoadSpecificationCode());
                    if (loadSpecification != null){
                        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                        LoadType loadType = commonSiteMemory.getLoadType(loadSpecification.getLoadTypeCode());
                        storageLoadInfoDTO.setLoadType(loadType.getCode());
                        storageLoadInfoDTO.setLoadTypeName(i18nService.getValueFromI18n(loadType.getName()));
                    }
                    storageLoadInfoDTOList.add(storageLoadInfoDTO);
                }
                storageInformationDTO.setStorageLoadInfoDTOList(storageLoadInfoDTOList);
            }
            storageInformationDTOS.add(storageInformationDTO);
        }
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),storageInformationDTOS);
    }

    /**
     * 储位更新
     * 根据储位Id更新储位信息 <br>
     * 请求示例:<br>
     *{ <br>
     *  "locationId":1<br>
     *  "id":"6061bd2293800c388c8d6b49" <br>
     *  "storageType":GROUND<br>
     *}<br>
     * @param storageDTO
     * @return
     */
    @RequestMapping(value = "/updateStorage", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<StorageDTO> updateStorage(@RequestBody StorageDTO storageDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(storageDTO.getId(),"Id");
        AssertUtils.checkMandatoryFailed(storageDTO.getStorageType(),"storageType");
        Storage storage = storageRepository.findByIdAndSiteId(storageDTO.getId(), siteId);
        if (storage != null){
            storage.setStorageType(storageDTO.getStorageType());
            storage.setLocationId(storageDTO.getLocationId());
            storageService.saveStorages(siteId,Arrays.asList(storage));
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),storageDTO);
        }else {
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),"platform.external.interface.storageNotFount");
        }

    }

    /**
     * 自定义任务下发
     * 发送并执行自定义任务<br>
     * 请求示例:<br>
     *{ <br>
     *  "code":"cst_Xg0mko5R"<br>
     *  "orderCode":"6061bd2293800c388c8d6b49" <br>
     *  "params":{<br>
     *     "agv_id":[<br>
     *          "1"<br>
     *      ]<br>
     *   }<br>
     *}<br>
     * @param customTaskDTO
     * @return
     */
    @PostMapping(value = "/runCustomTask")
    public BaseResult<TaskSendDTO> runCustomTask(@RequestBody CustomTaskDTO customTaskDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        customTaskDTO.setSiteId(siteId);
        VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
        TaskSendDTO taskSendDTO = new TaskSendDTO();
        taskSendDTO.setTaskId(vehicleTask.getTaskId());
        taskSendDTO.setCustomCode(vehicleTask.getCustomCode());
        taskSendDTO.setCreateCode(vehicleTask.getCreatedByUser());
        taskSendDTO.setOrderCode(vehicleTask.getOrderId());
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),taskSendDTO);
    }

    /**
     * 站点查询
     * 根据储位Id查询储位信息<br>
     * 请求示例：/dao/interface/V1/getStationInfo?stationCode=9_270
     * @return
     */
    @GetMapping(value = "/getStationInfoByCode")
    public BaseResult<StationInfoDTO> getStationInfo(@RequestParam String stationCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<Station> stationList = stationService.getStationList(siteId);
        Station station = stationList.stream().filter(item -> stationCode.equals(item.getCode())).findFirst().orElse(null);
        if (station == null){
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),"platform.external.interface.stationNotFount");
        }

        StationInfoDTO stationInfoDTO = new StationInfoDTO();
        stationInfoDTO.setStationCode(station.getCode());
        stationInfoDTO.setStationName(station.getName());
        stationInfoDTO.setStationStatus(station.getStationStatus());
        stationInfoDTO.setStationType(station.getCustomType());
        List<VehicleTask> taskFormStationCode = stationService.getTaskFormStationCode(siteId, stationCode);
        if (!CollectionUtils.isEmpty(taskFormStationCode)){
            StationTaskDTO taskDTO;
            List<StationTaskDTO> stationTaskDTOList = new ArrayList<>();
            for (VehicleTask vehicleTask : taskFormStationCode){
                taskDTO = new StationTaskDTO();
                taskDTO.setTaskStatus(vehicleTask.getTaskStatus());
                taskDTO.setVehicleCode(vehicleTask.getCurrentVehicleCode());
                List<String> loadCodes = new ArrayList<>();
                Map<String, List<String>> loadMap = vehicleTask.getLoadIds();
                if (!CollectionUtils.isEmpty(loadMap)){
                    for (String loadId : loadMap.keySet()){
                        loadCodes.addAll(loadMap.get(loadId));
                    }
                    taskDTO.setLoadCodes(loadCodes);
                }
                stationTaskDTOList.add(taskDTO);
            }
            stationInfoDTO.setStationTaskDTOList(stationTaskDTOList);
        }
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),stationInfoDTO);
    }


    /**
     * 改变站点状态
     * 改变站点的站点状态<br>
     * 请求示例:<br>
     * { <br>
     *   "stationCode":"9_270",<br>
     *   "stationStatus":"STOP"<br>
     * }<br>
     * @param stationStatus
     * @return
     */
    @PostMapping(value = "/changeStationStatus", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult changeStationStatus(@RequestBody StationStatusDTO stationStatus){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if (StringUtils.isEmpty(stationStatus.getStationCode()) || StringUtils.isEmpty(stationStatus.getStationStatus().toString())){
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),"platform.external.interface.paramIsEmpty");
        }
        List<String> failStation = new ArrayList<>();
        List<String> successStation = new ArrayList<>();
        Station station = stationService.getStationByCode(siteId, stationStatus.getStationCode());
        if (station == null){
            failStation.add(stationStatus.getStationCode());
        }else {
            station.setStationStatus(stationStatus.getStationStatus());
            successStation.add(stationStatus.getStationCode());
        }
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),i18nService.getValueWithParamFromI18n("platform.external.interface.setStationResult",successStation,failStation));
    }


    /**
     * 发送订单任务
     * 发送订单任务到iRMS系统<br>
     * 请求示例:<br>
     *[<br>
     *     {<br>
     *         "customOrderCode": "code1",<br>
     *         "orderLoads": [<br>
     *             {<br>
     *                 "source": {<br>
     *                     "locationCode": "550",<br>
     *                     "locationType": "DEFAULT"<br>
     *                 },<br>
     *                 "target": {<br>
     *                     "locationCode": "369",<br>
     *                     "locationType": "DEFAULT"<br>
     *                 },<br>
     *                 "loads": [<br>
     *                     {<br>
     *                         "loadCode": "1",<br>
     *                         "loadType": "LOAD_TYPE_LatentJackingLoadType",<br>
     *                         "loadAngle": 0<br>
     *                     }<br>
     *                 ],<br>
     *                 "targetArrivalSequence": 6<br>
     *             }<br>
     *         ],<br>
     *         "batchNumber": "001",<br>
     *         "arrivalSequence": 6,<br>
     *         "depBatchNumber": "002",<br>
     *         "batchSortNumber": "4",<br>
     *         "priority": "5",<br>
     *         "cutOffTime": "1683363212534"<br>
     *     },<br>
     *     {<br>
     *         "customOrderCode": "code2",<br>
     *         "orderLoads": [<br>
     *             {<br>
     *                 "source": {<br>
     *                     "locationCode": "563",<br>
     *                     "locationType": "DEFAULT"<br>
     *                 },<br>
     *                 "target": {<br>
     *                     "locationCode": "753",<br>
     *                     "locationType": "DEFAULT"<br>
     *                 },<br>
     *                 "loads": [<br>
     *                     {<br>
     *                         "loadCode": "1",<br>
     *                         "loadType": "LOAD_TYPE_LatentJackingLoadType",<br>
     *                         "loadAngle": 0<br>
     *                     }<br>
     *                 ],<br>
     *                 "targetArrivalSequence": 4<br>
     *             }<br>
     *         ],<br>
     *         "batchNumber": "001",<br>
     *         "arrivalSequence": 6,<br>
     *         "depBatchNumber": "code3",<br>
     *         "batchSortNumber": "4",<br>
     *         "priority": "7",<br>
     *         "cutOffTime": "1683363212534"<br>
     *     },<br>
     *     {<br>
     *         "customOrderCode": "code3",<br>
     *         "orderLoads": [<br>
     *             {<br>
     *                 "source": {<br>
     *                     "locationCode": "1346",<br>
     *                     "locationType": "DEFAULT"<br>
     *                 },<br>
     *                 "target": {<br>
     *                     "locationCode": "3587",<br>
     *                     "locationType": "DEFAULT"<br>
     *                 },<br>
     *                 "loads": [<br>
     *                     {<br>
     *                         "loadCode": "1",<br>
     *                         "loadType": "LOAD_TYPE_LatentJackingLoadType",<br>
     *                         "loadAngle": 90<br>
     *                     }<br>
     *                 ],<br>
     *                 "targetArrivalSequence": 9<br>
     *             }<br>
     *         ],<br>
     *         "batchNumber": "001",<br>
     *         "arrivalSequence": 6,<br>
     *         "batchSortNumber": "4",<br>
     *         "priority": "7",<br>
     *         "cutOffTime": "1683363212534"<br>
     *     }<br>
     * ]<br>
     * @param loadOrderDTOs
     * @return
     */
    @PostMapping(value = "/sendOrderTasks", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<LoadOrderDTO>> sendOrderTasks(@RequestBody List<LoadOrderDTO> loadOrderDTOs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<LoadOrderDTO> loadOrderDTOS = taskOrderService.saveTaskOrders(siteId, loadOrderDTOs);
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),loadOrderDTOS);
    }


    /**
     * 所有站点查询
     * 查询当前siteId所有的站点信息<br>
     * @return
     */
    @GetMapping(value = "/getStationInfos", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<StationInfoDTO>> getStationInfos(@RequestParam(required = false) String stationType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<Station> stationList = stationService.getStationList(siteId);
        if (CollectionUtils.isEmpty(stationList)){
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),"platform.external.interface.stationEmpty");
        }
        List<StationInfoDTO> stationInfoDTOList = new ArrayList<>();
        StationInfoDTO stationInfoDTO;
        for (Station station : stationList){
            if (!StringUtils.isEmpty(stationType)){
                if (!station.getCustomType().toString().equals(stationType)){
                    continue;
                }
            }
            stationInfoDTO = new StationInfoDTO();
            stationInfoDTO.setStationCode(station.getCode());
            stationInfoDTO.setStationName(station.getName());
            stationInfoDTO.setStationStatus(station.getStationStatus());
            stationInfoDTO.setStationType(station.getCustomType());
            List<VehicleTask> taskFormStationCode = stationService.getTaskFormStationCode(siteId, station.getCode());
            if (!CollectionUtils.isEmpty(taskFormStationCode)){
                StationTaskDTO taskDTO;
                List<StationTaskDTO> stationTaskDTOList = new ArrayList<>();
                for (VehicleTask vehicleTask : taskFormStationCode){
                    taskDTO = new StationTaskDTO();
                    taskDTO.setTaskStatus(vehicleTask.getTaskStatus());
                    taskDTO.setVehicleCode(vehicleTask.getCurrentVehicleCode());
                    List<String> loadCodes = new ArrayList<>();
                    Map<String, List<String>> loadMap = vehicleTask.getLoadIds();
                    if (!CollectionUtils.isEmpty(loadMap)){
                        for (String loadId : loadMap.keySet()){
                            loadCodes.addAll(loadMap.get(loadId));
                        }
                        taskDTO.setLoadCodes(loadCodes);
                    }
                    stationTaskDTOList.add(taskDTO);
                }
                stationInfoDTO.setStationTaskDTOList(stationTaskDTOList);
            }
            stationInfoDTOList.add(stationInfoDTO);
        }
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),stationInfoDTOList);
    }

    /**
     * 发送分拣车抛货任务
     * @param pdaStationTaskDTO
     * @return
     */
    @PostMapping(value = "/pdaPutTask", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult pdaPutTask(@RequestBody PdaStationTaskDTO pdaStationTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            stationService.deliverTask(siteId,pdaStationTaskDTO);
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
        }catch (Exception e){
            rmsLogService.error(siteId,"发送货物投递任务失败，原因[{}]",Util.getExceptionInfo(e));
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc());
        }
    }

    /**
     * 分拣货物与投递口绑定
     * @param sorterGoodsParamDTOList
     * @return
     */
    @PostMapping(value = "/bindGoodsToDeliveryPort", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult bindGoodsToDeliveryPort(@RequestBody List<SorterGoodsParamDTO> sorterGoodsParamDTOList){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            goodsBindService.saveGoodsAndStationRelation(sorterGoodsParamDTOList, siteId);
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
        }catch (Exception e){
            rmsLogService.error(siteId,"保存货物投递关系失败，原因[{}]",Util.getExceptionInfo(e));
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc());
        }
    }

    /**
     * 批量删除货架和投递口绑定关系
     * @param goodsCodeList
     * @return
     */
    @PostMapping(value = "/batchDeleteGoodsRelation", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult batchDeleteGoodsRelation(@RequestBody List<String> goodsCodeList){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            goodsBindService.deleteGoodsRelationByGoodsCode(goodsCodeList, siteId);
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
        }catch (Exception e){
            rmsLogService.error(siteId,"删除货物投递关系失败，原因[{}]",Util.getExceptionInfo(e));
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
        }
    }

    /**
     * 小车移出地图维护
     *
     * @param vehicleMoveOutDTO
     * @return
     */
    @PostMapping("/vehicleMoveOut")
    public ResponseEntity<VehicleMoveOutDTO> vehicleMoveOut(@RequestBody VehicleMoveOutDTO vehicleMoveOutDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if (null != vehicleMoveOutDTO && null != vehicleMoveOutDTO.getVehicleModel() && null != vehicleMoveOutDTO.getVehicleCode()) {
            String vehicleUniqueId= Util.createId(siteId, vehicleMoveOutDTO.getVehicleModel(), vehicleMoveOutDTO.getVehicleCode());

            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleMoveOutDTO.getVehicleCode(), vehicleMoveOutDTO.getVehicleModel());
            vehicleService.vehicleRemoveFromMap(siteId, vehicleUniqueId);

            if (vehicleMoveOutDTO.isCancelTask() && null != taskId) {
                VehicleTask executeTask = commonSiteMemory.getTaskFromExecute(taskId);
                if(executeTask != null){
                    rmsLogService.info(executeTask.getSiteId(), "小车[{}] 任务[{}] 要求被取消,是否强制执行[{}]", executeTask.getCurrentVehicleCode(), executeTask.getTaskId(), true);
                    commonSiteMemory.taskCancel(executeTask.getTaskId(), true);
                }
            }
            return new ResponseEntity(vehicleMoveOutDTO, HttpStatus.OK);
        } else {
            return new ResponseEntity(HttpStatus.OK);
        }
    }

    /**
     * 查询当前小车到目标位置距离
     *
     * @param vehicleDistance
     * @return
     */
    @PostMapping("/getDistance")
    public ResponseEntity<BaseResult<List<VehicleDistanceVO>>> getDistance(@RequestBody VehicleDistanceDTO vehicleDistance){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<VehicleDistanceVO> vehicleDistances = vehicleService.getDistance(vehicleDistance, siteId);
        return new ResponseEntity<>(new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),vehicleDistances), HttpStatus.OK);
    }
}
