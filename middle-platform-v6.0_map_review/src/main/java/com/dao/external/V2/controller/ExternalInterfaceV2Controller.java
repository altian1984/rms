package com.dao.external.V2.controller;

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
import com.dao.entity.vehicle.VehicleType;
import com.dao.external.ApiVersion;
import com.dao.external.V1.dto.CancelTaskDTO;
import com.dao.external.V1.dto.StationStatusDTO;
import com.dao.external.V2.dto.*;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadRepository;
import com.dao.load.LoadService;
import com.dao.load.LoadSpecificationRepository;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.orderpool.OrderDTO;
import com.dao.orderpool.*;
import com.dao.resource.service.ResourceGroupService;
import com.dao.scene.custom.CustomTaskService;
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
import com.dao.vehicle.dto.VehicleMoveOutDTO;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.repository.VehicleTypeRepository;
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

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 对外接口（版本2）
 */
@RestController
@RequestMapping("/dao/interface/{version}")
@Slf4j
@ApiVersion(2)
public class ExternalInterfaceV2Controller {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private AbstractServiceImpl abstractService;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private SystemActionDispatcher systemActionDispatcher;

    @Autowired
    private LoadService loadService;

    @Autowired
    private LoadSpecificationRepository loadSpecificationRepository;

    @Autowired
    private LoadRepository loadRepository;

    @Autowired
    private StorageRepository storageRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private StationService stationService;

    @Autowired
    private TaskOrderService taskOrderService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private VehicleTypeRepository vehicleTypeRepository;

    @Autowired
    private TaskOrderRepository taskOrderRepository;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private TaskLogService taskLogService;

