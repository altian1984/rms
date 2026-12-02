package com.dao.scene.custom;


import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.AlertItemType;
import com.dao.alert.entity.AlertType;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.error.ErrorLevel;
import com.dao.entity.load.LoadType;
import com.dao.entity.lock.LockCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageType;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.load.Load;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.action.ParamType;
import com.dao.entity.vehicle.VehicleType;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.load.LoadService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.RestCell;
import com.dao.matrixMap.entity.logic.Elevator;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.memory.GlobalMemory;
import com.dao.resource.entity.AppointResource;
import com.dao.entity.resource.ResourceGroup;
import com.dao.resource.entity.CustomTaskTrigger;
import com.dao.resource.entity.ResourceGroupBind;
import com.dao.resource.repository.CustomTaskTriggerRepository;
import com.dao.resource.repository.ResourceGroupBindRepository;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.resource.service.StorageLockService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.scene.custom.dto.*;
import com.dao.scene.custom.entity.*;
import com.dao.task.QuickTaskRepository;
import com.dao.task.TaskDispatcher;
import com.dao.task.TaskService;
import com.dao.task.dto.PathTaskDTO;
import com.dao.task.entity.QuickTask;
import com.dao.task.entity.VehicleScore;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskType;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleService;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class CustomTaskService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TaskDispatcher taskDispatcher;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private CustomTaskRepository customTaskRepository;

    @Autowired
    private TaskService taskService;

    @Autowired
    private QuickTaskRepository quickTaskRepository;

    @Autowired
    private CustomTaskTriggerRepository customTaskTriggerRepository;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private AlertCenterService alertCenterService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private ResourceGroupRepository resourceGroupRepository;

    @Autowired
    private ResourceGroupBindRepository resourceGroupBindRepository;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    @Autowired
    private StorageLockService storageLockService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;


    public VehicleTask runCustomTask(CustomTaskDTO customTaskDTO){
        VehicleTask vehicleTask = new VehicleTask();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(customTaskDTO.getSiteId());
        try {
            Boolean receive = formTemplateService.getParamValue(customTaskDTO.getSiteId(),"All","receiveTask",true);
            if(!receive){
                throw new RMSException(ResultCode.FAILED.getCode(), "当前无法接受任务");
            }
            CustomTask customTask = customTaskRepository.findBySiteIdAndCode(customTaskDTO.getSiteId(),customTaskDTO.getCode());
            if(customTask == null){
                CustomTask normalCustomTask = GlobalMemory.customTaskMap.get(customTaskDTO.getCode());
                if(normalCustomTask == null){
                    throw new RMSException(ResultCode.FAILED.getCode(), "当前没有[{}]任务",customTaskDTO.getCode());
                }
                String clone = Util.GSON.toJson(normalCustomTask);
                customTask = Util.GSON.fromJson(clone,CustomTask.class);
            }
            customTask.initActionCodes();
            vehicleTask.setCustomCode(customTask.getCode());
            if(customTaskDTO.getOrderId() == null){
                vehicleTask.setOrderId(customTask.getCode());
            }else{
                vehicleTask.setOrderId(customTaskDTO.getOrderId());
            }
            if (customTaskDTO.getCurrentStep() != null){
                vehicleTask.setCurrentStepId(customTaskDTO.getCurrentStep());
                vehicleTask.setActualTarget(customTaskDTO.getActualTarget());
                vehicleTask.setSwitchVehicle(true);
                vehicleTask.setLastTaskId(customTaskDTO.getLastTaskId());
            }
            vehicleTask.setRelationTaskId(customTaskDTO.getRelationTaskId());
            vehicleTask.setRelationFinishTaskId(customTaskDTO.getRelationFinishTaskId());
            vehicleTask.setCustomOrderCode(customTaskDTO.getCustomOrderCode());
            if(customTaskDTO.getItem() != null){
                vehicleTask.setItem(customTaskDTO.getItem());
            }else if(customTaskDTO.getParams() != null){
                Object item = customTaskDTO.getParams().get("item");
                if(item != null){
                    vehicleTask.setItem(String.valueOf(item));
                }
            }

            vehicleTask.setTaskId(customTaskDTO.getTaskId());
            if(customTask.getLabel() != null){
                vehicleTask.setCustomName(customTask.getLabel());
            }else{
                vehicleTask.setCustomName(customTask.getName());
            }
            vehicleTask.setVehicleTaskType(customTask.getVehicleTaskType());
            vehicleTask.setSiteId(customTaskDTO.getSiteId());
            vehicleTask.setUseNoGroupVehicle(customTask.getCustomStart().getUseNoGroupVehicle());
            vehicleTask.setTaskStatus(TaskStatus.New);
            if(customTaskDTO.getCreateCode() != null){
                vehicleTask.setCreatedByUser(customTaskDTO.getCreateCode());
                vehicleTask.setUpdatedByUser(customTaskDTO.getCreateCode());
            }
            if(customTaskDTO.getCreateLink() != null){
                vehicleTask.setCreateLink(customTaskDTO.getCreateLink());
            }

            if (customTaskDTO.getTriggerId() != null){
                vehicleTask.setTriggerId(customTaskDTO.getTriggerId());
            }

            if (customTaskDTO.getPriority() != null){
                vehicleTask.setJobPriority(customTaskDTO.getPriority());
            }else if(customTask.getPriority() != null){
                vehicleTask.setJobPriority(customTask.getPriority());
            }

            if (VehicleTaskType.CHARGE_RUN.toString().equals(customTask.getVehicleTaskType())){
                vehicleTask.setIsFullCharge(customTaskDTO.isFullCharger());
                vehicleTask.setChargingStrategyId(customTaskDTO.getChargingStrategyId());
            }

            if(customTaskDTO.getParams() != null && customTaskDTO.getParams().containsKey("appoint_vehicle")){
                Object appointVehicle = customTaskDTO.getParams().get("appoint_vehicle");
                if(appointVehicle instanceof Boolean){
                    Boolean flag = (Boolean) appointVehicle;
                    if(flag){
                        Map<String, VehicleScore> vehicleUniqueIds = taskDispatcher.findCanUseVehicles(vehicleTask,customTask,commonSiteMemory);
                        if(!CollectionUtils.isEmpty(vehicleUniqueIds)){
                            for(String vehicleUniqueId : vehicleUniqueIds.keySet()){
                                vehicleTask.setAppointedVehicleUniqueId(vehicleUniqueId);
                                break;
                            }
                        }
                    }
                }
            }
            AppointResource appointResource = customTask.getCustomStart().getVehicle();

            String type = ReplaceUtil.getResourceType(appointResource,null,null,null,customTaskDTO.getParams(),null);
            if(type != null && !CollectionUtils.isEmpty(appointResource.getCode())) {
                if (ParamType.VEHICLE.toString().equals(type)) {
                    Integer siteId = customTaskDTO.getSiteId();
                    String typeCode = null;
                    if(appointResource.getParamType() != null) {
                        if(appointResource.getParamType().startsWith("@")){
                            List<String> codes = ReplaceUtil.getParamValue(appointResource.getParamType(),customTaskDTO.getParams());
                            if(!CollectionUtils.isEmpty(codes)){
                                typeCode = codes.get(0);
                            }
                        }else{
                            typeCode = appointResource.getParamType();
                        }
                    }
                    List<String> results = new ArrayList<>();
                    for(String code : appointResource.getCode()){
                        if(code.startsWith("@")){
                            List<String> codes = ReplaceUtil.getParamValue(code,customTaskDTO.getParams());
                            if(!CollectionUtils.isEmpty(codes)){
                                for(String vehicle : codes){
                                    String vehicleUniqueId = vehicle;
                                    if(typeCode != null && !vehicleUniqueId.contains(typeCode)){
                                        vehicleUniqueId = Util.createId(siteId,typeCode,vehicle);
                                    }
                                    results.add(vehicleUniqueId);
                                }
                            }
                        }else{
                            if(typeCode != null && !code.contains(typeCode)){
                                results.add(Util.createId(siteId,typeCode,code));
                            }else{
                                results.add(code);
                            }
                        }
                    }
                    if(results.size() == 1){
                        vehicleTask.setAppointedVehicleUniqueId(results.get(0));
                    }
                }
            }
            String taskId = vehicleTask.getTaskId();
            if(taskId == null){
                taskId = ObjectId.get().toString();
            }
            commonSiteMemory.addVehicleCustomTask(taskId,customTask);
            vehicleTask.setTaskId(taskId);
            vehicleTask.setImmediately(customTask.isImmediately());
            vehicleTask.setCustomTaskDTO(customTaskDTO);
            vehicleTask.setRequestParams(customTaskDTO.getParams());
            try{
                synchronized (customTask.getCode()){
                    VehicleTask task = taskDispatcher.submit(vehicleTask);
                    if(task != null && task.getTaskId() != null){
                        return task;
                    }else{
                        commonSiteMemory.removeVehicleCustomTask(taskId);
                    }
                }
            }catch (Exception e){
                if(commonSiteMemory.getTaskFromPipelineByTaskId(taskId) == null && commonSiteMemory.getTaskFromExecute(taskId) == null){
                    commonSiteMemory.removeVehicleCustomTask(taskId);
                }
                if(VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType()) || VehicleTaskType.RUN_TO_REST.toString().equals(vehicleTask.getVehicleTaskType())){
                    String errCode = null;
                    String errMsg = null;
                    String errContent = null;
                    AlertItemType alertItemType = null;
                    if(VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())){
                        errCode = "CHARGER_NOT_FOUND";
                        errMsg = MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOCHARGERALERT;
                        errContent = MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOCHARGER;
                        alertItemType = AlertItemType.HARDWARE;
                    }else{
                        errCode = "NO_REST_POINT";
                        errMsg = MessageConstant.PLATFORM_RMSEXCEPTION_RUNRESTTASK_VEHICLE_NORESTALERT;
                        errContent = MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOREST;
                        alertItemType = AlertItemType.SYSTEM;
                    }
                    if(!CollectionUtils.isEmpty(vehicleTask.getCanUseVehicles())){
                        for (String vehicleUniqueId : vehicleTask.getCanUseVehicles()){
                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                            boolean isAlert = commonSiteMemory.checkAlert(AlertType.VEHICLE_ALERT, vehicleInfo.getVehicleCode(), null, vehicleInfo.getVehicleType(), errCode);
                            if (!isAlert){ //告警过不继续弹
                                alertCenterService.recordAlertCenter(AlertType.VEHICLE_ALERT, ErrorLevel.WARN, null, null, vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(), vehicleInfo.getVehicleModel(), vehicleTask.getSiteId(),
                                        errCode, errMsg, errContent, alertItemType, vehicleInfo.getVehicleCode());
                            }
                        }
                    }else if(vehicleTask.getAppointedVehicleUniqueId() != null){
                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleTask.getAppointedVehicleUniqueId());
                        boolean isAlert = commonSiteMemory.checkAlert(AlertType.VEHICLE_ALERT, vehicleInfo.getVehicleCode(), null, vehicleInfo.getVehicleType(), errCode);
                        if (!isAlert){ //告警过不继续弹
                            alertCenterService.recordAlertCenter(AlertType.VEHICLE_ALERT, ErrorLevel.WARN, null, null, vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(), vehicleInfo.getVehicleModel(), vehicleTask.getSiteId(),
                                    errCode, errMsg, errContent, alertItemType, vehicleInfo.getVehicleCode());
                        }
                    }
                }
                //throw new RMSException(ResultCode.FAILED.getCode(),e.getMessage());
                if(customTaskDTO.isNeedCatch()){
                    throw new RMSException(ResultCode.FAILED.getCode(),e.getMessage());
                }
            }
        }catch (Exception e){
//            if (!"CHARGE_RUN".equals(vehicleTask.getCustomCode()) || !"RUN_TO_REST".equals(vehicleTask.getCustomCode())){
//                throw new RMSException(ResultCode.FAILED.getCode(),e.getMessage());
//            }
            if(customTaskDTO.isNeedCatch()){
                throw new RMSException(ResultCode.FAILED.getCode(),e.getMessage());
            }
        }

        return null;
    }


    /**
     * 保存自定义任务
     * @return
     * @throws Exception
     */
    public CustomTask saveCustomTask(CustomTask customTask){
        CustomTask saveResult;
        String id = customTask.getId();
        if(customTask.getVehicleTaskType() == null){
            customTask.setVehicleTaskType(VehicleTaskType.CUSTOM.toString());
        }
        CustomStart customStart = customTask.getCustomStart();
        if(customStart == null){
            customStart = new CustomStart();
        }
        AppointResource appointResource = customStart.getVehicle();
        if(appointResource == null){
            appointResource = new AppointResource();
            appointResource.setType("AUTO");
        }
        customStart.setVehicle(appointResource);
        customTask.setCustomStart(customStart);
        if(id == null){
            saveResult = customTaskRepository.save(customTask);
        }else{
//            List<QuickTask> quickTasks = quickTaskRepository.findAllBysiteIdAndTaskCode(customTask.getSiteId(),customTask.getCode());
//            if(!CollectionUtils.isEmpty(quickTasks)){
//                throw new RMSException(ResultCode.FAILED.getCode(), "当前自定义任务存在绑定的快捷任务,请删除后修改!");
//            }
            LocalDateTime createTime = customTask.getCreateTime();
            String userName = UserThreadLocalManager.getUserName();
            customTask.setUpdateTime(LocalDateTime.now());
            customTask.setUpdatedByUser(userName);
            customTask.setCreateTime(createTime);
            saveResult = customTaskRepository.save(customTask);
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(saveResult.getSiteId());
        commonSiteMemory.addDBCustomTask(saveResult);
        return saveResult;
    }

    /**
     * 根据siteId获取自定义任务
     * @param siteId
     * @return
     */
    public List<CustomTask> getAllCustomTaskBySiteId(Integer siteId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<CustomTask> allBysiteId = new ArrayList<>(commonSiteMemory.getDbCustomTaskMap().values());
        List<String> customCodes = allBysiteId.stream().map(CustomTask::getCode).collect(Collectors.toList());
        List<CustomTask> customTasks = new ArrayList<>(GlobalMemory.customTaskMap.values());
        for(CustomTask customTask : customTasks){
            if(!customCodes.contains(customTask.getCode())){
                customTask.setSiteId(siteId);
                allBysiteId.add(customTask);
            }
        }
        return allBysiteId;
    }

    /**
     * 根据siteId获取自定义任务
     * @param siteId
     * @return
     */
    public List<CustomTask> getCustomTaskBySiteId(Integer siteId){
        List<CustomTask> allBySiteId = customTaskRepository.findAllBySiteId(siteId);
        Comparator<CustomTask> reversed = Comparator.comparing(CustomTask::getCreateTime).reversed();
        allBySiteId.sort(reversed);
        return allBySiteId;
    }


    /**
     * 根据id批量删除
     * @param ids
     * @return
     */
    public void deleteAllCustomTaskByIds(List<String> ids, Integer siteId){
        if(!CollectionUtils.isEmpty(ids)){
            ids.forEach(id->{
                //如果存在绑定的快捷任务 则跳出删除
                CustomTask customTask = customTaskRepository.findById(id).orElse(null);
                if(customTask!=null && !StringUtils.isEmpty(customTask.getCode())){
                    if(customTask.isReadOnly()){
                        throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CUSTOM_TASK_DELETE_READONLY);
                    }
                    List<QuickTask> quickTasks = quickTaskRepository.findAllBySiteIdAndTaskCode(customTask.getSiteId(),customTask.getCode());
                    if(!CollectionUtils.isEmpty(quickTasks)){
                        throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CUSTOM_TASK_DELETE_QUICKTASK);
                    }
                    //如果存在触发器任务则跳出删除
                    List<CustomTaskTrigger> triggerList = customTaskTriggerRepository.findAllBySiteId(customTask.getSiteId());
                    if(!CollectionUtils.isEmpty(triggerList)){
                        triggerList.forEach(item->{
                            if(!CollectionUtils.isEmpty(item.getCodes())){
                                item.getCodes().forEach(code->{
                                    if(customTask.getCode().equals(code)){
                                        throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CUSTOM_TASK_DELETE_TRIGGER);
                                    }
                                });
                            }
                        });
                    }
                }
            });
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<VehicleTask> allTask = new ArrayList<>();
            allTask.addAll(siteMemory.getAllPipelineTaskList());
            allTask.addAll(siteMemory.getAllExecuteTaskList());
            Map<String,String> deleteIds = new HashMap<>();
            for(String id : ids){
                CustomTask customTask = customTaskRepository.findById(id).orElse(null);
                if(customTask != null){
                    String code = customTask.getCode();
                    //看这个自定义任务有没有任务待做或者正在做，有就跳过，不删除绑定关系
                    boolean hasTask = allTask.stream().anyMatch(vehicleTask -> vehicleTask.getCustomCode().equals(code));
                    if (hasTask){
                        rmsLogService.trace(siteId,"任务[{}]有待执行或正在执行的任务，不能删除！", id);
                        throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_CUSTOMTASK_HASEXECUTETASK, customTask.getCode());
                        //continue;
                    }
                    deleteIds.put(id,code);
                    //删除的时候把产生的资源组也删了
                    resourceGroupRepository.deleteById(code);
                    //把绑定的关系也删掉
                    resourceGroupBindRepository.deleteBySiteIdAndResourceCode(siteId, code);
                    siteMemory.deleteResourceGroupByCode(code);
                }
            }
            //更新内存的资源组和资源组的绑定关系
            List<ResourceGroupBind> allResourceGroupBind = resourceGroupBindRepository.findAllBySiteId(siteId);
            siteMemory.updateResourceBindMap(siteId,allResourceGroupBind);
            //删除自定义任务
            customTaskRepository.deleteAllByIdIn(new ArrayList<>(deleteIds.keySet()));
            for(String code : deleteIds.values()){
                siteMemory.removeDBCustomTask(code);
            }
        }
    }

    /**
     * 获取自定义任务资源定义
     * @param
     */
    public List<CustomTargetParamDTO> getCustomParamType(Integer siteId) {

        List<CustomTargetParamDTO> result = new ArrayList<>();



        //Map<String,Map<String,List<CustomParamDTO>>> result = new HashMap<>();

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //小车类型的小车和支持的载具code
        Map<String,VehicleModel> vehicleTypeMap = commonSiteMemory.getAllVehicleModels();
        List<CustomParamDTO> vehicleTypes = new ArrayList<>();
        for(VehicleModel vehicleModel : vehicleTypeMap.values()){
            CustomParamDTO customParamDTO = new CustomParamDTO();
            List<VehicleInfo> vehicleInfos = commonSiteMemory.getVehicleInfoMap().values().stream().filter(vehicleInfo -> vehicleInfo.getVehicleModel().equals(vehicleModel.getCode())).collect(Collectors.toList());
            customParamDTO.setIds(vehicleInfos.stream().filter(vehicleInfo -> siteId.equals(vehicleInfo.getSiteId())).map(VehicleInfo::getVehicleCode).collect(Collectors.toList()));
            customParamDTO.setTypes(vehicleModel.getSupportLoadModels());
            customParamDTO.setCode(vehicleModel.getCode());
            String translate = vehicleService.getVehicleModelTranslate(siteId,vehicleModel.getCode());
            customParamDTO.setName(translate);
            vehicleTypes.add(customParamDTO);
        }

        CustomTargetParamDTO customTargetParamDTO = new CustomTargetParamDTO();
        customTargetParamDTO.setKey(ParamType.VEHICLE.toString());
        customTargetParamDTO.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_VEHICLE));
        customTargetParamDTO.setCustomTaskDTOS(vehicleTypes);
        result.add(customTargetParamDTO);

        //小车组支持的载具
        List<ResourceGroup> resourceGroups = commonSiteMemory.getModelTypeCustomGroups(ParamType.VEHICLE);
        List<CustomParamDTO> vehicleGroups = new ArrayList<>();

        if(!CollectionUtils.isEmpty(resourceGroups)){
            for(ResourceGroup resourceGroup : resourceGroups){

                CustomParamDTO customParamDTO = new CustomParamDTO();
                List<String> loads = new ArrayList<>();
                if(resourceGroup.getMembers() != null){
                    List<VehicleInfo> vehicleInfos = commonSiteMemory.getVehicleInfoMap().values().stream().filter(vehicleInfo -> resourceGroup.getMembers().contains(vehicleInfo.getId())).collect(Collectors.toList());
                    if(!CollectionUtils.isEmpty(vehicleInfos)){
                        for(VehicleInfo vehicleInfo : vehicleInfos){
                            VehicleModel vehicleModel = commonSiteMemory.getVehicleModelByVehicleUniqueId(vehicleInfo.getId());
                            if(vehicleModel != null){
                                loads.addAll(vehicleModel.getSupportLoadModels());
                            }
                        }
                    }
                }
                loads = loads.stream().distinct().collect(Collectors.toList());
                customParamDTO.setTypes(loads);
                customParamDTO.setIds(resourceGroup.getMembers());
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                vehicleGroups.add(customParamDTO);
            }
        }
        CustomTargetParamDTO vehicleGroup = new CustomTargetParamDTO();
        vehicleGroup.setKey(ParamType.VEHICLE+Constant.UNDERLINE+ParamType.GROUP);
        vehicleGroup.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_VEHICLE_GROUP));
        vehicleGroup.setCustomTaskDTOS(vehicleGroups);
        result.add(vehicleGroup);


        //载具资源 根据载具类型区分
        Map<String, Load> loadMap = commonSiteMemory.getLoadMap();
        Collection<LoadType> loadTypes = loadService.getAllLoadType(siteId);
        Map<String,List<Load>> loads = loadMap.values().stream().filter(load -> load.getType() != null).collect(Collectors.groupingBy(Load::getType));