    /**
     * 车辆查询
     * 根据小车编码获取小车的信息<br>
     * 请求示例：/dao/interface/V2/getVehicleByCode?vehicleCode=1&vehicleType=latent
     * @param vehicleCode 车辆编码
     * @param vehicleModel 车辆类型
     * @return
     */
    @RequestMapping(value = "/getVehicleByCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<VehicleDetailDTO> getVehicleByCode(@RequestParam String vehicleCode, @RequestParam String vehicleModel){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            com.dao.vehicle.dto.VehicleDetailDTO vehicleDetail = abstractService.getVehicleDetailByVehicleCode(siteId, vehicleCode, vehicleModel);
            VehicleInfo vehicleInfo = vehicleDetail.getVehicleInfo();
            Vehicle vehicle = vehicleDetail.getVehicle();
            VehicleWorkStatusDTO vehicleWorkStatusDTO = vehicleDetail.getVehicleWorkStatusDTO();
            VehicleDetailDTO vehicleDetailDTO =  new VehicleDetailDTO();
            vehicleDetailDTO.setBattery(vehicleInfo.getBattery());
            vehicleDetailDTO.setBrand(vehicle.getBrand());
            List<Container> containers = vehicleInfo.getContainers();
            List<String> loadNames = containers.stream().map(Container::getLoadTypeName).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(loadNames)){
                vehicleDetailDTO.setContainers(loadNames);
            }
            vehicleDetailDTO.setDirection(vehicleInfo.getDirection());
            vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
            vehicleDetailDTO.setVehicleMode(vehicle.getVehicleModel());
            vehicleDetailDTO.setAutoCharge(vehicle.getAutoCharge());
            vehicleDetailDTO.setBatteryTemperature(vehicleInfo.getBatteryTemperature());
            vehicleDetailDTO.setBatteryVoltage(vehicleInfo.getBatteryVoltage());
            vehicleDetailDTO.setLocationCode(vehicleInfo.getCurrentLocationId());
            vehicleDetailDTO.setIsMaintain(vehicle.getMaintain());
            vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
            vehicleDetailDTO.setVehicleStatus(vehicleWorkStatusDTO.getVehicleStatus());
            vehicleDetailDTO.setOnlineStatus(vehicleWorkStatusDTO.getOnlineStatus());
            List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.VEHICLE.toString(),vehicle.getId(),siteId);
            List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
            vehicleDetailDTO.setResourceGroupNames(groupNames);
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),vehicleDetailDTO);
        }
        return  new BaseResult<>(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc());
    }

    /**
     * 所有车辆查询
     * 查询当前所有小车信息
     * @return
     */
    @RequestMapping(value = "/getVehicles", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<VehicleDetailDTO>> getAllVehicleInfo(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
            Integer finalSiteId = siteId;
            List<VehicleInfo> vehicleInfoList = vehicleInfoMap.values().stream().filter(vehicleInfo -> finalSiteId.equals(vehicleInfo.getSiteId())).collect(Collectors.toList());
            List<VehicleDetailDTO> vehicleDetailDTOList = new ArrayList<>();
            VehicleDetailDTO vehicleDetailDTO;
            for (VehicleInfo info : vehicleInfoList){
                com.dao.vehicle.dto.VehicleDetailDTO vehicleDetail = abstractService.getVehicleDetailByVehicleCode(siteId, info.getVehicleCode(), info.getVehicleModel());
                VehicleInfo vehicleInfo = vehicleDetail.getVehicleInfo();
                Vehicle vehicle = vehicleDetail.getVehicle();
                VehicleWorkStatusDTO vehicleWorkStatusDTO = vehicleDetail.getVehicleWorkStatusDTO();
                vehicleDetailDTO =  new VehicleDetailDTO();
                vehicleDetailDTO.setBattery(vehicleInfo.getBattery());
                vehicleDetailDTO.setBrand(vehicle.getBrand());
                List<Container> containers = vehicleInfo.getContainers();
                List<String> loadNames = containers.stream().map(Container::getLoadTypeName).collect(Collectors.toList());
                if (!CollectionUtils.isEmpty(loadNames)){
                    vehicleDetailDTO.setContainers(loadNames);
                }
                vehicleDetailDTO.setDirection(vehicleInfo.getDirection());
                vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
                vehicleDetailDTO.setVehicleMode(vehicle.getVehicleModel());
                vehicleDetailDTO.setAutoCharge(vehicle.getAutoCharge());
                vehicleDetailDTO.setBatteryTemperature(vehicleInfo.getBatteryTemperature());
                vehicleDetailDTO.setBatteryVoltage(vehicleInfo.getBatteryVoltage());
                vehicleDetailDTO.setLocationCode(vehicleInfo.getCurrentLocationId());
                vehicleDetailDTO.setIsMaintain(vehicle.getMaintain());
                vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
                vehicleDetailDTO.setVehicleStatus(vehicleWorkStatusDTO.getVehicleStatus());
                vehicleDetailDTO.setOnlineStatus(vehicleWorkStatusDTO.getOnlineStatus());
                List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.VEHICLE.toString(),vehicle.getId(),siteId);
                List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
                vehicleDetailDTO.setResourceGroupNames(groupNames);
                vehicleDetailDTOList.add(vehicleDetailDTO);
            }
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(), vehicleDetailDTOList);
        }
        return  new BaseResult<>(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc());
    }

    /**
     * 所有车辆类型查询
     * 查询当前所有的小车类型
     * @return
     */
    @RequestMapping(value = "/getVehicleTypes", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<VehicleTypeDTO>> getVehicleType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<String, VehicleType> vehicleTypeMap = commonSiteMemoryManager.getAllVehicleType(siteId);
        Collection<VehicleType> allVehicleType = vehicleTypeMap.values();
        List<VehicleTypeDTO> vehicleTypeDTOS = new ArrayList<>();
        if (!CollectionUtils.isEmpty(allVehicleType)){
            VehicleTypeDTO vehicleTypeDTO;
            for (VehicleType vehicleType : allVehicleType){
                vehicleTypeDTO = new VehicleTypeDTO();
                vehicleTypeDTO.setVehicleType(vehicleType.getCode());
                vehicleTypeDTOS.add(vehicleTypeDTO);
            }
        }
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(), vehicleTypeDTOS);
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
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        com.dao.scene.custom.dto.CustomTaskDTO taskDTO = new com.dao.scene.custom.dto.CustomTaskDTO();
        taskDTO.setSiteId(siteId);
        taskDTO.setCode(customTaskDTO.getCustomCode());
        taskDTO.setParams(customTaskDTO.getParams());
        taskDTO.setCustomOrderCode(customTaskDTO.getCustomOrderCode());
        taskDTO.setCreateCode(UserThreadLocalManager.getUserName());
        VehicleTask vehicleTask = customTaskService.runCustomTask(taskDTO);
        TaskSendDTO taskSendDTO = new TaskSendDTO();
        taskSendDTO.setTaskId(vehicleTask.getTaskId());
        taskSendDTO.setCustomCode(vehicleTask.getCustomCode());
        taskSendDTO.setCreateUser(vehicleTask.getCreatedByUser());
        taskSendDTO.setCustomOrderCode(vehicleTask.getOrderId());
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),taskSendDTO);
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
     *         "batchNumber": 1,<br>
     *         "depBatchNumber": 2,<br>
     *         "batchSortNumber": 4,<br>
     *         "priority": 5,<br>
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
     *         "batchNumber": 1,<br>
     *         "depBatchNumber": 3,<br>
     *         "batchSortNumber": 4,<br>
     *         "priority": 7,<br>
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
     *         "batchNumber": 1,<br>
     *         "batchSortNumber": 4,<br>
     *         "priority": 7,<br>
     *         "cutOffTime": "1683363212534"<br>
     *     }<br>
     * ]<br>
     * @param loadOrderDTOs
     * @return
     */
    @PostMapping(value = "/sendOrderTasks", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<OrderResultDTO>> sendOrderTasks(@RequestBody List<LoadOrderDTO> loadOrderDTOs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<LoadOrderDTO> loadOrderDTOS = taskOrderService.saveApiTaskOrders(siteId, loadOrderDTOs);
        List<OrderResultDTO> orderResultDTOS = new ArrayList<>();
        OrderResultDTO orderResultDTO;
        if (!CollectionUtils.isEmpty(loadOrderDTOS)){
            for (LoadOrderDTO loadOrderDTO : loadOrderDTOS){
                List<Object> orderLoads = loadOrderDTO.getOrderLoads();
                List<OrderLoadDTO> orderLoadDTOS = new ArrayList<>();
                for (Object o : orderLoads){
                    OrderDTO orderDTO = Util.GSON.fromJson(Util.GSON.toJson(o),OrderDTO.class);
                    List<OrderLoad> loads = orderDTO.getLoads();
                    if (!CollectionUtils.isEmpty(loads)){
                        for (OrderLoad orderLoad : loads){
                            OrderLoadDTO orderLoadDTO = new OrderLoadDTO();
                            orderLoadDTO.setOrderId(orderLoad.getOrderId());
                            orderLoadDTO.setLoadCode(orderLoad.getLoadCode());
                            orderLoadDTO.setLoadType(orderLoad.getLoadType());
                            orderLoadDTOS.add(orderLoadDTO);
                        }
                    }
                }
                orderResultDTO = new OrderResultDTO();
                orderResultDTO.setCustomOrderCode(loadOrderDTO.getCustomOrderCode());
                orderResultDTO.setOrderLoads(orderLoadDTOS);
                orderResultDTO.setMessage(loadOrderDTO.getMessage());
                orderResultDTO.setCode(loadOrderDTO.getCode());
                orderResultDTOS.add(orderResultDTO);
            }
        }
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),orderResultDTOS);
    }

    /**
     * 任务查询
     * 根据任务Id获取任务详情 <br>
     * 请求示例：/dao/interface/V2/getTaskDetailByTaskId?taskId=6061bd2293800c388c8d6b49
     * @param taskId 任务Id
     * @return
     */
    @RequestMapping(value = "/getTaskDetailByTaskId", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<TaskDTO> getTaskDetailByTaskId(@RequestParam String taskId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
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
                return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(), i18nService.getValueFromI18n("wcs.wcsException.task.taskNotExist"));
            }
        }
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setTaskId(vehicleTask.getTaskId());
        taskDTO.setTaskStatus(vehicleTask.getTaskStatus().toString());
        taskDTO.setCustomName(vehicleTask.getCustomName());
        taskDTO.setCreateTime(vehicleTask.getCreateTime());
        taskDTO.setUpdateTime(vehicleTask.getUpdateTime());
        taskDTO.setCustomTaskCode(vehicleTask.getOrderId());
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
                    subTaskDTO.setLocationCode(pathActionTask.getTargetLocationId());
                    String loadMapKey = customCode + "-" +taskIndex;
                    List<String> loads = loadIds.get(loadMapKey);
                    subTaskDTO.setLoadCodes(loads);
                    List<String> storages = storeCellIds.get(customCode);
                    subTaskDTO.setStorageCodes(storages);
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
                            VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                            taskFailedDTO.setVehicleCode(vehicleInfo.getVehicleCode());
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
     * 任务恢复
     * 恢复暂停的任务(taskId和vehicleCode、vehicleModel以及loadCode、loadType，三种恢复方式传一种即可)<br>
     * 请求示例:<br>
     * {<br>
     *      "taskId":"6061bd2293800c388c8d6b49"<br>
     * }<br>
     * 或者<br>
     * {<br>
     *      "vehicleType":"MUSHINY_LATENT_ADAPTER",<br>
     *      "vehicleCode":"23",<br>
     * }<br>
     * 或者<br>
     * {<br>
     *      "loadCode":"1",<br>
     *      "loadType":"LOAD_TYPE_LatentJackingLoadType"<br>
     * }<br>
     * @param recoveryTaskDTO
     * @return
     */
    @RequestMapping(value = "/recoveryTask", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult recoveryTask(@RequestBody RecoveryTaskDTO recoveryTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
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

        eventCallBackDTO.setVehicleCode(recoveryTaskDTO.getVehicleCode());
        eventCallBackDTO.setVehicleModel(recoveryTaskDTO.getVehicleModel());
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
     *      "taskId":"6061bd2293800c388c8d6b49"<br>
     * }<br>
     * 或者<br>
     * {<br>
     *      "vehicleType":"MUSHINY_LATENT_ADAPTER",<br>
     *      "vehicleCode":"23",<br>
     * }<br>
     * 或者<br>
     * {<br>
     *      "loadCode":"1",<br>
     *      "loadType":"LOAD_TYPE_LatentJackingLoadType"<br>
     * }<br>
     * @param recoveryTaskDTO
     * @return
     */
    @RequestMapping(value = "/releaseTask", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult releaseTask(@RequestBody RecoveryTaskDTO recoveryTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        EventCallBackDTO eventCallBackDTO = new EventCallBackDTO();
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        eventCallBackDTO.setVehicleCode(recoveryTaskDTO.getVehicleCode());
        eventCallBackDTO.setVehicleModel(recoveryTaskDTO.getVehicleModel());
        eventCallBackDTO.setTaskId(recoveryTaskDTO.getTaskId());
        eventCallBackDTO.setLoadCode(recoveryTaskDTO.getLoadCode());
        eventCallBackDTO.setLoadType(recoveryTaskDTO.getLoadType());
        String recoveryJson = Util.GSON.toJson(eventCallBackDTO);
        systemActionDispatcher.sysEventHandler(SiteIdThreadLocalManager.getSiteId(), "PauseAction", recoveryJson);
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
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
        if (siteId == null ){
            siteId = 1;
        }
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
            vehicleTaskDTO.setIsForce(!cancelTaskDTO.getIsWaitVehicleReply());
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
            vehicleTaskDTO.setIsForce(!cancelTaskDTO.getIsWaitVehicleReply());
            vehicleTaskDTO.setSiteId(siteId);
            vehicleTaskDTO.setTaskIsNew(true);
            taskService.cancelTask(vehicleTaskDTO);
            taskLogService.formatTaskLog(LogType.SYSTEM,taskId,null,null,null,null,null,
                    siteId, TaskLogConstant.CANCEL_LOG_ID,TaskLogConstant.CANCEL_LOG_NAME,null,UserThreadLocalManager.getUserName(),null,null,null, LogLevel.INFO);
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), i18nService.getValueFromI18n("platform.external.interface.cancelSuccess"), cancelTaskDTO.getTaskId());
        }
    }

    /**
     * 所有载具查询
     * 查询所有载具信息
     * @return
     */
    @RequestMapping(value = "/getLoads", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<LoadInformationDTO>> getAllLoadInformation(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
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
            loadInformationDTO.setLoadType(loadType.getCode());
            loadInformationDTO.setAngle(load.getAngle());
            loadInformationDTO.setDisabled(load.getDisabled());
            loadInformationDTO.setLength(loadSpecification.getLength());
            loadInformationDTO.setWidth(loadSpecification.getWidth());
            loadInformationDTO.setHeight(loadSpecification.getHeight());
            loadInformationDTO.setLocationCode(load.getLocationId());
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
     * 根据载具的编码更新载具信息<br>
     * 请求示例:<br>
     *{ <br>
     *  "locationCode":"100"<br>
     *  "loadCode":"1" <br>
     *  "loadType":"LOAD_TYPE_LatentJackingLoadType" <br>
     *  "disabled":false<br>
     *}<br>
     * @param loadDTO
     * @return
     */
    @RequestMapping(value = "/updateLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<LoadDTO> updateLoad(@RequestBody LoadDTO loadDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String loadUniqueId = Util.createId(siteId, loadDTO.getLoadType(), loadDTO.getLoadCode());
        Load load = loadRepository.findByIdAndSiteId(loadUniqueId, siteId);
        if (load == null){
            return new BaseResult(ResultCode.FAILED.getCode(), i18nService.getValueFromI18n("platform.external.interface.loadNotFount"));
        }else {
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            load.setDisabled(loadDTO.getDisabled());
            load.setLocationId(loadDTO.getLocationCode());
            List<Storage> storageByLocationId = siteMemory.getStorageByLocationId(loadDTO.getLocationCode());
            String storageType = "GROUND";
            if (!CollectionUtils.isEmpty(storageByLocationId)){
                Storage storage = storageByLocationId.get(0);
                storageType = storage.getStorageType().toString();
            }
            String StorageUniqueId = Util.createId(siteId,storageType,loadDTO.getLocationCode());
            load.setStorageUniqueId(StorageUniqueId);
            List<Load> loadList = new ArrayList<>();
            loadList.add(load);
            List<Load> loads = loadService.saveLoad(loadList,true,true,false,siteId);
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),loadDTO);
        }
    }

    /**
     * 新增载具
     * 添加一个载具<br>
     * 请求示例：<br>
     * {<br>
     *     "loadCode": 1,<br>
     *     "loadType":"LOAD_TYPE_LatentJackingLoadType",<br>
     *     "loadAngle":0,<br>
     *     "loadSpecificationCode":"Specification_Code_Djk59ere",<br>
     *     "storageCode":"29"<br>
     * }<br>
     * @param loadSaveDTO
     * @return
     */
    @RequestMapping(value = "/addLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<LoadDTO> saveLoad(@RequestBody LoadSaveDTO loadSaveDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String loadSpecificationCode = loadSaveDTO.getLoadSpecificationCode();
        LoadSpecification loadSpecification = loadSpecificationRepository.findBySiteIdAndCode(siteId, loadSpecificationCode);
        List<Load> loadList = new ArrayList<>();
        Load load = new Load();
        String loadUniqueId = Util.createId(siteId,loadSpecification.getLoadTypeCode(),loadSaveDTO.getLoadCode());
        load.setId(loadUniqueId);
        Integer loadAngle = loadSaveDTO.getLoadAngle();
        if (loadAngle  == null){
            loadAngle = 90;
        }
        load.setAngle(loadAngle);
        load.setLoadCode(String.valueOf(loadSaveDTO.getLoadCode()));
        load.setLoadSpecificationCode(loadSaveDTO.getLoadSpecificationCode());
        load.setSiteId(siteId);
        Map<String, Storage> storageMap = siteMemory.getInterActiveStorageMap();
        String storageCode = loadSaveDTO.getStorageCode();
        List<Storage> storageList = storageMap.values().stream().filter(storage -> storageCode.equals(storage.getCode())).collect(Collectors.toList());
        String storageType = null;
        if (!CollectionUtils.isEmpty(storageList)){
            Storage storage = storageList.get(0);
            storageType = storage.getStorageType().toString();
        }else {
            storageType = "GROUND";
        }
        String StorageUniqueId = Util.createId(siteId,storageType,storageCode);
        load.setStorageUniqueId(StorageUniqueId);
        loadList.add(load);
        loadService.saveLoad(loadList,true,true,false,siteId);
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),loadSaveDTO);
    }

    /**
     * 删除载具
     * 根据载具code删除载具<br>
     * 请求示例：<br>
     * {<br>
     *     "loadCode":1,<br>
     *     "loadType":"LOAD_TYPE_LatentJackingLoadType"<br>
     * }<br>
     * @param loadDeleteDTO
     * @return
     */
    @RequestMapping(value = "/deleteLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult deleteLoad(@RequestBody LoadDeleteDTO loadDeleteDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String loadCode = loadDeleteDTO.getLoadCode();
        String loadType = loadDeleteDTO.getLoadType();
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Load> loadMap = siteMemory.getLoadMap();
        List<Load> loadList = loadMap.values().stream().filter(load -> String.valueOf(loadCode).equals(load.getLoadCode()) && loadType.equals(load.getType())).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(loadList)){
            List<String> loadUniqueIdList = loadList.stream().map(Load::getId).collect(Collectors.toList());
            loadService.deleteLoad(loadUniqueIdList, siteId);
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
        }else {
            return new BaseResult(ResultCode.FAILED.getCode(), i18nService.getValueWithParamFromI18n(MessageConstant.PLATFORM_EXTERNAL_LOAD_NOT_EXIT, loadDeleteDTO.getLoadCode()));
        }
    }

    /**
     * 所有载具规格查询
     * 查询所有的载具规格
     * @return
     */
    @RequestMapping(value = "/getLoadSpecifications", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<LoadSpecificationDTO>> getAllLoadSpecification(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<String,LoadSpecification> allLoadSpecification = loadService.getAllLoadSpecification(siteId);
        List<LoadSpecificationDTO> loadSpecificationDTOS = new ArrayList<>();
        if (!CollectionUtils.isEmpty(allLoadSpecification)){
            LoadSpecificationDTO loadSpecificationDTO = null;
            for (LoadSpecification loadSpecification : allLoadSpecification.values()){
                loadSpecificationDTO = new LoadSpecificationDTO();
                loadSpecificationDTO.setLoadSpecificationCode(loadSpecification.getCode());
                loadSpecificationDTO.setLoadSpecificationName(loadSpecification.getName());
                loadSpecificationDTO.setLoadType(loadSpecification.getLoadTypeCode());
                loadSpecificationDTOS.add(loadSpecificationDTO);
            }
        }
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),loadSpecificationDTOS);
    }

    /**
     * 载具查询
     * 根据载具编码查询载具信息<br>
     * 请求示例：/dao/interface/V2/getLoadByCode?loadCode=1&loadType=LOAD_TYPE_LatentJackingLoadType
     * @param loadCode
     * @param loadType
     * @return
     */
    @RequestMapping(value = "/getLoadByCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<LoadInformationDTO> getLoadInformation(@RequestParam String loadCode, @RequestParam String loadType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String loadUniqueId = Util.createId(siteId, loadType, loadCode);
        Load byLoadId = loadRepository.findByIdAndSiteId(loadUniqueId, siteId);
        if (byLoadId == null){
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),"platform.external.interface.loadNotFount");
        }
        LoadInformationDTO loadInformationDTO = new LoadInformationDTO();
        LoadSpecification loadSpecification = loadSpecificationRepository.findBySiteIdAndCode(siteId, byLoadId.getLoadSpecificationCode());
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LoadType type = commonSiteMemory.getLoadType(loadType);
        loadInformationDTO.setLoadTypeName(i18nService.getValueFromI18n(type.getName()));
        loadInformationDTO.setLoadCode(byLoadId.getLoadCode());
        loadInformationDTO.setLoadType(type.getCode());
        loadInformationDTO.setAngle(byLoadId.getAngle());
        loadInformationDTO.setDisabled(byLoadId.getDisabled());
        loadInformationDTO.setLength(loadSpecification.getLength());
        loadInformationDTO.setWidth(loadSpecification.getWidth());
        loadInformationDTO.setHeight(loadSpecification.getHeight());
        loadInformationDTO.setLocationCode(byLoadId.getLocationId());
        loadInformationDTO.setStorageCode(byLoadId.getStorageUniqueId());
        List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.LOAD.toString(),byLoadId.getId(),siteId);
        List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
        loadInformationDTO.setResourceGroups(groupNames);
        loadInformationDTO.setCreateTime(byLoadId.getCreateTime());
        loadInformationDTO.setUpdateTime(byLoadId.getUpdateTime());
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),loadInformationDTO);
    }

    /**
     * 储位查询
     * 根据储位编码查询储位信息<br>
     * 请求示例：/dao/interface/V2/getStorageById?storageType=GROUND&storageCode=22
     * @return
     */
    @RequestMapping(value = "/getStorageByCodeAndType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<StorageInformationDTO> getStorageInformation(@RequestParam String storageCode, String storageType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        String storageId = Util.createId(siteId,storageType, storageCode);
        Storage storage = storageRepository.findByIdAndSiteId(storageId, siteId);
        StorageInformationDTO storageInformationDTO = new StorageInformationDTO();
        if (storage != null){
            storageInformationDTO.setStorageType(storage.getStorageType().toString());
            String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE + storage.getStorageType().toString();
            String value = i18nService.getValueFromI18nByLanguage(storageKey,userLanguage);
            storageInformationDTO.setStorageTypeName(value);
            storageInformationDTO.setStorageCode(storage.getCode());
            storageInformationDTO.setLocationCode(storage.getLocationId());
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
     * 查询所有储位信息
     * @return
     */
    @RequestMapping(value = "/getStorages", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<StorageInformationDTO>> getAllStorageInformation(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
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
            storageInformationDTO.setStorageCode(storage.getCode());
            storageInformationDTO.setLocationCode(storage.getLocationId());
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
     * 根据储位编码更新储位信息 <br>
     * 请求示例:<br>
     *{ <br>
     *  "locationCode":100,<br>
     *  "storageCode":"1", <br>
     *  "storageType":"GROUND"<br>
     *}<br>
     * @param storageDTO
     * @return
     */
    @RequestMapping(value = "/updateStorage", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<StorageDTO> updateStorage(@RequestBody StorageDTO storageDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String storageId = Util.createId(siteId,storageDTO.getStorageType(), storageDTO.getStorageCode());
        Storage storage = storageRepository.findByIdAndSiteId(storageId, siteId);
        if (storage != null){
            storage.setStorageType(storageDTO.getStorageType());
            storage.setLocationId(storageDTO.getLocationCode());
            storageService.saveStorages(siteId, Collections.singletonList(storage));
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),storageDTO);
        }else {
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),"platform.external.interface.storageNotFount");
        }
    }

    /**
     * 站点查询
     * 根据储位Id查询储位信息<br>
     * 请求示例：/dao/interface/V2/getStationInfo?stationCode=9_270
     * @return
     */
    @GetMapping(value = "/getStationInfoByCode")
    public BaseResult<StationInfoDTO> getStationInfo(@RequestParam String stationCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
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
        stationInfoDTO.setStationType(station.getCustomType().toString());
        List<VehicleTask> taskFormStationCode = stationService.getTaskFormStationCode(siteId, stationCode);
        if (!CollectionUtils.isEmpty(taskFormStationCode)){
            StationTaskDTO taskDTO;
            List<StationTaskDTO> stationTaskDTOList = new ArrayList<>();
            for (VehicleTask vehicleTask : taskFormStationCode){
                taskDTO = new StationTaskDTO();
                taskDTO.setTaskStatus(vehicleTask.getTaskStatus());
                taskDTO.setVehicleCode(vehicleTask.getCurrentVehicleCode());
                taskDTO.setVehicleType(vehicleTask.getVehicleType());
                taskDTO.setVehicleModel(vehicleTask.getVehicleModel());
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
     * 所有站点查询
     * 查询当前siteId所有的站点信息<br>
     * @return
     */
    @GetMapping(value = "/getStationInfos", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<StationInfoDTO>> getStationInfos(@RequestParam(required = false) String stationType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (siteId == null ){
            siteId = 1;
        }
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
            stationInfoDTO.setStationType(station.getCustomType().toString());
            List<VehicleTask> taskFormStationCode = stationService.getTaskFormStationCode(siteId, station.getCode());
            if (!CollectionUtils.isEmpty(taskFormStationCode)){
                StationTaskDTO taskDTO;
                List<StationTaskDTO> stationTaskDTOList = new ArrayList<>();
                for (VehicleTask vehicleTask : taskFormStationCode){
                    taskDTO = new StationTaskDTO();
                    taskDTO.setTaskStatus(vehicleTask.getTaskStatus());
                    taskDTO.setVehicleCode(vehicleTask.getCurrentVehicleCode());
                    taskDTO.setVehicleType(vehicleTask.getVehicleType());
                    taskDTO.setVehicleModel(vehicleTask.getVehicleModel());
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
        if (siteId == null ){
            siteId = 1;
        }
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
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),i18nService.getValueWithParamFromI18n("platform.external.interface.setStationFailResult",failStation));
        }else {
            station.setStationStatus(stationStatus.getStationStatus());
            successStation.add(stationStatus.getStationCode());
            return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),i18nService.getValueWithParamFromI18n("platform.external.interface.setStationSuccessResult",successStation));
        }
    }

    /**
     * 订单取消
     * 取消订单<br>
     * 请求示例:<br>
     * { <br>
     *   "taskOrderIds":["64a68cfd9d37773e28e45d13"]<br>
     * } Or <br>
     * { <br>
     *   "taskOrderCodes":["64a68cfd9d37773e28e45d12"]<br>
     * }  <br>
     * @param taskOrderDTO
     * @return
     */
    @PostMapping("/cancelTaskOrder")
    public BaseResult<TaskOrderDTO> cancelTaTaskOrskOrder(@RequestBody TaskOrderDTO taskOrderDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if (null == taskOrderDTO || (CollectionUtils.isEmpty(taskOrderDTO.getTaskOrderIds()) && CollectionUtils.isEmpty(taskOrderDTO.getTaskOrderCodes()))){
            return new BaseResult(ResultCode.FAILED.getCode(), ResultCode.FAILED.getDesc(),i18nService.getValueFromI18n("platform.external.interface.paramIsEmpty"));
        }
        try {
            taskOrderDTO.setSiteId(siteId);
            taskOrderService.cancelTaskOrder(taskOrderDTO);
            return new BaseResult<>(ResultCode.SUCCESS.getCode(), i18nService.getValueFromI18n("platform.external.interface.cancelSuccess"), taskOrderDTO);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }

    }

    /**
     * 改变自定义任务参数
     * 修改自定任务的参数<br>
     * 请求示例:<br>
     * { <br>
     *  "taskId" : "dsaad123",<br>
     *  "params": {<br>
     *      "locationId" : "k18"<br>
     *  } <br>
     * }<br>
     * @param customTaskDTO
     * @return
     */
    @PostMapping(value = "/changeTaskParams", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity changeTaskParams(@RequestBody com.dao.scene.custom.dto.CustomTaskDTO customTaskDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        taskService.changeTaskParams(siteId,customTaskDTO.getTaskId(),customTaskDTO.getParams());
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 所有订单查询
     * 查询所有订单信息
     * @param
     * @return
     */
    @GetMapping(value = "/getOrders", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<com.dao.external.V2.dto.OrderDTO>> getOrders(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<TaskOrder> taskOrderList = taskOrderRepository.findAll();
        List<com.dao.external.V2.dto.OrderDTO> orderDTOS = new ArrayList<>();
        com.dao.external.V2.dto.OrderDTO orderDTO;
        for (TaskOrder taskOrder : taskOrderList){
            orderDTO = new com.dao.external.V2.dto.OrderDTO();
            orderDTO.setOrderCode(taskOrder.getOrderCode());
            orderDTO.setOrderId(taskOrder.getId());
            orderDTO.setOrderStatus(taskOrder.getStatus());
            orderDTO.setPriority(taskOrder.getPriority());
            orderDTO.setBatchNumber(taskOrder.getBatchNumber());
            orderDTO.setDepBatchNumber(taskOrder.getRelationBatchNumber());
            orderDTO.setBatchSortNumber(taskOrder.getBatchSortNumber());
            orderDTO.setTargetArrivalSequence(taskOrder.getArrivalSequence());
            orderDTO.setCreateTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(taskOrder.getCreateTime()), ZoneId.systemDefault()));
            orderDTO.setTaskIds(taskOrder.getTaskIds());
            orderDTO.setSourceLocationCode(taskOrder.getSource());
            orderDTO.setSourceLocationType(taskOrder.getSourceType());
            orderDTO.setTargetLocationCode(taskOrder.getTarget());
            orderDTO.setTargetLocationType(taskOrder.getTargetType());
            orderDTO.setLoadCode(taskOrder.getLoadCode());
            orderDTOS.add(orderDTO);
        }
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),orderDTOS);
    }

    /**
     * 订单查询
     * 根据订单编号查询订单信息
     * 请求示例：/dao/interface/V2/getOrderByCode?orderCode=001
     * @param
     * @return
     */
    @GetMapping(value = "/getOrderByCode", produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResult<List<com.dao.external.V2.dto.OrderDTO>> getOrderByCode(@RequestParam String orderCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<TaskOrder> taskOrderList = taskOrderRepository.findBySiteIdAndOrderCode(siteId, orderCode);
        List<com.dao.external.V2.dto.OrderDTO> orderDTOS = new ArrayList<>();
        com.dao.external.V2.dto.OrderDTO orderDTO;
        for (TaskOrder taskOrder : taskOrderList){
            orderDTO = new com.dao.external.V2.dto.OrderDTO();
            orderDTO.setOrderCode(taskOrder.getOrderCode());
            orderDTO.setOrderId(taskOrder.getId());
            orderDTO.setOrderStatus(taskOrder.getStatus());
            orderDTO.setPriority(taskOrder.getPriority());
            orderDTO.setBatchNumber(taskOrder.getBatchNumber());
            orderDTO.setDepBatchNumber(taskOrder.getRelationBatchNumber());
            orderDTO.setBatchSortNumber(taskOrder.getBatchSortNumber());
            orderDTO.setTargetArrivalSequence(taskOrder.getArrivalSequence());
            orderDTO.setCreateTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(taskOrder.getCreateTime()), ZoneId.systemDefault()));
            orderDTO.setTaskIds(taskOrder.getTaskIds());
            orderDTO.setSourceLocationCode(taskOrder.getSource());
            orderDTO.setSourceLocationType(taskOrder.getSourceType());
            orderDTO.setTargetLocationCode(taskOrder.getTarget());
            orderDTO.setTargetLocationType(taskOrder.getTargetType());
            orderDTO.setLoadCode(taskOrder.getLoadCode());
            orderDTOS.add(orderDTO);
        }
        return new BaseResult<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(),orderDTOS);
    }

    /**
     * 获取当前区域的激活地图
     * 根据区域ID查询当前激活的地图信息
     * 请求示例：/dao/interface/V2/getActiveMap
     * @param
     * @return
     */
    @GetMapping(name = "获取当前site的激活地图", value = "/getActiveMap")
    public MatrixMapDTO getActiveMap() {
        try {
            //todo
//            Integer siteId = siteIdThreadLocalManager.getSiteId();
//            Layout layout = mapService.getCachedActiveMapBysiteId(siteId);
//            MatrixMapDTO matrixMapDTO = new MatrixMapDTO(layout.getId(), layout.getName(), layout.getDesc(),
//                    layout.getSiteId(), null, null, layout.getActiveFlag(),
//                    matrixMap.getCellMap(), matrixMap.getTransform());
//            if (null != matrixMap.getLogicAreaList()) {
//                List<LogicMapDTO> logicMapDTOList = new ArrayList<>();
//                Iterator<LogicMap> logicMapIterator = matrixMap.getLogicAreaList().iterator();
//                while (logicMapIterator.hasNext()) {
//                    LogicMap logicMap = logicMapIterator.next();
//                    LogicMapDTO logicMapDTO = new LogicMapDTO(logicMap.getId(), logicMap.getName(), logicMap.getRestLocations(),
//                            logicMap.getSafeAreaLocationIds(), logicMap.getChargerList());
//                    if (null != logicMap.getRouteMap()){
//                        Map<String, ScopeDTO> scopeDTOMap = new HashMap<>();
//                        Iterator<Map.Entry<String, Scope>> scopeIterator = logicMap.getRouteMap().entrySet().iterator();
//                        while (scopeIterator.hasNext()) {
//                            Map.Entry<String, Scope> scopeEntry = scopeIterator.next();
//                            Scope scope = scopeEntry.getValue();
//                            ScopeDTO scopeDTO = new ScopeDTO(scope.getName(), scope.getCode(), scope.getDesc(),
//                                    scope.getBlockLocationIds(), scope.getRelations());
//                            scopeDTOMap.put(scopeEntry.getKey(), scopeDTO);
//                        }
//                        logicMapDTO.setRouteMap(scopeDTOMap);
//                    }
//
//                    logicMapDTOList.add(logicMapDTO);
//                }
//                matrixMapDTO.setLogicAreaList(logicMapDTOList);
//            }

            return null;
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), Util.getExceptionInfo(e));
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
}