//        for(VehicleType vehicleType : vehicleTypeMap.values()){
//            List<LoadType> supportLoadType= vehicleType.getSupportLoadType();
//            if(!CollectionUtils.isEmpty(supportLoadType)){
//                for(LoadType loadType : supportLoadType){
//                    if(loadType.getCode() != null && !loadTypes.containsKey(loadType.getCode())){
//                        loadTypes.put(loadType.getCode(),loadType);
//                    }
//                }
//            }
//        }
        List<CustomParamDTO> types = new ArrayList<>();

        for(LoadType loadType : loadTypes){
            CustomParamDTO customParamDTO = new CustomParamDTO();
            customParamDTO.setCode(loadType.getCode());
            String translation = loadService.getLoadTypeNameTranslation(loadType.getCode(),commonSiteMemory);
            customParamDTO.setName(translation);
            if(loads.get(loadType.getCode()) != null){
                customParamDTO.setIds(loads.get(loadType.getCode()).stream().map(Load::getLoadCode).collect(Collectors.toList()));
            }

            types.add(customParamDTO);
        }
        CustomTargetParamDTO load = new CustomTargetParamDTO();
        load.setKey(ParamType.LOAD.toString());
        load.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_LOAD));
        load.setCustomTaskDTOS(types);
        result.add(load);

        //根据载具组区分
        List<ResourceGroup> groups = commonSiteMemory.getModelTypeCustomGroups(ParamType.LOAD);
        List<CustomParamDTO> loadGroups = new ArrayList<>();
        if(!CollectionUtils.isEmpty(groups)){
            for(ResourceGroup resourceGroup : groups){
                if(resourceGroup.getMembers() == null){
                    continue;
                }
                CustomParamDTO customParamDTO = new CustomParamDTO();
                List<String> loadType = resourceGroup.getMembers().stream().filter(loadMap::containsKey).map(id->loadMap.get(id).getType()).distinct().collect(Collectors.toList());
                customParamDTO.setTypes(loadType);
                customParamDTO.setIds(resourceGroup.getMembers());
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                loadGroups.add(customParamDTO);
            }
        }
        CustomTargetParamDTO loadGroup = new CustomTargetParamDTO();
        loadGroup.setKey(ParamType.LOAD+Constant.UNDERLINE+ParamType.GROUP);
        loadGroup.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_LOAD_GROUP));
        loadGroup.setCustomTaskDTOS(loadGroups);
        result.add(loadGroup);

        //点位
        CustomTargetParamDTO cell = new CustomTargetParamDTO();
        cell.setKey(ParamType.CELL.toString());
        cell.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_CELL));
        result.add(cell);

        //存储点组
        List<ResourceGroup> cellGroups = commonSiteMemory.getModelTypeCustomGroups(ParamType.CELL);

        List<CustomParamDTO> cells = new ArrayList<>();
        if(!CollectionUtils.isEmpty(cellGroups)){
            for(ResourceGroup resourceGroup : cellGroups){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                cells.add(customParamDTO);
            }
        }
        CustomTargetParamDTO cellGroup = new CustomTargetParamDTO();
        cellGroup.setKey(ParamType.CELL+Constant.UNDERLINE+ParamType.GROUP);
        cellGroup.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_CELL_GROUP));
        cellGroup.setCustomTaskDTOS(cells);
        result.add(cellGroup);


        //旋转点位
        CustomTargetParamDTO rotate = new CustomTargetParamDTO();
        rotate.setKey(ParamType.ROTATE.toString());
        rotate.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_ROTATE));
        result.add(rotate);

        //旋转点组
        List<ResourceGroup> rotationGroup = commonSiteMemory.getModelTypeCustomGroups(ParamType.ROTATE);

        List<CustomParamDTO> rotation = new ArrayList<>();
        if(!CollectionUtils.isEmpty(rotationGroup)){
            for(ResourceGroup resourceGroup : rotationGroup){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                rotation.add(customParamDTO);
            }
        }
        CustomTargetParamDTO rotationGroups = new CustomTargetParamDTO();
        rotationGroups.setKey(ParamType.ROTATE+Constant.UNDERLINE+ParamType.GROUP);
        rotationGroups.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_ROTATE_GROUP));
        rotationGroups.setCustomTaskDTOS(rotation);
        result.add(rotationGroups);

        //站点
        List<CustomParamDTO> station = new ArrayList<>();
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if(layout != null){
            Map<String, Station> stationMap = MatrixMapUtil.getAllStations(layout);
            for(Map.Entry<String,Station> stationEntry:stationMap.entrySet()){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(stationEntry.getValue().getCode());
                customParamDTO.setName(stationEntry.getValue().getName());
                station.add(customParamDTO);
            }
            CustomTargetParamDTO stationParam = new CustomTargetParamDTO();
            stationParam.setKey(ParamType.STATION.toString());
            stationParam.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_STATION));
            stationParam.setCustomTaskDTOS(station);
            result.add(stationParam);
        }

        //站点组
        List<ResourceGroup> stationGroups = commonSiteMemory.getModelTypeCustomGroups(ParamType.STATION);

        List<CustomParamDTO> stations = new ArrayList<>();
        if(!CollectionUtils.isEmpty(stationGroups)){
            for(ResourceGroup resourceGroup : stationGroups){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                stations.add(customParamDTO);
            }
        }
        CustomTargetParamDTO stationGroup = new CustomTargetParamDTO();
        stationGroup.setKey(ParamType.STATION+Constant.UNDERLINE+ParamType.GROUP);
        stationGroup.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_STATION_GROUP));
        stationGroup.setCustomTaskDTOS(stations);
        result.add(stationGroup);

        //储位
        Map<String, Storage> storageMap = commonSiteMemory.getStorageMap();
        Map<String, StorageType> storageTypeMap = commonSiteMemory.getAllStorageType();
        Map<String,List<Storage>> storageTypes = storageMap.values().stream().collect(Collectors.groupingBy(Storage::getStorageType));

        List<CustomParamDTO> storageType = new ArrayList<>();
        for(StorageType storageType1 : storageTypeMap.values()){
            CustomParamDTO customParamDTO = new CustomParamDTO();
            customParamDTO.setCode(storageType1.getCode());
            String storageKey = null;
            if(storageType1.getKey() != null){
                storageKey = storageType1.getKey();

            }else if(storageType1.getName() != null){
                storageKey = storageType1.getName();
            }else{
                storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE + storageType1.getCode();
            }
            String translation = i18nService.getValueFromI18n(storageKey);
            customParamDTO.setName(translation);
            List<Storage> storages = storageTypes.get(storageType1.getCode());
            if(storages != null){
                customParamDTO.setIds(storages.stream().map(Storage::getCode).collect(Collectors.toList()));
            }

            storageType.add(customParamDTO);
        }
        CustomTargetParamDTO storage = new CustomTargetParamDTO();
        storage.setKey(ParamType.STORE.toString());
        storage.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_STORE));
        storage.setCustomTaskDTOS(storageType);
        result.add(storage);


        //储位组
        List<ResourceGroup> storeGroups = commonSiteMemory.getModelTypeCustomGroups(ParamType.STORE);
        List<CustomParamDTO> storageGroups = new ArrayList<>();
        if(!CollectionUtils.isEmpty(storeGroups)){
            for(ResourceGroup resourceGroup : storeGroups){
                if(resourceGroup.getMembers() == null){
                    continue;
                }
                CustomParamDTO customParamDTO = new CustomParamDTO();
                List<String> storeTypes = resourceGroup.getMembers().stream().filter(storageMap::containsKey).map(id->storageMap.get(id).getStorageType().toString()).distinct().collect(Collectors.toList());
                customParamDTO.setTypes(storeTypes);
                customParamDTO.setIds(resourceGroup.getMembers());
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                storageGroups.add(customParamDTO);
            }
        }
        CustomTargetParamDTO storageGroup = new CustomTargetParamDTO();
        storageGroup.setKey(ParamType.STORE+Constant.UNDERLINE+ParamType.GROUP);
        storageGroup.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_STORE_GROUP));
        storageGroup.setCustomTaskDTOS(storageGroups);
        result.add(storageGroup);

        //休息点
        List<CustomParamDTO> rests = new ArrayList<>();
        List<RestCell> restCells = MatrixMapUtil.getAllRestCell(layout);
        if(!CollectionUtils.isEmpty(restCells)){
            for(RestCell restCell : restCells){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(restCell.getCode());
                customParamDTO.setName(restCell.getName());
                rests.add(customParamDTO);
            }
        }
        CustomTargetParamDTO rest = new CustomTargetParamDTO();
        rest.setKey(ParamType.REST.toString());
        rest.setCustomTaskDTOS(rests);
        rest.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_REST));
        result.add(rest);

        //安全区
        CustomTargetParamDTO safe = new CustomTargetParamDTO();
        safe.setKey(ParamType.SAFETY.toString());
        safe.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_SAFETY));
        result.add(safe);

        List<ResourceGroup> safeGroups = commonSiteMemory.getModelTypeCustomGroups(ParamType.SAFETY);

        List<CustomParamDTO> safes = new ArrayList<>();
        if(!CollectionUtils.isEmpty(safeGroups)){
            for(ResourceGroup resourceGroup : safeGroups){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                safes.add(customParamDTO);
            }
        }

        CustomTargetParamDTO safeGroup = new CustomTargetParamDTO();
        safeGroup.setKey(ParamType.SAFETY+Constant.UNDERLINE+ParamType.GROUP);
        safeGroup.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_SAFETY_GROUP));
        safeGroup.setCustomTaskDTOS(safes);
        result.add(safeGroup);


        //充电桩
        CustomTargetParamDTO charger = new CustomTargetParamDTO();
        charger.setKey(ParamType.CHARGER.toString());
        charger.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_CHARGER));
        result.add(charger);


        List<ResourceGroup> chargerGroups = commonSiteMemory.getModelTypeCustomGroups(ParamType.CHARGER);

        List<CustomParamDTO> chargers = new ArrayList<>();
        if(!CollectionUtils.isEmpty(chargerGroups)){
            for(ResourceGroup resourceGroup : chargerGroups){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                chargers.add(customParamDTO);
            }
        }
        CustomTargetParamDTO chargerGroup = new CustomTargetParamDTO();
        chargerGroup.setKey(ParamType.CHARGER+Constant.UNDERLINE+ParamType.GROUP);
        chargerGroup.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_CHARGER_GROUP));
        chargerGroup.setCustomTaskDTOS(chargers);
        result.add(chargerGroup);

        //电梯
        CustomTargetParamDTO elevator = new CustomTargetParamDTO();
        elevator.setKey(ParamType.ELEVATOR.toString());
        elevator.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_ELEVATOR));
        List<CustomParamDTO> elevators = new ArrayList<>();
        if(layout != null && !CollectionUtils.isEmpty(layout.getElevatorList())){
            for(Elevator elevator1 : layout.getElevatorList()){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(elevator1.getCode());
                customParamDTO.setName(elevator1.getName());
                elevators.add(customParamDTO);
            }
        }
        elevator.setCustomTaskDTOS(elevators);
        result.add(elevator);


        List<ResourceGroup> elevatorGroups = commonSiteMemory.getModelTypeCustomGroups(ParamType.ELEVATOR);

        List<CustomParamDTO> group = new ArrayList<>();
        if(!CollectionUtils.isEmpty(elevatorGroups)){
            for(ResourceGroup resourceGroup : elevatorGroups){
                CustomParamDTO customParamDTO = new CustomParamDTO();
                customParamDTO.setCode(resourceGroup.getCode());
                customParamDTO.setName(resourceGroup.getGroupName());
                group.add(customParamDTO);
            }
        }
        CustomTargetParamDTO elevatorGroup = new CustomTargetParamDTO();
        elevatorGroup.setKey(ParamType.ELEVATOR+Constant.UNDERLINE+ParamType.GROUP);
        elevatorGroup.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_ELEVATOR_GROUP));
        elevatorGroup.setCustomTaskDTOS(group);
        result.add(elevatorGroup);

        //等待点
        CustomTargetParamDTO waitCellParamDTO = new CustomTargetParamDTO();
        waitCellParamDTO.setKey(ParamType.TASK_CELL.toString());
        waitCellParamDTO.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_TASKCELL));
        List<CustomParamDTO> waitCells = new ArrayList<>();
        if(layout != null){
            Map<String,LogicMap> logicAreaList = layout.getAreaList();
            for(LogicMap logicMap : logicAreaList.values()){
                List<String> taskCellIds = logicMap.getTaskLocationIds();
                if (!CollectionUtils.isEmpty(taskCellIds)){
                    for(String taskLocationId : taskCellIds){
                        CustomParamDTO customParamDTO = new CustomParamDTO();
                        customParamDTO.setCode(taskLocationId);
                        customParamDTO.setName(taskLocationId);
                        waitCells.add(customParamDTO);
                    }
                }
            }
        }
        waitCellParamDTO.setCustomTaskDTOS(waitCells);
        result.add(waitCellParamDTO);

        //旋转点位
        CustomTargetParamDTO angle = new CustomTargetParamDTO();
        angle.setKey(ParamType.ANGLE.toString());
        angle.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_ANGLE));
        result.add(angle);

        return result;
    }

    /**
     * 获取需要锁的资源
     * @return
     */
    public Map<String,Map<String,List<String>>> getLockResource() {

        List<String> lockTime = Arrays.asList(LockTime.BeginTaskStart.toString(),LockTime.BeginStepTaskStart.toString(),LockTime.NO.toString());
        List<String> unLockTime = Arrays.asList(LockTime.AfterTaskEnd.toString(),LockTime.AfterActionEnd.toString(),LockTime.AfterStepTaskEnd.toString());

        Map<String,List<String>> lock = new HashMap<>();

        lock.put(Constant.LOCK,lockTime);
        lock.put(Constant.UNLOCK,unLockTime);

        Map<String,Map<String,List<String>>> lockResource = new HashMap<>();
        lockResource.put(ParamType.TARGET.toString(),lock);
        lockResource.put(ParamType.STORE.toString(),lock);
        lockResource.put(ParamType.LOAD.toString(),lock);
        return lockResource;
    }

    /**
     * 根据任务获取当前的自定义任务模版
     * @param taskId
     * @param siteId
     * @return
     */
    public CustomTask getCustomTaskByTaskId(Integer siteId,String taskId){
        if(taskId == null || siteId == null){
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return commonSiteMemory.getVehicleCustomTask(taskId);
    }

    /**
     * 根据任务获取当前的自定义任务模版
     * @param customCode
     * @param siteId
     * @return
     */
    public CustomTask getCustomTaskByCustomCode(Integer siteId,String customCode){
        if(customCode == null || siteId == null){
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        CustomTask customTask = commonSiteMemory.getDBCustomTask(customCode);
        if(customTask == null){
            customTask = GlobalMemory.customTaskMap.get(customCode);
        }
        return customTask;
    }

    /**
     * 获取基础任务的customCode
     * @param siteId
     * @param vehicleUniqueId
     * @param vehicleTaskType
     * @return
     */
    public String getNormalTaskCustomCode(Integer siteId,String vehicleUniqueId,VehicleTaskType vehicleTaskType){
        String customCode = null;
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<ResourceGroup> canUseChargerCustom = null;
        List<ResourceGroup> resourceGroups = null;
        if(vehicleUniqueId != null){
            resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleUniqueId,ParamType.TASK.toString()+ Constant.UNDERLINE+ vehicleTaskType.toString());
            Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
            if(vehicle != null){
                if(resourceGroups == null){
                    resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString()+Constant.UNDERLINE+ParamType.TYPE,vehicle.getVehicleType(),ParamType.TASK.toString()+ Constant.UNDERLINE+ vehicleTaskType.toString());
                }
            }
        }

        if(!CollectionUtils.isEmpty(resourceGroups)){
            canUseChargerCustom = resourceGroups.stream().filter(resourceGroup -> !CollectionUtils.isEmpty(resourceGroup.getMembers())).collect(Collectors.toList());
        }
        if(CollectionUtils.isEmpty(canUseChargerCustom)){
            CustomTask customTask = GlobalMemory.customTaskMap.get(vehicleTaskType.toString());
            if(customTask != null){
                customCode = customTask.getCode();
            }
        }else{
            ResourceGroup resourceGroup = canUseChargerCustom.get(0);
            customCode = resourceGroup.getMembers().get(0);
        }
        return customCode;
    }

    public Map<ActionExecuteType, String> getActionExecuteType() {
        List<ActionExecuteType> actionExecuteTypeList = Arrays.asList(ActionExecuteType.values());
        Map<ActionExecuteType, String> actionExecuteTypeTranslate = new HashMap<>();
        String key = MessageConstant.PLATFORM_CUSTOM_ACTIONEXECUTETYPE;
        for (ActionExecuteType actionExecuteType : actionExecuteTypeList){
//            if (ActionExecuteType.SPLIT.equals(actionExecuteType)){
//                continue;
//            }
            String value = i18nService.getValueFromI18n(key + actionExecuteType.toString());
            actionExecuteTypeTranslate.put(actionExecuteType,value);
        }
        return actionExecuteTypeTranslate;
    }

    /**
     * 抢资源失败，尝试解除已获取资源
     * @param vehicleTask
     */
    public void unLockCustomResource(VehicleTask vehicleTask,CommonSiteMemory commonSiteMemory){
        if(!TaskStatus.New.equals(vehicleTask.getTaskStatus())){
            return;
        }
        Integer currentStep = vehicleTask.getCurrentStepId();
        if(currentStep == null){
            currentStep = 0;
        }
        boolean unlock = false;
        if(currentStep == 0){
            unlock = true;
        }else{
            //可能是因为当前任务是从其他任务上切换过来的
            //那就看下任务的路径有没有计算过
            //没有也清除资源锁
            Map<Integer,Map<String, PathTaskDTO>> tasks = vehicleTask.getVehicleStepTasks();
            if(CollectionUtils.isEmpty(tasks)){
                unlock = true;
            }
        }
        if(unlock){
            //rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]无法执行,解除任务锁中资源!",vehicleTask.getTaskId());
            commonSiteMemoryService.unBindVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),vehicleTask.getTaskId(),commonSiteMemory);
            targetLocationLockService.unlockTargetLocationLockedByTask(commonSiteMemory.getSiteId(),vehicleTask.getTaskId(),null);
            commonSiteMemoryService.unLockLoadsByTaskId(vehicleTask.getTaskId(),commonSiteMemory);
            storageLockService.unlockStoreCellsByTaskId(commonSiteMemory.getSiteId(),vehicleTask.getTaskId());
            commonSiteMemory.unlockAreaByTask(vehicleTask.getTaskId(),Util.createId(vehicleTask.getSiteId(),vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()));
            if(VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())){
                commonSiteMemoryService.unlockChargerByVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),vehicleTask.getTaskId(),commonSiteMemory);
            }
            vehicleTask.setCurrentVehicleCode(null);
            vehicleTask.setVehicleType(null);
            vehicleTask.setVehicleModel(null);
            vehicleTask.setLoads(null);
            vehicleTask.setStation(null);
        }
    }

    /**
     * 获取资源锁情况
     * @param customAction
     * @return
     */
    public Map<String,Boolean> getResourceLock(CustomTask customTask,CustomAction customAction,Integer currentStep,int step){
        Map<String,Boolean> lock = new HashMap<>();
        LockTime resourceTime = customAction.getResourceTime(customTask.getCustomExecuteSequenceMap());
        Map<String,LockTime> lockTimes = customAction.getLockTimes();
        int index = step;
        if(customAction.getExecuteSequenceCode() != null && customAction.getExecuteStep() != null){
            index = customAction.getExecuteStep();
        }

        //就是当前节点
        //任务开始前就需要锁定的
        if(!CollectionUtils.isEmpty(lockTimes)){
            if(currentStep.intValue() == index){
                lock.put(Constant.TARGET,!LockTime.NO.equals(lockTimes.get(Constant.TARGET)));
                if(lockTimes.containsKey(ParamType.STORE.toString())){
                    lock.put(Constant.STORE,!LockTime.NO.equals(lockTimes.get(ParamType.STORE.toString())));
                }
                if(lockTimes.containsKey(ParamType.LOAD.toString())){
                    lock.put(ParamType.LOAD.toString(),!LockTime.NO.equals(lockTimes.get(ParamType.LOAD.toString())));
                }
            }else{
                lock.put(Constant.TARGET,checkLockTime(resourceTime,lockTimes.get(Constant.TARGET)));
                lock.put(Constant.STORE,checkLockTime(resourceTime,lockTimes.get(ParamType.STORE.toString())));
                lock.put(ParamType.LOAD.toString(),checkLockTime(resourceTime,lockTimes.get(ParamType.LOAD.toString())));
            }
        }else{
            lock.put(Constant.TARGET,false);
        }
        return lock;
    }

    public Boolean checkLockTime(LockTime resourceTime,LockTime lockTime){
        Boolean flag = null;
        if(lockTime != null){
            flag = false;
            if(!LockTime.NO.equals(lockTime)){
                if(LockTime.WithResourceTime.equals(lockTime)){
                    if(LockTime.BeginTaskStart.equals(resourceTime)){
                        flag = true;
                    }
                }
            }
        }
        return flag;
    }

    public VehicleTask driveAway(CommonSiteMemory commonSiteMemory,String useVehicleUniqueId,String locationId,VehicleTask prepareTask,List<String> canUseVehicle,List<LockCell> lockCells){
        Integer siteId = commonSiteMemory.getSiteId();
        try {
            if (null != locationId && !locationId.isEmpty()) {
                boolean driveAway = formTemplateService.getParamValue(commonSiteMemory.getSiteId(), "All", "driveAway", true);
                if(!driveAway){
                    return null;
                }

                String taskId = prepareTask.getTaskId();
                //如果任务是回休息区的是否要驱赶
                boolean restDriveAway = formTemplateService.getParamValue(commonSiteMemory.getSiteId(), "All", "restDriveAway", false);
                if(!restDriveAway){
                    if(VehicleTaskType.RUN_TO_REST.toString().equals(prepareTask.getVehicleTaskType())){
                        rmsLogService.debug(siteId,"任务[{}]目标是回休息区任务不参与驱赶小车!",taskId,locationId);
                        return null;
                    }
                }
                LockCell lockTargetCellValue = commonSiteMemory.getVehicleTargetCellMap().get(locationId);
                if(lockTargetCellValue != null && lockTargetCellValue.getVehicleUniqueId() != null && !useVehicleUniqueId.equals(lockTargetCellValue.getVehicleUniqueId())){
                    driveAwayVehicle(lockTargetCellValue,commonSiteMemory,taskId,canUseVehicle);
                }else{
                    //判断任务目标点锁
                    boolean flag = formTemplateService.getParamValue(commonSiteMemory.getSiteId(), "All", "restCancel", false);
                    if(flag){
                        LockCell taskLockTarget = commonSiteMemory.getTargetCellValueMap().get(locationId);
                        if(taskLockTarget != null && !taskId.equals(taskLockTarget.getTaskId())){
                            VehicleTask currentTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskLockTarget.getTaskId());
                            if(currentTask == null){
                                currentTask = commonSiteMemory.getTaskFromExecute(taskLockTarget.getTaskId());
                            }
                            if(currentTask != null
                                    && VehicleTaskType.RUN_TO_REST.toString().equals(currentTask.getVehicleTaskType())
                                    && !useVehicleUniqueId.equals(Util.createId(siteId,currentTask.getVehicleModel(),currentTask.getCurrentVehicleCode()))){
                                //准备取消回休息区任务
                                if(commonSiteMemory.checkTaskNeedCancel(currentTask.getTaskId()) != null){
                                    //rmsLogService.debug(siteId,"任务[{}]目标[{}]已经取消小车[{}]回休息区任务[{}]!",taskId,locationId,currentTask.getCurrentVehicleCode(),currentTask.getTaskId());
                                }else{
                                    rmsLogService.debug(siteId,"任务[{}]目标[{}]需要取消小车[{}]回休息区任务[{}]!",taskId,locationId,currentTask.getCurrentVehicleCode(),currentTask.getTaskId());
                                    currentTask.setRestAfterCancel(true);
                                    currentTask.setFinishWaitTaskId(taskId);
                                    commonSiteMemory.taskCancel(currentTask.getTaskId(),false);
                                }
                            }
                        }
                    }
                    if(!CollectionUtils.isEmpty(lockCells)){
                        for(LockCell lockCell : lockCells){
                            driveAwayVehicle(lockCell,commonSiteMemory,taskId,canUseVehicle);
                        }
                    }
                }
            }
        }catch (Exception e){
            rmsLogService.error(siteId, "任务[{}]移开空闲车失败{}!",prepareTask.getTaskId(), Util.getExceptionInfo(e));
        }
        return null;
    }

    public VehicleTask driveAwayVehicle(LockCell lockTargetCellValue,CommonSiteMemory commonSiteMemory,String taskId,List<String> canUseVehicle){
        if(lockTargetCellValue == null || lockTargetCellValue.getTaskId() != null){
            return null;
        }
        Integer siteId = commonSiteMemory.getSiteId();
        String locationId = lockTargetCellValue.getLocationId();
        String vehicleUniqueId = lockTargetCellValue.getVehicleUniqueId();
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
        VehicleTask vehicleTask = null;
        //小车没有任务锁
        //小车处于空闲或者等待状态或者刚登陆
        if (null != vehicleInfo && commonSiteMemory.getVehicleLockerKeyMap().get(vehicleUniqueId) == null) {
            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
            rmsLogService.debug(siteId,"任务[{}]目标[{}]需要挪开小车[{}]!",taskId,locationId,vehicleInfo.getVehicleCode());
            if(vehicleWorkStatusDTO != null && (vehicleWorkStatusDTO.getVehicleStatus() == null || VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus()) || VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()))){
                boolean flag = formTemplateService.getParamValue(commonSiteMemory.getSiteId(), "All", "driveAwayCanUseVehicle", true);
                if(!flag){
                    flag = CollectionUtils.isEmpty(canUseVehicle) || !canUseVehicle.contains(vehicleInfo.getId());
                    if(!flag){
                        rmsLogService.debug(siteId,"任务[{}]目标[{}]需要小车[{}]在任务可用范围内，不尝试驱赶!",taskId,locationId,vehicleInfo.getVehicleCode());
                    }
                }
                if(flag){
                    String customCode = getNormalTaskCustomCode(siteId,vehicleInfo.getId(),VehicleTaskType.RUN_TO_REST);
                    if(!StringUtils.isEmpty(customCode)){
                        CustomTask customTask = getCustomTaskByCustomCode(siteId,customCode);
                        if(customTask != null){
                            CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                            customTaskDTO.setCode(customCode);
                            customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
                            customTaskDTO.setSiteId(siteId);
                            Map<String,Object> params = new HashMap<>();
                            params.put("vehicle",Arrays.asList(vehicleInfo.getId()));
                            params.put("appoint_vehicle",true);
                            params.put("blockLocations",Arrays.asList(locationId));
                            customTaskDTO.setOrderId(taskId);
                            customTaskDTO.setParams(params);
                            vehicleTask = runCustomTask(customTaskDTO);
                            return vehicleTask;
                        }
                    }
                }
            }
        }
        return null;
    }
}
