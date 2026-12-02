package com.dao.scene.custom;

import com.dao.entity.load.LoadSpecification;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.entity.resource.RandomSort;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.util.*;
import com.google.gson.reflect.TypeToken;
import com.dao.common.SortType;
import com.dao.common.lock.TemporaryLockCellValue;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockRes;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageModel;
import com.dao.entity.storage.StorageType;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.mapc.AStarShortestPath;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.matrixMap.entity.logic.Elevator;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.resource.entity.AppointResource;
import com.dao.resource.service.StorageLockService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.scene.custom.entity.*;
import com.dao.storage.StorageModelRepository;
import com.dao.task.*;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.entity.*;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.MessageConstant;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class AbstractResourceService implements CustomResourceService{

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    protected TaskFailedReasonService taskFailedReasonService;

    @Autowired
    protected TaskLimiterService taskLimiterService;

    @LazyInjectOnce
    protected CustomTaskService customTaskService;

    @Autowired
    protected FormTemplateService formTemplateService;

    @Autowired
    protected TaskRepository taskRepository;

    @Autowired
    protected TaskPathService pathService;

    @Autowired
    protected MatrixMapService mapService;

    @Autowired
    protected TaskBuildService taskBuildService;

    @Autowired
    protected StorageModelRepository storageModelRepository;

    @Autowired
    protected TargetLocationLockService targetLocationLockService;

    @Autowired
    protected StorageLockService storageLockService;

    @LazyInjectOnce
    protected TaskService taskService;


    @Override
    public Load getTaskCanUseLoad(List<TaskLimiter> taskLimiters,List<String> codes,List<CustomLoadParam> vehicleContainers,CustomLoadParam fetchLoad,
                                  String actionCode,String nextActionCode,String type,String paramType,String currentLocationId,
                                  Boolean needLockStore,Boolean needLockTarget,Boolean needLockLoad,
                                  CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,VehicleInfo vehicleInfo,
                                  MemoryNeedLockDTO memoryNeedLockDTO,
                                  Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare) {
        Load load = getTaskCanUseLoad(taskLimiters, codes, vehicleContainers, fetchLoad, actionCode, nextActionCode, type, paramType, currentLocationId, needLockStore, needLockTarget, needLockLoad, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare,true);
        if(load == null){
            load = getTaskCanUseLoad(taskLimiters, codes, vehicleContainers, fetchLoad, actionCode, nextActionCode, type, paramType, currentLocationId, needLockStore, needLockTarget, needLockLoad, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare,false);
        }
        return load;
    }

    public Load getTaskCanUseLoad(List<TaskLimiter> taskLimiters,List<String> codes,List<CustomLoadParam> vehicleContainers,CustomLoadParam fetchLoad,
                                  String actionCode,String nextActionCode,String type,String paramType,String currentLocationId,
                                  Boolean needLockStore,Boolean needLockTarget,Boolean needLockLoad,
                                  CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,VehicleInfo vehicleInfo,
                                  MemoryNeedLockDTO memoryNeedLockDTO,
                                  Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare,boolean needBalance){
        //查看是否已经拿过资源
        Integer siteId = commonSiteMemory.getSiteId();
        String loadUniqueId = null;
        if(memoryNeedLockDTO.getLoadMaps() != null && !CollectionUtils.isEmpty(memoryNeedLockDTO.getLoadMaps().get(actionCode))){
            String loadId = memoryNeedLockDTO.getLoadMaps().get(actionCode).get(0);
            String loadType = memoryNeedLockDTO.getLoadType();
            loadUniqueId = Util.createId(siteId,loadType,loadId);
        }

        if(loadUniqueId == null && !CollectionUtils.isEmpty(memoryNeedLockDTO.getLoads()) && memoryNeedLockDTO.getLoadType() != null){
            loadUniqueId = Util.createId(siteId,memoryNeedLockDTO.getLoadType(),memoryNeedLockDTO.getLoads().get(0));
        }

        if(loadUniqueId == null){
            //尝试去已准备资源里面拿
            loadUniqueId = getStepResource(commonSiteMemory,vehicleTask,actionCode,appointTarget,ParamType.LOAD);
        }

        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        SysCell currentCell = layout.getSysCellMap().get(currentLocationId);


        List<String> loads = new ArrayList<>();
        List<ResourceScore> scores = new ArrayList<>();

        //获取实际的货架id
        //通过优先级排序进行打分
        boolean useLockLoad = false;
        if(loadUniqueId != null){
            if(CollectionUtils.isEmpty(codes)){
                useLockLoad = true;
            }else{
                if(type.contains(ParamType.GROUP.toString())){
                    List<String> members = commonSiteMemory.getCustomGroupCodes(codes);
                    if(!CollectionUtils.isEmpty(members) && members.contains(loadUniqueId)){
                        useLockLoad = true;
                    }
                }else{
                    for(String code : codes){
                        String load = code;
                        if(paramType != null && !code.contains(paramType)){
                            load = Util.createId(vehicleTask.getSiteId(),paramType,code);
                        }
                        if(load.equals(loadUniqueId)){
                            useLockLoad = true;
                            break;
                        }
                    }
                }
            }
        }

        if(useLockLoad){
            loads.add(loadUniqueId);
        }else{
            VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
            if(type.contains("GROUP")){
                String key = Util.createId(actionCode,ParamType.LOAD);
                if(vehicleTask.getActualTarget().containsKey(key)){
                    String loadId = String.valueOf(vehicleTask.getActualTarget().get(key));
                    return getLoadFromStorage(taskLimiters, Collections.singletonList(loadId),vehicleContainers,fetchLoad,actionCode,nextActionCode,needLockStore,needLockTarget,needLockLoad,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                }
                if(CollectionUtils.isEmpty(codes)){
                    codes = new ArrayList<>();
                    //没有指定组内容
                    //根据小车所在组查找载具组
                    //根据小车类型所在组查找载具组
                    List<ResourceGroup> resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleInfo.getId(),ParamType.LOAD.toString());
                    if(!CollectionUtils.isEmpty(resourceGroups)){
                        codes.addAll(resourceGroups.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));
                    }
                    resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE+"_"+ParamType.TYPE,vehicleInfo.getVehicleType(),ParamType.LOAD.toString());
                    if(!CollectionUtils.isEmpty(resourceGroups)){
                        codes.addAll(resourceGroups.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));
                    }
                }
                List<ResourceGroup> customGroups = commonSiteMemory.getCustomGroups(codes);
                if(!CollectionUtils.isEmpty(customGroups)){
                    for(ResourceGroup resourceGroup : customGroups){
                        TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,resourceGroup.getCode(),type,vehicleTask,commonSiteMemory,false,needBalance);
                        if(taskLimiter != null){
                            continue;
                        }
                        if(SortType.Random.equals(resourceGroup.getSortType()) && RandomSort.RandomValue.equals(resourceGroup.getRandomSortWay())){

                            loads = new ArrayList<>(resourceGroup.getMembers());
                            Collections.shuffle(loads);
                            String loadId = loads.get(0);
                            Load load = getLoadFromStorage(taskLimiters, Collections.singletonList(loadId),vehicleContainers,fetchLoad,actionCode,nextActionCode,needLockStore,needLockTarget,needLockLoad,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                            if(load != null){
                                return load;
                            }else{
                                //记录一下这个任务用这个储位的
                                vehicleTask.getActualTarget().put(key,loadId);
                                return null;
                            }
                        }else{
                            List<ResourceScore> loadScores = computeScore(null,resourceGroup.getMembers(),ParamType.LOAD,vehicleType,commonSiteMemory,currentCell,vehicleContainers,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, false, resourceGroup.getSortType());
                            loads = loadScores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                            Load load = getLoadFromStorage(taskLimiters,loads,vehicleContainers,fetchLoad,actionCode,nextActionCode,needLockStore,needLockTarget,needLockLoad,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                            if(load != null){
                                return load;
                            }
                        }
                    }
                    if(CollectionUtils.isEmpty(scores)){
                        vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseLoads,MessageConstant.platform_task_failed_noCanUseLoads,actionCode);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        return null;
                    }
                }
            }else if(!CollectionUtils.isEmpty(codes)){
                scores = computeScore(paramType,codes, ParamType.LOAD,vehicleType,commonSiteMemory,currentCell,vehicleContainers,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, false, SortType.Priority);
            }else{
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                if(vehicleModel != null){
                    List<String> supportLoadType = vehicleModel.getSupportLoadTypes();
                    if(!CollectionUtils.isEmpty(supportLoadType)){
                        if(paramType == null && memoryNeedLockDTO.getLoadType() != null){
                            paramType = memoryNeedLockDTO.getLoadType();
                        }
                        if(paramType == null){
                            codes = commonSiteMemory.getLoadMap().values().stream().filter(load -> supportLoadType.contains(load.getType())).map(Load::getId).collect(Collectors.toList());
                        }else{
                            String finalParamType = paramType;
                            codes = commonSiteMemory.getLoadMap().values().stream().filter(load -> supportLoadType.contains(load.getType()) && finalParamType.equals(load.getType())).map(Load::getLoadCode).collect(Collectors.toList());
                        }
                        scores = computeScore(paramType,codes,ParamType.LOAD,vehicleType,commonSiteMemory,currentCell,vehicleContainers,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, false, SortType.Distance);
                    }
                }

            }
        }


        //将已有的进行距离排序
        if(!CollectionUtils.isEmpty(scores)){
            List<String> ids = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
            loads.addAll(ids);
        }

        if(CollectionUtils.isEmpty(loads)){
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseLoads,MessageConstant.platform_task_failed_noCanUseLoads,actionCode);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
        }

        return getLoadFromStorage(taskLimiters,loads,vehicleContainers,fetchLoad,actionCode,nextActionCode,needLockStore,needLockTarget,needLockLoad,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
    }

    @Override
    public Storage getTaskCanUseStorage(List<TaskLimiter> taskLimiters,
                                        List<String> codes, String modelType,
                                        List<CustomLoadParam> vehicleContainers,
                                        CustomLoadParam fetchLoad, CustomLoadParam putLoad,
                                        String actionCode, String nextActionCode,
                                        AppointResource target, String currentLocationId,
                                        Boolean needLockStore, Boolean needLockTarget, Boolean needLockLoad,LoadSpecification loadSpecification,
                                        CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo,
                                        MemoryNeedLockDTO memoryNeedLockDTO,
                                        Map<String,Object> replaceParams, Map<String,Object> appointTarget,
                                        String scopeCode, VehicleTaskPrepare vehicleTaskPrepare){
        Storage storage = getTaskCanUseStorage(taskLimiters, codes, modelType, vehicleContainers, fetchLoad, putLoad, actionCode, nextActionCode, target, currentLocationId, needLockStore, needLockTarget, needLockLoad, loadSpecification, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare, true);
        if(storage == null){
            storage = getTaskCanUseStorage(taskLimiters, codes, modelType, vehicleContainers, fetchLoad, putLoad, actionCode, nextActionCode, target, currentLocationId, needLockStore, needLockTarget, needLockLoad, loadSpecification, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare, false);
        }
        return storage;
    }

    public Storage getTaskCanUseStorage(List<TaskLimiter> taskLimiters,
                                        List<String> codes, String modelType,
                                        List<CustomLoadParam> vehicleContainers,
                                        CustomLoadParam fetchLoad, CustomLoadParam putLoad,
                                        String actionCode, String nextActionCode,
                                        AppointResource target, String currentLocationId,
                                        Boolean needLockStore, Boolean needLockTarget, Boolean needLockLoad,LoadSpecification loadSpecification,
                                        CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo,
                                        MemoryNeedLockDTO memoryNeedLockDTO,
                                        Map<String,Object> replaceParams, Map<String,Object> appointTarget,
                                        String scopeCode, VehicleTaskPrepare vehicleTaskPrepare,boolean needBalance){
        //判断小车是否有容器空间
        String taskId = vehicleTask.getTaskId();
        Integer siteId = commonSiteMemory.getSiteId();
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        SysCell currentCell = layout.getSysCellMap().get(currentLocationId);

        List<String> storages = new ArrayList<>();
        List<ResourceScore> scores = new ArrayList<>();
        //查看是否已经获取过资源
        String useLockStorage = null;
        List<String> storageCodes = null;
        String useCode = getStepResource(commonSiteMemory,vehicleTask,actionCode,appointTarget,ParamType.STORE);

        if(memoryNeedLockDTO.getStoreCellIds() != null && !CollectionUtils.isEmpty(memoryNeedLockDTO.getStoreCellIds().get(actionCode))){
            storageCodes = memoryNeedLockDTO.getStoreCellIds().get(actionCode);
        }
        if(CollectionUtils.isEmpty(codes)){
            if(!CollectionUtils.isEmpty(storageCodes)){
                useLockStorage = storageCodes.get(0);
            }else if(useCode != null){
                useLockStorage = useCode;
            }
        }else{
            if(modelType.contains(ParamType.GROUP.toString())){
                List<String> members = commonSiteMemory.getCustomGroupCodes(codes);
                if(!CollectionUtils.isEmpty(members)){
                    if(!CollectionUtils.isEmpty(storageCodes)){
                        List<String> useStorages = storageCodes.stream().filter(members::contains).collect(Collectors.toList());
                        if(!CollectionUtils.isEmpty(useStorages)){
                            useLockStorage = useStorages.get(0);
                        }
                    }else if(useCode != null && members.contains(useCode)){
                        useLockStorage = useCode;
                    }
                }
            }else{
                String paramType = target.getParamType();
                for(String code : codes){
                    String storageId = code;
                    if(paramType != null && !code.contains(paramType)){
                        storageId = Util.createId(vehicleTask.getSiteId(),paramType,code);
                    }
                    Storage storage = commonSiteMemory.getInterActiveStorageMap().get(storageId);
                    if(storage != null){
                        if((!CollectionUtils.isEmpty(storageCodes) && storageCodes.contains(storageId)) || storageId.equals(useCode)){
                            useLockStorage = storageId;
                            break;
                        }
                    }
                }
            }
        }
        if(useLockStorage != null){
            storages.add(useLockStorage);
        }else{
            //获取实际的货架id
            //通过优先级排序进行打分
            VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
            if(modelType.contains("GROUP")){
                String key = Util.createId(actionCode,ParamType.STORE);
                if(vehicleTask.getActualTarget().containsKey(key)){
                    String storageId = String.valueOf(vehicleTask.getActualTarget().get(key));
                    return getCanUseStorage(taskLimiters,actionCode,nextActionCode,vehicleContainers,fetchLoad,putLoad,loadSpecification, Collections.singletonList(storageId),commonSiteMemory,needLockTarget,needLockStore,needLockLoad,taskId,vehicleTask,vehicleInfo,siteId,memoryNeedLockDTO,replaceParams,vehicleTask.getRequestParams(),appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                }
                if(CollectionUtils.isEmpty(codes)){
                    codes = new ArrayList<>();
                    //未指定组数据
                    //根据已有资源查询绑定的储位组
                    List<ResourceGroup> resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleInfo.getId(),ParamType.STORE.toString());
                    if(!CollectionUtils.isEmpty(resourceGroups)){
                        codes.addAll(resourceGroups.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));
                    }
                    resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE+"_"+ParamType.TYPE,vehicleInfo.getVehicleType(),ParamType.STORE.toString());
                    if(!CollectionUtils.isEmpty(resourceGroups)){
                        codes.addAll(resourceGroups.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));
                    }
                    List<String> loads = memoryNeedLockDTO.getLoads();
                    if(!CollectionUtils.isEmpty(loads) && memoryNeedLockDTO.getLoadType() != null){
                        for(String loadId : loads){
                            String loadUniqueId = Util.createId(siteId,memoryNeedLockDTO.getLoadType(),loadId);
                            Load load = commonSiteMemory.getLoadById(loadUniqueId);
                            if(load != null){
                                resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.LOAD.toString(),loadUniqueId,ParamType.STORE.toString());
                                if(!CollectionUtils.isEmpty(resourceGroups)){
                                    codes.addAll(resourceGroups.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));
                                }
                                resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.LOAD+"_"+ParamType.TYPE,load.getType(),ParamType.STORE.toString());
                                if(!CollectionUtils.isEmpty(resourceGroups)){
                                    codes.addAll(resourceGroups.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));
                                }
                                resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.LOAD+"_"+Constant.MODEL,load.getLoadSpecificationCode(),ParamType.STORE.toString());
                                if(!CollectionUtils.isEmpty(resourceGroups)){
                                    codes.addAll(resourceGroups.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));
                                }
                            }
                        }
                    }
                }
                List<ResourceGroup> customGroups = commonSiteMemory.getCustomGroups(codes);
                if(!CollectionUtils.isEmpty(customGroups)){
                    for(ResourceGroup resourceGroup : customGroups){
                        TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,resourceGroup.getCode(),modelType,vehicleTask,commonSiteMemory,false,needBalance);
                        if(taskLimiter != null){
                            continue;
                        }
                        if(SortType.Random.equals(resourceGroup.getSortType()) && RandomSort.RandomValue.equals(resourceGroup.getRandomSortWay())){

                            storages = new ArrayList<>(resourceGroup.getMembers());
                            Collections.shuffle(storages);
                            String storageId = storages.get(0);
                            Storage storage = getCanUseStorage(taskLimiters,actionCode,nextActionCode,vehicleContainers,fetchLoad,putLoad,loadSpecification, Collections.singletonList(storageId),commonSiteMemory,needLockTarget,needLockStore,needLockLoad,taskId,vehicleTask,vehicleInfo,siteId,memoryNeedLockDTO,replaceParams,vehicleTask.getRequestParams(),appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                            if(storage != null){
                                return storage;
                            }else{
                                //记录一下这个任务用这个储位的
                                vehicleTask.getActualTarget().put(key,storageId);
                                return null;
                            }
                        }else{
                            List<ResourceScore> resourceCodeScores = computeScore(target.getParamType(), resourceGroup.getMembers(),ParamType.STORE,vehicleType,commonSiteMemory,currentCell,vehicleContainers,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, false, resourceGroup.getSortType());
                            storages = resourceCodeScores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                            Storage storage = getCanUseStorage(taskLimiters,actionCode,nextActionCode,vehicleContainers,fetchLoad,putLoad,loadSpecification,storages,commonSiteMemory,needLockTarget,needLockStore,needLockLoad,taskId,vehicleTask,vehicleInfo,siteId,memoryNeedLockDTO,replaceParams,vehicleTask.getRequestParams(),appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                            if(storage != null){
                                return storage;
                            }
                        }
                    }
                }
                if(CollectionUtils.isEmpty(scores)){
                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseStorages,MessageConstant.platform_task_failed_noCanUseStorages,Util.GSON.toJson(codes));
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    return null;
                }
            }else if(!CollectionUtils.isEmpty(codes)){
                scores = computeScore(target.getParamType(),codes,ParamType.STORE,vehicleType,commonSiteMemory,currentCell,vehicleContainers,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, false, SortType.Priority);
            }else{

                codes = new ArrayList<>(commonSiteMemory.getInterActiveStorageMap().keySet());
                scores = computeScore(target.getParamType(),codes,ParamType.STORE,vehicleType,commonSiteMemory,currentCell,vehicleContainers,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, false, SortType.Distance);
            }
        }
        //将已有的进行距离排序
        if(!CollectionUtils.isEmpty(scores)){
            List<String> ids = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
            storages.addAll(0,ids);
        }
        if(CollectionUtils.isEmpty(storages)){
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseStorages,MessageConstant.platform_task_failed_noCanUseStorages,actionCode);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            return null;
        }
        return getCanUseStorage(taskLimiters,actionCode,nextActionCode,vehicleContainers,fetchLoad,putLoad,loadSpecification,storages,commonSiteMemory,needLockTarget,needLockStore,needLockLoad,taskId,vehicleTask,vehicleInfo,siteId,memoryNeedLockDTO,replaceParams,vehicleTask.getRequestParams(),appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
    }

    @Override
    public String getTaskCanUseLocation(List<TaskLimiter> taskLimiters, CustomLoadParam fetchLoad, CustomLoadParam putLoad, List<CustomLoadParam> containerLoads, List<String> codes, String type, Boolean needLockTarget, Boolean needLockStore, Boolean needLockLoad, LoadSpecification loadSpecification, String actionCode, String nextActionCode, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo, String currentLocationId, MemoryNeedLockDTO memoryNeedLockDTO, Map<String, Object> replaceParams, Map<String, Object> appointTarget, ParamType paramType, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare) {
        String locationId = getTaskCanUseLocation(taskLimiters, fetchLoad, putLoad, loadSpecification, containerLoads, codes, type, needLockTarget, needLockStore, needLockLoad, actionCode, nextActionCode, commonSiteMemory, vehicleTask, vehicleInfo, currentLocationId, memoryNeedLockDTO, replaceParams, appointTarget, paramType, scopeCode, vehicleTaskPrepare, true);
        if(StringUtils.isEmpty(locationId)){
            locationId = getTaskCanUseLocation(taskLimiters, fetchLoad, putLoad, loadSpecification, containerLoads, codes, type, needLockTarget, needLockStore, needLockLoad, actionCode, nextActionCode, commonSiteMemory, vehicleTask, vehicleInfo, currentLocationId, memoryNeedLockDTO, replaceParams, appointTarget, paramType, scopeCode, vehicleTaskPrepare, false);
        }
        return locationId;
    }

    public String getTaskCanUseLocation(List<TaskLimiter> taskLimiters, CustomLoadParam fetchLoad, CustomLoadParam putLoad, LoadSpecification loadSpecification, List<CustomLoadParam> containerLoads, List<String> codes, String type, Boolean needLockTarget, Boolean needLockStore, Boolean needLockLoad, String actionCode, String nextActionCode, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo, String currentLocationId, MemoryNeedLockDTO memoryNeedLockDTO, Map<String, Object> replaceParams, Map<String, Object> appointTarget, ParamType paramType, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare,boolean needBalance) {
        Integer siteId = commonSiteMemory.getSiteId();
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        SysCell currentCell = layout.getSysCellMap().get(currentLocationId);

        String useCode = getStepResource(commonSiteMemory,vehicleTask,actionCode,appointTarget,ParamType.STORE);

        List<String> restCells = new ArrayList<>();
        rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]节点[{}]类型[{}]查找资源[{}]",vehicleTask.getTaskId(),actionCode,type,codes);

        if(CollectionUtils.isEmpty(codes)){
            //未指定任何的休息组或休息点
            //查询小车绑定的休息组
            List<ResourceGroup> resourceGroups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleInfo.getId(),paramType.toString());
            if(!CollectionUtils.isEmpty(resourceGroups)){
                for(ResourceGroup resourceGroup : resourceGroups){
                    TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,resourceGroup.getCode(),paramType+"_"+ParamType.GROUP,vehicleTask,commonSiteMemory,false, needBalance);
                    if(taskLimiter != null){
                        continue;
                    }
                    if(!CollectionUtils.isEmpty(resourceGroup.getMembers())){
                        boolean usePriority = resourceGroup.getSortType() == null || SortType.Priority.equals(resourceGroup.getSortType());
                        List<ResourceScore> scores = computeScore(null,resourceGroup.getMembers(),paramType,vehicleType,commonSiteMemory,currentCell,containerLoads,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, false, resourceGroup.getSortType());
                        restCells = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                        String restCell = getCanUseCell(paramType,taskLimiters,fetchLoad,putLoad,containerLoads,needLockTarget,needLockStore,needLockLoad,loadSpecification,actionCode,nextActionCode,restCells,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                        if(restCell != null){
                            return restCell;
                        }
                    }
                }
            }else{
                List<String> cells = null;
                List<String> restStorage = null;
                SortType sortType = SortType.Distance;
                Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                if(paramType.equals(ParamType.SAFETY)){
                    cells = MatrixMapUtil.getSafetyCellIdsByStartAndEnd(currentCell.getAreaCode(),null,layout,vehicleModel.getSupportMapIds());
                }else if(paramType.equals(ParamType.ROTATE)){
                    cells = MatrixMapUtil.getRotateCellIdsByStartAndEnd(currentCell.getAreaCode(),null,layout,vehicleModel.getSupportMapIds());
                }else if(paramType.equals(ParamType.TASK_CELL)){
                    cells = MatrixMapUtil.getTaskeCellIdsByLogicId(currentCell.getAreaCode(),layout,vehicleModel.getSupportMapIds());
                }else{
                    cells = Arrays.asList(currentLocationId);
                }
                if(!CollectionUtils.isEmpty(cells)){
                    //将已有的进行距离排序
                    List<String> tempLockCellId = commonSiteMemory.getTemporaryLockCellsWhichNotLockedByVehicle(vehicleInfo);
                    restCells = cells.stream().filter(item -> !tempLockCellId.contains(item)).sorted((cellId1, cellId2) -> {
                        Integer distance1 = MatrixMapUtil.getCellDistance(currentCell,layout.getSysCellMap().get(cellId1));
                        Integer distance2 = MatrixMapUtil.getCellDistance(currentCell,layout.getSysCellMap().get(cellId2));
                        return distance1 - distance2;
                    }).map(String::valueOf).collect(Collectors.toList());
                }
            }
        }else{
            if(type.contains("GROUP")){
                for(String code : codes){
                    TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,code,type,vehicleTask,commonSiteMemory,false,needBalance);
                    if(taskLimiter != null){
                        continue;
                    }
                    ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(code);
                    rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]使用资源组[{}][{}]",vehicleTask.getTaskId(),code,Util.GSON.toJson(resourceGroup));
                    if(resourceGroup == null){
                        continue;
                    }
                    List<ResourceScore> scores = computeScore(null,resourceGroup.getMembers(),paramType,vehicleType,commonSiteMemory,currentCell,containerLoads,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, false, resourceGroup.getSortType());
                    restCells = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                    rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]资源打分结果[{}]",vehicleTask.getTaskId(),Util.GSON.toJson(restCells));
                    String restCell = getCanUseCell(paramType,taskLimiters,fetchLoad,putLoad,containerLoads,needLockTarget,needLockStore,needLockLoad,loadSpecification,actionCode,nextActionCode,restCells,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                    if(restCell != null){
                        return restCell;
                    }
                }
            }else{
                //传入了指定的系统点位
                Map<String,SysCell> sysCellMap = layout.getSysCellMap();
                for(String code : codes){
                    if(sysCellMap != null){
                        SysCell cell = sysCellMap.get(code);
                        if(cell != null){
                            restCells.add(cell.getLocationId());
                        }
                    }
                }
            }
        }

        if(CollectionUtils.isEmpty(restCells)){
            if(CollectionUtils.isEmpty(codes)){
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseCell,MessageConstant.platform_task_failed_noCanUseCell,actionCode);
            }else if(type.contains("GROUP")){
                //rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]节点[{}]寻找资源组[{}]资源失败",vehicleTask.getTaskId(),actionCode,codes);
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_groupLocationIsNotFound,MessageConstant.platform_task_failed_groupLocationIsNotFound,actionCode,Util.GSON.toJson(codes));
            }else{
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_locationIsNotFound,MessageConstant.platform_task_failed_locationIsNotFound,actionCode,Util.GSON.toJson(codes));
            }
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            return null;
        }

        return getCanUseCell(paramType,taskLimiters,fetchLoad,putLoad,containerLoads,needLockTarget,needLockStore,needLockLoad,loadSpecification,actionCode,nextActionCode,restCells,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
    }

    @Override
    public List<ResourceScore> computeScore(String paramType, List<String> paramCodes, ParamType type, VehicleType vehicleType, CommonSiteMemory commonSiteMemory, SysCell currentCell, List<CustomLoadParam> loadParams, VehicleInfo vehicleInfo, String scopeCode, String taskId, VehicleTaskPrepare vehicleTaskPrepare, String actionCode, boolean computeVehicle, SortType sortType) {
        TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
        TaskBaseStrategyValue taskBaseStrategyValue = taskHoursStrategy.getTaskBaseStrategyValue();
        boolean computePath = taskBaseStrategyValue.isComputePath();
        boolean isEmpty = taskService.checkVehicleIsEmpty(loadParams);
        List<ResourceScore> scores = new ArrayList<>();
        if(CollectionUtils.isEmpty(paramCodes)){
            rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]节点[{}]打分失败，当前没有资源!",taskId,actionCode);
            return scores;
        }
        Layout layout = mapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
        Map<String,SysCell> locationCellMap = layout.getSysCellMap();
        long time = System.currentTimeMillis();
        List<String> codes;
        if(SortType.Random.equals(sortType)){
            codes = new ArrayList<>(paramCodes);
            Collections.shuffle(codes);
        }else{
            codes = paramCodes;
        }
        for(int i = 0;i < codes.size();i++){
            //String item = String.valueOf(priorities.get("item"));
            //Integer priority = (Integer)priorities.get("priority");
            String code = codes.get(i);
            SysCell targetCell = null;
            String useCode = code;
            if(ParamType.LOAD.equals(type)){
                String loadUniqueId = null;
                if(paramType != null && !code.contains(paramType)){
                    loadUniqueId = Util.createId(commonSiteMemory.getSiteId(),paramType,code);
                }else{
                    loadUniqueId = code;
                }
                Load scorePod = commonSiteMemory.getLoadMap().get(loadUniqueId);
                if(scorePod == null){
                    continue;
                }
                targetCell = locationCellMap.get(scorePod.getLocationId());
                if(targetCell != null){
                    useCode = loadUniqueId;
                }

            }else if(ParamType.STORE.equals(type)){
                String storageUniqueId = null;
                if(paramType != null && !code.contains(paramType)){
                    storageUniqueId = Util.createId(commonSiteMemory.getSiteId(),paramType,code);
                }else{
                    storageUniqueId = code;
                }
                Storage storage = commonSiteMemory.getInterActiveStorageMap().get(storageUniqueId);
                if(storage == null){
                    continue;
                }
                targetCell = locationCellMap.get(storage.getLocationId());
                if(targetCell != null){
                    useCode = storageUniqueId;
                }
            }else if(ParamType.STATION.equals(type)){

                Station station = MatrixMapUtil.getStationByStationCode(layout,code);
                if(station != null && station.getStopLocationId() != null){
                    targetCell = locationCellMap.get(station.getStopLocationId());
                }
            }else if(ParamType.CHARGER.equals(type)){

                MapCharger mapCharger = MatrixMapUtil.getMapCharger(layout,code);
                if(mapCharger != null && !CollectionUtils.isEmpty(mapCharger.getChargingCells())){
                    ChargerCell chargerCell = mapCharger.getChargingCells().get(0);
                    if(chargerCell != null && chargerCell.getLocationId() != null){
                        targetCell = locationCellMap.get(chargerCell.getLocationId());
                    }
                }
            }else if(ParamType.ELEVATOR.equals(type)){
                Elevator elevator = MatrixMapUtil.getElevator(layout,code);
                List<String> cells = elevator.getInteriorCell();
                if(!CollectionUtils.isEmpty(cells)){
                    targetCell = locationCellMap.get(cells.get(0));
                }
            }else{
                targetCell = locationCellMap.get(code);
            }

            if(targetCell != null){

                //打分
                double score = 0;
                if(sortType == null || SortType.Priority.equals(sortType)){
                    score = codes.size()-i;
                }else if(SortType.Random.equals(sortType)){
                    score = i+1;
                }else{
                    if(currentCell != null){
                        if(computePath){
                            AStarPathDTO aStarPathDTO = null;
                            if(currentCell.getAreaCode().equals(targetCell.getAreaCode()) || ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode()) || ParamType.ELEVATOR.toString().equals(targetCell.getAreaCode())){
                                MatrixMap matrixMap = mapService.getMemoryMatrixMap(vehicleInfo.getCurrentMapId());
                                if(isEmpty){
                                    AStarShortestPath starShortestPath = pathService.getEmptyAStarShortestPath(matrixMap, vehicleInfo, vehicleInfo.getDirection(), taskId,currentCell.getLocationId(), targetCell.getLocationId(), scopeCode, null, false, null);
                                    aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), targetCell.getLocationId(), starShortestPath, taskId, vehicleInfo.getVehicleCode(), null, vehicleInfo, null, false, vehicleInfo.getDirection(), null);
                                }else{
                                    AStarShortestPath starShortestPath = pathService.getHeavyAStarShortestPath(matrixMap, scopeCode,currentCell.getLocationId(), targetCell.getLocationId(), vehicleInfo,vehicleInfo.getDirection(),taskId,null,false, null);
                                    aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), targetCell.getLocationId(), starShortestPath, taskId, vehicleInfo.getVehicleCode(), null, vehicleInfo, null, false, vehicleInfo.getDirection(), null);
                                }
                                if (null == aStarPathDTO || (CollectionUtils.isEmpty(aStarPathDTO.getRelations()) && CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds()))){
                                    vehicleTaskPrepare.setFailedReasons(currentCell.getLocationId(),MessageConstant.platform_task_failed_canNotComputeRoute,actionCode,targetCell.getLocationId());
                                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,taskId,vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                                    continue;
                                }else{
                                    double distance = Util.getPathDistance(aStarPathDTO.getRelations());
                                    score = 0-distance;
                                }
                            }else{
                                score = -99999999;
                            }

                        }else{
                            double distance = Util.getDistance(currentCell, targetCell);
                            score = 0-distance;
                        }
                    }else{
                        score = codes.size()-i;
                    }
                }

                ResourceScore coefficientScore = new ResourceScore();
                coefficientScore.setItem(useCode);
                coefficientScore.setScore(score);
                coefficientScore.setItemCell(targetCell);
                scores.add(coefficientScore);
            }else{
                rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]节点[{}]资源[{}]未找到点位!",taskId,actionCode,code);
            }
        }
        rmsLogService.trace(commonSiteMemory.getSiteId(),"任务[{}]节点[{}]小车[{}]资源打分耗时:{}",taskId,actionCode,vehicleInfo.getVehicleCode(),System.currentTimeMillis()-time);
        return scores;
    }

    /**
     * 获取可用点位
     * @param needLockTarget
     * @param needLockStore
     * @param locations
     * @param commonSiteMemory
     * @param vehicleTask
     * @param memoryNeedLockDTO
     * @return
     */
    public String getCanUseCell(ParamType paramType,List<TaskLimiter> taskLimiters,CustomLoadParam fetchLoad,CustomLoadParam putLoad,List<CustomLoadParam> vehicleContainers,
                                 Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,LoadSpecification loadSpecification,String actionCode,String nextActionCode,List<String> locations,CommonSiteMemory commonSiteMemory,
                                 VehicleTask vehicleTask,VehicleInfo vehicleInfo,MemoryNeedLockDTO memoryNeedLockDTO,Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare,SysCell currentCell, boolean needBalance){
        String taskId = vehicleTask.getTaskId();
        Integer siteId = vehicleTask.getSiteId();
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
        String vehicleAreaCode = currentCell.getAreaCode();


        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        if(CollectionUtils.isEmpty(vehicleModel.getSupportMapIds())){
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleNoSupportMap,MessageConstant.platform_task_failed_vehicleNoSupportMap);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            return null;
        }
        boolean useLastVehicle = formTemplateService.getParamValue(siteId, "All", "use_last_vehicle", false);

        String useLocation = null;
        List<String> usedLocations = null;
        if(memoryNeedLockDTO.getTargetLocationIds() != null && !CollectionUtils.isEmpty(memoryNeedLockDTO.getTargetLocationIds().get(actionCode))){
            usedLocations = memoryNeedLockDTO.getTargetLocationIds().get(actionCode);
        }
        String useCode = getStepResource(commonSiteMemory,vehicleTask,actionCode,appointTarget,ParamType.CELL);
        if(CollectionUtils.isEmpty(locations)){
            if(!CollectionUtils.isEmpty(usedLocations)){
                useLocation = usedLocations.get(0);
            }else if(useCode != null){
                useLocation = useCode;
            }
        }else{
            for(String code : locations){
                if((!CollectionUtils.isEmpty(usedLocations) && usedLocations.contains(code)) || code.equals(useCode)){
                    useLocation = code;
                    break;
                }
            }
        }
        List<String> locationIds = null;
        if(useLocation != null){
            locationIds = new ArrayList<>();
            locationIds.add(useLocation);
        }else{
            locationIds = locations;
        }
        String canUseLocationId = null;
        if(!CollectionUtils.isEmpty(locationIds)){
            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
            if(vehicleWorkStatusDTO == null){
                //rmsLogService.trace(siteId,"任务[{}]使用小车[{}]失败，当前小车无状态!",taskId,vehicleInfo.getVehicleCode());
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleStatusCanNotUse,MessageConstant.platform_task_failed_vehicleStatusCanNotUse);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                return null;
            }
            List<String> blockLocations = getVehicleMapBlockLocations(vehicleModel,scopeCode);
            CustomTask executeCustomTask = commonSiteMemory.getVehicleCustomTask(taskId);
            CustomLimit customLimit = executeCustomTask.getCustomStart().getCustomLimit();
            boolean useSameLogicResource = formTemplateService.getParamValue(siteId, "All", "useSameLogicResource", true);
            if (null != customLimit && null != customLimit.getUseMultipleLogic() && customLimit.getUseMultipleLogic()) {
                useSameLogicResource = false;
            }
            boolean canComputeRoute = formTemplateService.getParamValue(siteId, "All", "canComputeRoute", true);
            if(needLockStore == null && needLockLoad == null){
                for(int i = 0;i < locationIds.size();i++){
                    String useCell = locationIds.get(i);
                    //无可用的储位锁
                    if(blockLocations.contains(useCell)){
                        //(siteId,"小车[{}]任务[{}]节点[{}]无法使用物理点位[{}]，当前点是block点",vehicleInfo.getVehicleCode(),taskId,actionCode,cellId);
                        vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellIsBlock,actionCode,useCell);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    TemporaryLockCellValue temporaryLockCellValue = commonSiteMemory.getTemporaryLockCellValueMap().get(useCell);
                    if(temporaryLockCellValue != null && (temporaryLockCellValue.getVehicleUniqueId() == null || temporaryLockCellValue.getVehicleUniqueId().equals(vehicleInfo.getId()))){
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用物理点位[{}]，当前点是临时不可走点",vehicleInfo.getVehicleCode(),taskId,actionCode,cellId);
                        vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellIsTemporaryLock,actionCode,useCell);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    SysCell cell = layout.getSysCellMap().get(useCell);;
                    if(cell == null){
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]取放无法使用物理点位[{}]，当前点位不存在",vehicleInfo.getVehicleCode(),taskId,actionCode,cellId);
                        vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellNotFound,actionCode,useCell);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    MatrixMap matrixMap = mapService.getVehicleLocationMap(vehicleModel,cell);
                    if(matrixMap == null){
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用物理点位[{}]，当前点导航类型[{}]不支持小车导航类型[{}]",vehicleInfo.getVehicleCode(),taskId,actionCode,cellId,cell.getNavigationType(),vehicleType.getNavigationType());
                        vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellIsNotSupportVehicleNavigation,actionCode,useCell);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    Cell targetCell = cell.getCellMap().get(matrixMap.getId());
                    if(targetCell == null){
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]取放无法使用物理点位[{}]，当前点位不存在",vehicleInfo.getVehicleCode(),taskId,actionCode,cellId);
                        vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellNotFound,actionCode,useCell);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    TaskLimiter cellLimit = taskLimiterService.taskIsLimit(taskLimiters,cell.getLocationId(),paramType.toString(),vehicleTask,commonSiteMemory,false, needBalance);
                    if(cellLimit != null){
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用点位[{}]，当前点被限流",vehicleInfo.getVehicleCode(),taskId,actionCode,cell.getLocationId(),Util.GSON.toJson(cellLimit));
                        vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_locationIsLimit,actionCode,cell.getLocationId(),Util.GSON.toJson(cellLimit));
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    if(useSameLogicResource && !ParamType.ELEVATOR.toString().equals(cell.getAreaCode()) && !ParamType.ELEVATOR.toString().equals(vehicleAreaCode) && !cell.getAreaCode().equals(vehicleAreaCode)){
                        vehicleTaskPrepare.setFailedReasons(cell.getLocationId(),MessageConstant.platform_task_failed_logicIsNotSame,actionCode,cell.getLocationId());
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    //锁点位所在区域
                    if(!commonSiteMemory.canLockCellAreaTask(useCell,taskId,vehicleInfo)){
                        vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_canNotLockArea,actionCode,cell.getLocationId());
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }

                    if(needLockTarget != null && needLockTarget){
                        //解除当前节点锁的目标点锁
                        Integer targetAngle = vehicleInfo.getDirection();
                        boolean lockTargetArea = formTemplateService.getParamValue(siteId,"All","lockTargetMethod",true);
                        if(lockTargetArea){
                            targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(useCell,matrixMap,commonSiteMemory);
                        }
                        ResultDTO<List<LockCell>> resultDTO = targetLocationLockService.canLockTargetCellUsingTask(targetCell,taskId,targetAngle,vehicleInfo);
                        if("0".equals(resultDTO.getCode())){
                            //小车回休息区判断能否算出路径
                            boolean flag = true;
                            if (canComputeRoute && VehicleTaskType.RUN_TO_REST.toString().equals(vehicleTask.getVehicleTaskType())){
                                AStarShortestPath starShortestPath = pathService.getEmptyAStarShortestPath(matrixMap, vehicleInfo, vehicleInfo.getDirection(), vehicleTask.getTaskId(),currentCell.getLocationId(), useCell, scopeCode, null, false, null);
                                AStarPathDTO aStarPathDTO = pathService.getDrivePath(matrixMap, scopeCode, currentCell.getLocationId(), useCell, starShortestPath, vehicleTask.getTaskId(), vehicleInfo.getVehicleCode(), null, vehicleInfo, null, false, vehicleInfo.getDirection(), null);
                                if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
                                    vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_canNotComputeRoute,actionCode,cell.getLocationId());
                                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                                    flag = false;
                                }
                            }
                            if(flag){
                                canUseLocationId = useCell;
                                memoryNeedLockDTO.addTargetCellId(actionCode,canUseLocationId);
                            }else{
                                commonSiteMemory.unlockAreaByTask(useCell,taskId,vehicleInfo.getId());
                                //解除当前节点锁的目标点锁
                                if(memoryNeedLockDTO.getTargetLocations() != null && !memoryNeedLockDTO.getTargetLocations().contains(useCell)){
                                    targetLocationLockService.unlockTargetLocationLockedByTask(siteId,taskId,useCell);
                                }
                            }
                        }else{
                            LockCell taskTargetLock = targetLocationLockService.getTargetCellValue(siteId,useCell);
                            String waitTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                            VehicleTask waitTask = commonSiteMemory.getTaskFromExecute(waitTaskId);
                            //rmsLogService.trace(siteId,"当前任务等待切换任务[{}],小车任务[{}],当前小车状态[{}]",memoryNeedLockDTO.getSwitchTaskId(),waitTaskId,Util.GSON.toJson(vehicleWorkStatusDTO));
                            if(taskTargetLock != null && (memoryNeedLockDTO.getSwitchTaskId() == null || memoryNeedLockDTO.getSwitchTaskId().equals(waitTaskId))
                                    && waitTask != null && TaskStatus.Wait.equals(waitTask.getTaskStatus())
                                    && waitTaskId.equals(taskTargetLock.getTaskId()) && VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){
                                canUseLocationId = useCell;
                                memoryNeedLockDTO.addTargetCellId(actionCode,canUseLocationId);
                            }else{

                                if(locationIds.size() == 1 || (useLastVehicle && i == 0)){
                                    driveAway(commonSiteMemory,vehicleInfo.getId(),cell.getLocationId(),vehicleTask,resultDTO.getData());
                                }
                                //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用点位[{}]，当前点未能锁中",vehicleInfo.getVehicleCode(),taskId,actionCode,cell.getLocationId());
                                commonSiteMemory.unlockAreaByTask(useCell,taskId,vehicleInfo.getId());
                                vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_canNotLockLocation,actionCode,cell.getLocationId(),Util.GSON.toJson(resultDTO.getData()));
                                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            }
                        }
                    }else{
                        canUseLocationId = useCell;
                    }
                    if(canUseLocationId != null){
                        break;
                    }
                }
            }else{
                List<String> hasStorageIds = new ArrayList<>();
                List<String> noStorageCells = new ArrayList<>();
                if(needLockStore != null){
                    Map<String,List<String>> cellStorage = new HashMap<>();
                    for(Storage storage : commonSiteMemory.getStorageMap().values()){
                        if(storage.getLocationId() != null){
                            List<String> storageIds = cellStorage.get(storage.getLocationId());
                            if(storageIds == null){
                                storageIds = new ArrayList<>();
                            }
                            storageIds.add(storage.getId());
                            cellStorage.put(storage.getLocationId(),storageIds);
                        }
                    }
                    for(String locationId : locationIds){
                        List<String> storageIds = cellStorage.get(locationId);
                        if(!CollectionUtils.isEmpty(storageIds)){
                            hasStorageIds.addAll(storageIds);
                        }else{
                            noStorageCells.add(locationId);
                        }
                    }
                }else{
                    noStorageCells = locationIds;
                }


                //优先使用有储位的点
                Storage storage = null;
                if(!CollectionUtils.isEmpty(hasStorageIds)){
                    storage = getCanUseStorage(taskLimiters,actionCode,nextActionCode,vehicleContainers,fetchLoad,putLoad,loadSpecification,hasStorageIds,commonSiteMemory,needLockTarget,needLockStore,needLockLoad,taskId,vehicleTask,vehicleInfo,siteId,memoryNeedLockDTO,replaceParams, vehicleTask.getRequestParams(), appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                }
                if(storage == null){
                    for(int i = 0;i < noStorageCells.size();i++){
                        String useCell = noStorageCells.get(i);
                        SysCell c = layout.getSysCellMap().get(useCell);
                        if(c == null){
                            //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]取放无法使用物理点位[{}]，当前点位不存在",vehicleInfo.getVehicleCode(),taskId,actionCode,cellId);
                            vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellNotFound,actionCode,useCell);
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            continue;
                        }
                        if(blockLocations.contains(useCell)){
                            //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]取放无法使用点位[{}]，当前点是block点",vehicleInfo.getVehicleCode(),taskId,actionCode,c.getLocationId());
                            vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellIsBlock,actionCode,useCell);
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            continue;
                        }
                        TemporaryLockCellValue temporaryLockCellValue = commonSiteMemory.getTemporaryLockCellValueMap().get(useCell);
                        if(temporaryLockCellValue != null && (temporaryLockCellValue.getVehicleUniqueId() == null || temporaryLockCellValue.getVehicleUniqueId().equals(vehicleInfo.getId()))){
                            //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]取放无法使用点位[{}]，当前点是临时不可走点",vehicleInfo.getVehicleCode(),taskId,actionCode,c.getLocationId());
                            vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellIsTemporaryLock,actionCode,useCell);
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            continue;
                        }
                        MatrixMap matrixMap = mapService.getVehicleLocationMap(vehicleModel,c);
                        if(matrixMap == null){
                            //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用物理点位[{}]，当前点导航类型[{}]不支持小车导航类型[{}]",vehicleInfo.getVehicleCode(),taskId,actionCode,cellId,cell.getNavigationType(),vehicleType.getNavigationType());
                            vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellIsNotSupportVehicleNavigation,actionCode,useCell);
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            continue;
                        }
                        Cell targetCell = c.getCellMap().get(matrixMap.getId());
                        if(targetCell == null){
                            //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]取放无法使用物理点位[{}]，当前点位不存在",vehicleInfo.getVehicleCode(),taskId,actionCode,cellId);
                            vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_physicalCellNotFound,actionCode,useCell);
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            continue;
                        }
                        TaskLimiter cellLimit = taskLimiterService.taskIsLimit(taskLimiters,c.getLocationId(),paramType.toString(),vehicleTask,commonSiteMemory,false,needBalance);
                        if(cellLimit != null){
                            //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用点位[{}]，当前点被限流",vehicleInfo.getVehicleCode(),taskId,actionCode,c.getLocationId(),Util.GSON.toJson(cellLimit));
                            vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_locationIsLimit,actionCode,c.getLocationId(),Util.GSON.toJson(cellLimit));
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            continue;
                        }
                        if(useSameLogicResource && !ParamType.ELEVATOR.toString().equals(c.getAreaCode()) && !ParamType.ELEVATOR.toString().equals(vehicleAreaCode) && !c.getAreaCode().equals(vehicleAreaCode)){
                            vehicleTaskPrepare.setFailedReasons(c.getLocationId(),MessageConstant.platform_task_failed_logicIsNotSame,actionCode,c.getLocationId());
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            continue;
                        }
                        boolean canUseCell = true;
                        //锁点位所在区域
                        if(!commonSiteMemory.canLockCellAreaTask(useCell,taskId,vehicleInfo)){
                            vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_canNotLockArea,actionCode,c.getLocationId());
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            canUseCell = false;
                        }
                        Integer targetAngle = vehicleInfo.getDirection();
                        boolean lockTargetArea = formTemplateService.getParamValue(siteId,"All","lockTargetMethod",true);
                        if(lockTargetArea){

                            targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(useCell,matrixMap,commonSiteMemory);
                        }
                        if(canUseCell && needLockTarget != null && needLockTarget){
                            ResultDTO<List<LockCell>> resultDTO = targetLocationLockService.canLockTargetCellUsingTask(targetCell,taskId,targetAngle,vehicleInfo);
                            if(!"0".equals(resultDTO.getCode())){
                                LockCell taskTargetLock = targetLocationLockService.getTargetCellValue(siteId,useCell);
                                String waitTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                                VehicleTask waitTask = commonSiteMemory.getTaskFromExecute(waitTaskId);
                                //rmsLogService.trace(siteId,"当前任务等待切换任务[{}],小车任务[{}],当前小车状态[{}]",memoryNeedLockDTO.getSwitchTaskId(),waitTaskId,Util.GSON.toJson(vehicleWorkStatusDTO));
                                if(taskTargetLock != null && (memoryNeedLockDTO.getSwitchTaskId() == null || memoryNeedLockDTO.getSwitchTaskId().equals(waitTaskId))
                                        && waitTask != null && TaskStatus.Wait.equals(waitTask.getTaskStatus())
                                        && waitTaskId.equals(taskTargetLock.getTaskId()) && VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){

                                }else{
                                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用点位[{}]，当前点未能锁中",vehicleInfo.getVehicleCode(),taskId,actionCode,c.getLocationId());
                                    canUseCell = false;
                                    vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_canNotLockLocation,actionCode,c.getLocationId(),Util.GSON.toJson(resultDTO.getData()));
                                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                                    if(locationIds.size() == 1 || (useLastVehicle && i == 0)){
                                        if(fetchLoad != null){
                                            driveAway(commonSiteMemory,vehicleInfo.getId(),c.getLocationId(),vehicleTask,vehicleTask.getCanUseVehicles(),resultDTO.getData());
                                        }else{
                                            driveAway(commonSiteMemory,vehicleInfo.getId(),c.getLocationId(),vehicleTask,resultDTO.getData());
                                        }
                                    }
                                }
                            }

                        }

                        //载具支持放在地上
                        String storageId = Util.createId(siteId,ParamType.GROUND,useCell);
                        Load load = null;
                        if(canUseCell && needLockLoad != null){
                            //找载具
                            List<String> loadIds = new ArrayList<>();
                            String loadId = storageLockService.getLoadIdsInStorage(siteId,storageId,useCell,c.getAreaCode());
                            if(loadId == null){
                                //根据当前点找一下车
                                VehicleInfo cellVehicle = commonSiteMemory.getVehicleInfoByLocationId(useCell);
                                if(cellVehicle != null && cellVehicle.getId().equals(vehicleInfo.getId())){
                                    if(!CollectionUtils.isEmpty(cellVehicle.getContainers())){
                                        for(Container container : cellVehicle.getContainers()){
                                            if(!StringUtils.isEmpty(container.getLoadUniqueId())){
                                                loadIds.add(container.getLoadUniqueId());
                                            }
                                        }
                                    }
                                }
                            }else{
                                loadIds.add(loadId);
                            }
                            if(CollectionUtils.isEmpty(loadIds)){
                                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseLoads,MessageConstant.platform_task_failed_noCanUseLoads,actionCode);
                                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                                canUseCell = false;
                            }
                            if(canUseCell){
                                loadIds = loadIds.stream().filter(l->{
                                    Load ld = commonSiteMemory.getLoadById(l);
                                    return ld != null && storageId.equals(ld.getStorageUniqueId()) && c.getLocationId().equals(ld.getLocationId());
                                }).collect(Collectors.toList());
                                load = getLoadFromStorage(taskLimiters,loadIds,vehicleContainers,fetchLoad,actionCode,nextActionCode,needLockStore,needLockTarget,needLockLoad,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                                if(load == null){
                                    canUseCell = false;
                                }
                            }
                            if(!canUseCell){
                                commonSiteMemory.unlockAreaByTask(useCell,taskId,vehicleInfo.getId());
                                if(needLockTarget != null && needLockTarget){
                                    //解除当前节点锁的目标点锁
                                    if(memoryNeedLockDTO.getTargetLocations() != null && !memoryNeedLockDTO.getTargetLocations().contains(useCell)){
                                        targetLocationLockService.unlockTargetLocationLockedByTask(siteId,taskId,useCell);
                                    }
                                }
                                if(needLockStore != null && needLockStore && (memoryNeedLockDTO.getStorages() == null || !memoryNeedLockDTO.getStorages().contains(storageId))){
                                    storageLockService.unlockStoreCellsByTaskId(siteId,taskId,storageId);
                                }
                            }
                        }
                        if(canUseCell && needLockStore != null){
                            Integer index = null;
                            Load vehicleLoad = null;
                            CustomLoadParam put = null;
                            if(putLoad != null){
                                put = Util.GSON.fromJson(Util.GSON.toJson(putLoad),CustomLoadParam.class);
                            }
                            List<CustomLoadParam> vehicleContainerClone = Util.GSON.fromJson(Util.GSON.toJson(vehicleContainers),new TypeToken<List<CustomLoadParam>>(){}.getType());
                            List<String> putLoads = getPutLoads(putLoad,replaceParams,vehicleTask.getRequestParams(),appointTarget);
                            if(put != null && putLoads == null){
                                //rmsLogService.trace(siteId,"任务[{}]使用小车[{}]放载具时,节点动作[{}]放载具未提供小车储位!",taskId,vehicleInfo.getId(),actionCode);
                                vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_putLoadNotFoundLoad,actionCode,c.getLocationId());
                                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                                canUseCell = false;
                            }
                            if(canUseCell && put != null){
                                if(putLoads.size() > 1 && !putLoads.contains("")){
                                    String loadCode = putLoads.get(0);
                                    List<String> supportLoadTypeCodes = vehicleModel.getSupportLoadTypes();
                                    Map<String,String> vehicleLoads = vehicleContainers.stream().collect(Collectors.toMap(CustomLoadParam::getLoadId,CustomLoadParam::getStorageId,(k1,k2)->k1));
                                    if(!CollectionUtils.isEmpty(supportLoadTypeCodes) && !CollectionUtils.isEmpty(vehicleLoads)){
                                        for(String loadTypeCode : supportLoadTypeCodes){
                                            String id = Util.createId(vehicleInfo.getSiteId(),loadTypeCode,loadCode);
                                            if(vehicleLoads.containsKey(id)){
                                                vehicleLoad = commonSiteMemory.getLoadById(id);
                                                if(vehicleLoad != null && vehicleLoad.getDisabled() != null && !vehicleLoad.getDisabled()){
                                                    index = Integer.parseInt(vehicleLoads.get(id));
                                                    break;
                                                }
                                            }
                                        }
                                    }
                                }else if(!CollectionUtils.isEmpty(putLoad.getFrom_vehicle_storages())){
                                    String vehicleStorage = putLoad.getFrom_vehicle_storages().get(0);
                                    Integer vehicleStorageIndex = null;
                                    if(vehicleStorage.startsWith("@")){
                                        List<String> loads = ReplaceUtil.getActionCodes(replaceParams, vehicleTask.getRequestParams(), appointTarget, vehicleStorage);
                                        if(!CollectionUtils.isEmpty(loads)){
                                            vehicleStorageIndex = Integer.parseInt(loads.get(0));
                                        }
                                    }else{
                                        vehicleStorageIndex = Integer.parseInt(vehicleStorage);
                                    }
                                    if(vehicleStorageIndex != null){
                                        String loadId = vehicleContainers.get(vehicleStorageIndex).getLoadId();
                                        vehicleLoad = commonSiteMemory.getLoadById(loadId);
                                        index = vehicleStorageIndex;
                                    }
                                }
                                if(vehicleLoad != null && (vehicleLoad.getDisabled() == null || vehicleLoad.getDisabled())){
                                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]放载具时未找到载具!",taskId,actionCode,vehicleInfo.getId());
                                    vehicleTaskPrepare.setFailedReasons(useCell,MessageConstant.platform_task_failed_vehicleLoadCanNotUse,actionCode,c.getLocationId());
                                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                                    return null;
                                }
                            }
                            if(canUseCell){
                                String useStorageId = checkCanPutLoad(commonSiteMemory,put,replaceParams, vehicleTask.getRequestParams(), appointTarget,vehicleTask,actionCode,vehicleInfo,vehicleType,vehicleContainerClone,needLockTarget,needLockStore,Arrays.asList(storageId),vehicleLoad,loadSpecification,index,scopeCode,memoryNeedLockDTO,vehicleTaskPrepare,currentCell);
                                if(useStorageId == null){
                                    canUseCell = false;
                                }
                            }
                            if(!canUseCell){
                                commonSiteMemory.unlockAreaByTask(useCell,taskId,vehicleInfo.getId());
                                if(needLockTarget != null && needLockTarget){
                                    //解除当前节点锁的目标点锁
                                    if(memoryNeedLockDTO.getTargetLocations() != null && !memoryNeedLockDTO.getTargetLocations().contains(useCell)){
                                        targetLocationLockService.unlockTargetLocationLockedByTask(siteId,taskId,useCell);
                                    }
                                }
                                if(needLockStore != null && needLockStore && (memoryNeedLockDTO.getStorages() == null || !memoryNeedLockDTO.getStorages().contains(storageId))){
                                    storageLockService.unlockStoreCellsByTaskId(siteId,taskId,storageId);
                                }
                                if(needLockLoad != null && needLockLoad && load != null && (memoryNeedLockDTO.getLoads() == null || !memoryNeedLockDTO.getLoads().contains(load.getLoadCode()))){
                                    commonSiteMemory.unLockLoadByTaskId(load.getId(),taskId);
                                }
                            }else{
                                if(needLockTarget != null && needLockTarget){
                                    memoryNeedLockDTO.addTargetCellId(actionCode,useCell);
                                }
                                if(needLockStore != null && needLockStore){
                                    memoryNeedLockDTO.addStoreCellId(actionCode,storageId);
                                }
                                if(put != null){
                                    CustomLoadParam.covert(putLoad,put);
                                }
                                CustomLoadParam.vehicleStorageCoverts(vehicleContainers,vehicleContainerClone);
                                //vehicleContainers = c;
                                if(needLockLoad != null && needLockLoad && fetchLoad != null){
                                    memoryNeedLockDTO.addLoads(load.getLoadCode());
                                    memoryNeedLockDTO.setLoadType(load.getType());
                                    memoryNeedLockDTO.addActionLoad(actionCode,load.getLoadCode());
                                }
                            }
                        }
                        if(canUseCell){
                            canUseLocationId = useCell;
                            break;
                        }
                    }
                }else{
                    canUseLocationId = storage.getLocationId();
                }
            }


        }
        return canUseLocationId;
    }

    public Storage getCanUseStorage(List<TaskLimiter> taskLimiters, String actionCode, String nextActionCode, List<CustomLoadParam> vehicleContainers, CustomLoadParam fetchLoad, CustomLoadParam putLoad, LoadSpecification loadSpecification, List<String> storages, CommonSiteMemory commonSiteMemory, Boolean needLockTarget, Boolean needLockStore, Boolean needLockLoad, String taskId, VehicleTask vehicleTask, VehicleInfo vehicleInfo, Integer siteId, MemoryNeedLockDTO memoryNeedLockDTO, Map<String, Object> replaceParams, Map<String, Object> requestParams, Map<String, Object> appointTarget, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare,SysCell currentCell,boolean needBalance) {
        Storage useStorage = null;
        CustomLoadParam fetch = null;
        CustomLoadParam put = null;
        List<CustomLoadParam> c = Util.GSON.fromJson(Util.GSON.toJson(vehicleContainers),new TypeToken<List<CustomLoadParam>>(){}.getType());
        CustomTask executeCustomTask = commonSiteMemory.getVehicleCustomTask(taskId);
        CustomLimit customLimit = executeCustomTask.getCustomStart().getCustomLimit();
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        if(needLockLoad != null){
            //载具是从储位中获取的
            List<String> loadUniqueIds = new ArrayList<>();
            for(String storageId : storages){
                String locationId = null;
                Storage storage = commonSiteMemory.getStorageById(storageId);
                if(storage != null){
                    locationId = storage.getLocationId();
                }else if(storageId.contains(ParamType.GROUND.toString())){
                    int index = storageId.indexOf(ParamType.GROUND.toString());
                    locationId = storageId.substring(1+index+ParamType.GROUND.toString().length());
                }
                if(locationId == null){
                    continue;
                }
                SysCell sysCell = layout.getSysCellMap().get(locationId);
                if(sysCell == null || sysCell.getCellMap() == null){
                    continue;
                }

                String loadId = storageLockService.getLoadIdsInStorage(siteId,storageId,locationId,sysCell.getAreaCode());
                if(loadId != null) {
                    Load ld = commonSiteMemory.getLoadById(loadId);
                    if(ld != null && storageId.equals(ld.getStorageUniqueId()) && locationId.equals(ld.getLocationId())){
                        loadUniqueIds.add(loadId);
                    }
                }else{
                    //根据当前点找一下车
                    VehicleInfo cellVehicle = commonSiteMemory.getVehicleInfoByLocationId(locationId);
                    if(cellVehicle != null && cellVehicle.getId().equals(vehicleInfo.getId())){
                        if(!CollectionUtils.isEmpty(cellVehicle.getContainers())){
                            for(Container container : cellVehicle.getContainers()){
                                if(!StringUtils.isEmpty(container.getLoadUniqueId())){
                                    loadUniqueIds.add(container.getLoadUniqueId());
                                }
                            }
                        }
                    }
                }
            }
            if(!CollectionUtils.isEmpty(loadUniqueIds)){
                if(fetchLoad != null){
                    fetch = Util.GSON.fromJson(Util.GSON.toJson(fetchLoad),CustomLoadParam.class);
                }
                List<String> fetchLoads = getFetchLoads(fetch,replaceParams,requestParams,appointTarget);
                if(fetchLoads != null && fetchLoads.size() > 0 && !fetchLoads.contains("")){
                    loadUniqueIds = fetchLoads.stream().filter(loadUniqueIds::contains).collect(Collectors.toList());
                }
                Load load = getLoadFromStorage(taskLimiters,loadUniqueIds,c,fetch,actionCode,nextActionCode,needLockStore,needLockTarget,needLockLoad,commonSiteMemory,vehicleTask,vehicleInfo,memoryNeedLockDTO,replaceParams,appointTarget,scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                if(load != null){
                    String storageId = load.getStorageUniqueId();
                    if(storageId == null){
                        storageId = Util.createId(siteId,ParamType.GROUND,load.getLocationId());
                    }
                    if(storages.contains(storageId)){
                        useStorage = commonSiteMemory.getStorageById(storageId);
                    }
                }
            }else{
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noCanUseLoads,MessageConstant.platform_task_failed_noCanUseLoads,actionCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            }
        }
        if(useStorage == null){
            //根据储位的类型来获取对应存储方式
            Map<String,List<String>> storageIdMap = new HashMap<>();
            Set<String> storageTypeCodes = commonSiteMemory.getAllStorageType().keySet();
            if(CollectionUtils.isEmpty(storageTypeCodes)){
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_storageTypeIsNotFound,MessageConstant.platform_task_failed_storageTypeIsNotFound,actionCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            }else{
                for(String storageId : storages){
                    for(String storageType : storageTypeCodes){
                        if(storageId.contains(storageType)){
                            List<String> storageIds = storageIdMap.get(storageType);
                            if(CollectionUtils.isEmpty(storageIds)){
                                storageIds = new ArrayList<>();
                            }
                            storageIds.add(storageId);
                            storageIdMap.put(storageType,storageIds);
                            break;
                        }
                    }
                }
            }
            if(!CollectionUtils.isEmpty(storageIdMap)){
                if(putLoad != null){
                    put = Util.GSON.fromJson(Util.GSON.toJson(putLoad),CustomLoadParam.class);
                }
                for(Map.Entry<String,List<String>> entry : storageIdMap.entrySet()){
                    String storageType = entry.getKey();
                    List<String> storageIds = entry.getValue();
                    CustomResourceService customResourceService = findStorageModeResourceService(storageType);
                    useStorage = customResourceService.switchStorage(taskLimiters, actionCode, nextActionCode, c, put, storageIds, commonSiteMemory, customLimit, needLockTarget, needLockStore, loadSpecification, taskId, vehicleTask, vehicleInfo, siteId, memoryNeedLockDTO, replaceParams, requestParams, appointTarget, scopeCode,vehicleTaskPrepare,currentCell,needBalance);
                    if(useStorage != null){
                        break;
                    }
                }
            }
        }


        if(useStorage != null){
            if(needLockTarget != null && needLockTarget){
                memoryNeedLockDTO.addTargetCellId(actionCode,useStorage.getLocationId());
            }
            if(needLockStore != null && needLockStore){
                memoryNeedLockDTO.addStoreCellId(actionCode,useStorage.getId());
            }
            if(fetchLoad != null && fetch != null){
                CustomLoadParam.covert(fetchLoad,fetch);
            }
            if(putLoad != null && put != null){
                CustomLoadParam.covert(putLoad,put);
            }
            CustomLoadParam.vehicleStorageCoverts(vehicleContainers,c);
        }


        return useStorage;
    }

    public Load getLoadFromStorage(List<TaskLimiter> taskLimiters, List<String> loads, List<CustomLoadParam> vehicleContainers, CustomLoadParam fetchLoad, String actionCode, String nextActionCode, Boolean needLockStore, Boolean needLockTarget, Boolean needLockLoad, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo, MemoryNeedLockDTO memoryNeedLockDTO, Map<String, Object> replaceParams, Map<String, Object> appointTarget, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare,SysCell currentCell,boolean needBalance){
        Map<String,List<String>> loadStorages = new HashMap<>();
        for(String loadId : loads){
            Load load = commonSiteMemory.getLoadById(loadId);
            if(load != null){
                String storageId = load.getStorageUniqueId();
                String storageType = ParamType.VEHICLE.toString();
                if(storageId != null){
                    Storage storage = commonSiteMemory.getStorageById(storageId);
                    if(storage != null){
                        storageType = storage.getStorageType();
                    }else{
                        if(storageId.contains(ParamType.GROUND.toString())){
                            storageType = ParamType.GROUND.toString();
                        }
                    }
                }
                List<String> loadIds = loadStorages.get(storageType);
                if(CollectionUtils.isEmpty(loadIds)){
                    loadIds = new ArrayList<>();
                }
                loadIds.add(loadId);
                loadStorages.put(storageType,loadIds);
            }
        }
        Load result = null;
        for(Map.Entry<String,List<String>> loadEntry : loadStorages.entrySet()){
            CustomResourceService customResourceService = findStorageModeResourceService(loadEntry.getKey());
            result = customResourceService.getCanUseLoad(taskLimiters, loadEntry.getValue(), vehicleContainers, fetchLoad, actionCode, nextActionCode, needLockStore, needLockTarget, needLockLoad, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare, currentCell, needBalance);
            if(result != null){
                break;
            }
        }
        return result;
    }

    @Override
    public Load getCanUseLoad(List<TaskLimiter> taskLimiters, List<String> loads, List<CustomLoadParam> vehicleContainers, CustomLoadParam fetchLoad, String actionCode, String nextActionCode, Boolean needLockStore, Boolean needLockTarget, Boolean needLockLoad, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo, MemoryNeedLockDTO memoryNeedLockDTO, Map<String, Object> replaceParams, Map<String, Object> appointTarget, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare,SysCell currentCell,boolean needBalance) {
        List<Container> containers = vehicleInfo.getContainers();
        List<String> containerLoads = vehicleContainers.stream().filter(customLoadParam -> customLoadParam.getLoadId() != null).map(CustomLoadParam::getLoadId).collect(Collectors.toList());
        boolean useLastVehicle = formTemplateService.getParamValue(vehicleTask.getSiteId(), "All", "use_last_vehicle", false);
        String taskId = vehicleTask.getTaskId();
        String currentVehicleCode = vehicleTask.getCurrentVehicleCode();
        Integer siteId = commonSiteMemory.getSiteId();
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        Load useLoad = null;
        Cell useCell = null;
        Map<String, StoreCellDTO> storeCellDTOS = new HashMap<>();
        List<String> canSwitchPod = new ArrayList<>();
        List<String> fetchLoadIds = getFetchLoads(fetchLoad,replaceParams,vehicleTask.getRequestParams(),appointTarget);

        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
        if(vehicleWorkStatusDTO == null){
            //rmsLogService.trace(siteId,"任务[{}]使用小车[{}]失败，当前小车无状态!",taskId,vehicleInfo.getVehicleCode());
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleStatusCanNotUse,MessageConstant.platform_task_failed_vehicleStatusCanNotUse);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            return null;
        }
        VehicleWaitTask vehicleWaitTask = vehicleWorkStatusDTO.getVehicleWaitTask();
        if(vehicleWaitTask != null && !CollectionUtils.isEmpty(vehicleWaitTask.getTaskCriteria())){
            rmsLogService.trace(siteId,"任务[{}]使用等待中的小车[{}]，当前小车等待条件[{}]!",taskId,vehicleInfo.getVehicleCode(), Util.GSON.toJson(vehicleWaitTask));
            String waitTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
            VehicleTask waitTask = null;
            if(waitTaskId != null && (memoryNeedLockDTO.getSwitchTaskId() == null || memoryNeedLockDTO.getSwitchTaskId().equals(waitTaskId))){
                waitTask = commonSiteMemory.getTaskFromExecute(waitTaskId);
            }
            for(TaskCriterion taskCriterion : vehicleWaitTask.getTaskCriteria()){
                List<AppointResource> appointResources = taskCriterion.getAppointResources();
                if(!CollectionUtils.isEmpty(appointResources)){
                    for(AppointResource appointResource : appointResources){
                        if(appointResource != null){
                            Map<String,Object> requestParams = null;
                            Map<String,Object> actualTarget = null;
                            if(waitTask != null){
                                requestParams = waitTask.getRequestParams();
                                actualTarget = waitTask.getActualTarget();
                            }
                            String type = ReplaceUtil.getResourceType(appointResource, null, null, replaceParams, requestParams, appointTarget);
                            if(type == null || !type.contains(ParamType.LOAD.toString())){
                                continue;
                            }
                            List<String> codes = appointResource.getCode();
                            String paramType = appointResource.getParamType();
                            List<String> resultCodes = new ArrayList<>();
                            if(codes != null){
                                for(String code : codes){
                                    if(code.startsWith("@")){
                                        List<String> replyCodes = ReplaceUtil.getActionCodes(null,requestParams,actualTarget,code);
                                        if(!CollectionUtils.isEmpty(replyCodes)){
                                            for(String replyCode : replyCodes){
                                                String resultCode = replyCode;
                                                if(paramType != null && !replyCode.contains(paramType)){
                                                    resultCode = Util.createId(siteId,paramType,replyCode);
                                                }
                                                resultCodes.add(resultCode);
                                            }
                                        }
                                    }else{
                                        resultCodes.add(code);
                                    }
                                }
                            }
                            if(!CollectionUtils.isEmpty(resultCodes)){
                                if(!Collections.disjoint(resultCodes,loads)){
                                    loads = loads.stream().filter(resultCodes::contains).collect(Collectors.toList());
                                }else{
                                    //rmsLogService.trace(siteId,"任务[{}]使用等待中的小车[{}]失败，当前小车等待条件[{}]不符合载具[{}]要求!",taskId,vehicleInfo.getVehicleCode(),Util.GSON.toJson(resultCodes),Util.GSON.toJson(loads));
                                    vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseWaitVehicle,MessageConstant.platform_task_failed_canNotUseWaitVehicle,actionCode,vehicleInfo.getId());
                                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                                    return null;
                                }
                            }

                        }
                    }

                }
            }
        }
        List<String> blockLocations = getVehicleMapBlockLocations(vehicleModel,scopeCode);
        CustomTask executeCustomTask = commonSiteMemory.getVehicleCustomTask(taskId);
        CustomLimit customLimit = executeCustomTask.getCustomStart().getCustomLimit();
        boolean useSameLogicResource = formTemplateService.getParamValue(siteId, "All", "useSameLogicResource", true);
        if (null != customLimit && null != customLimit.getUseMultipleLogic() && customLimit.getUseMultipleLogic()) {
            useSameLogicResource = false;
        }
        boolean useDeepLoad = formTemplateService.getParamValue(siteId, "All", "useDeepLoad", true);
        String vehicleAreaCode = currentCell.getAreaCode();
        for(int i = 0;i < loads.size();i++){
            String podId = loads.get(i);
            boolean canUsePod = true;
            Load pod = commonSiteMemory.getLoadMap().get(podId);
            if(pod != null && pod.getDisabled() != null && !pod.getDisabled()){
                TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,podId,ParamType.LOAD.toString(),vehicleTask,commonSiteMemory,false,needBalance);
                if(taskLimiter != null){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],载具已限流[{}]!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,Util.GSON.toJson(taskLimiter));
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_loadIsLimit,actionCode,podId,Util.GSON.toJson(taskLimiter));
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                TaskLimiter typeLimit = taskLimiterService.taskIsLimit(taskLimiters,pod.getType(),ParamType.LOAD+"_"+ParamType.TYPE,vehicleTask,commonSiteMemory,false,needBalance);
                if(typeLimit != null){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],载具类型已限流[{}]!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,Util.GSON.toJson(typeLimit));
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_loadTypeIsLimit,actionCode,podId,Util.GSON.toJson(typeLimit));
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                String locationId = pod.getLocationId();
                if(locationId == null || layout.getSysCellMap().get(locationId) == null){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],载具点位不存在!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId);
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_loadLocationIsNotFound,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                SysCell podCell = layout.getSysCellMap().get(locationId);
                MatrixMap matrixMap = mapService.getVehicleLocationMap(vehicleModel,podCell);
                if(matrixMap == null){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],载具点位[{}]在当前地图不存在!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,pod.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_loadLocationIsNotFound,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                Cell cell = podCell.getCellMap().get(matrixMap.getId());
                if(cell == null){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],载具点位[{}]在当前地图不存在!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,pod.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_loadLocationIsNotFound,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                if(blockLocations.contains(locationId)){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],载具点位[{}]为block点!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,pod.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_loadLocationIsBlock,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                TemporaryLockCellValue temporaryLockCellValue = commonSiteMemory.getTemporaryLockCellValueMap().get(locationId);
                if(temporaryLockCellValue != null && (temporaryLockCellValue.getVehicleUniqueId() == null || temporaryLockCellValue.getVehicleUniqueId().equals(vehicleInfo.getId()))){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],载具点位[{}]是临时不可走点!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,pod.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_loadLocationIsTemporaryBlock,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }

                if(customLimit != null && !CollectionUtils.isEmpty(customLimit.getCanUseLoadTypeLimit()) && !customLimit.getCanUseLoadTypeLimit().contains(pod.getLoadSpecificationCode())){
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],自定义任务限制了使用载具类型,当前载具类型!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,Util.GSON.toJson(customLimit.getCanUseLoadTypeLimit()),pod.getLoadSpecificationCode());
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_customTaskLimitLoadType,executeCustomTask.getName(),podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }

                if(customLimit != null && customLimit.getUseLoadFull() != null){
                    if("full".equals(customLimit.getUseLoadFull()) && (pod.getFullEfficiency() == null || pod.getFullEfficiency() < 100)){
                        vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_customTaskLimitLoadFull,executeCustomTask.getName(),podId);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                    if("empty".equals(customLimit.getUseLoadFull()) && pod.getFullEfficiency() != null && pod.getFullEfficiency().equals((float)100)){
                        vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_customTaskLimitLoadEmpty,executeCustomTask.getName(),podId);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                }

                if(useSameLogicResource && !ParamType.ELEVATOR.toString().equals(podCell.getAreaCode()) && !ParamType.ELEVATOR.toString().equals(vehicleAreaCode) && !podCell.getAreaCode().equals(vehicleAreaCode)){
                    vehicleTaskPrepare.setFailedReasons(podCell.getLocationId(),MessageConstant.platform_task_failed_logicIsNotSame,actionCode,podCell.getLocationId());
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }

                if(!vehicleModel.getSupportLoadTypes().contains(pod.getType())){
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]无法使用载具[{}],小车[{}]不支持当前载具!",taskId,actionCode,podId,vehicleInfo.getVehicleCode());
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_vehicleTypeNotSupportLoad,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }

                if(!CollectionUtils.isEmpty(vehicleModel.getSupportLoadModels()) && !vehicleModel.getSupportLoadModels().contains(pod.getLoadSpecificationCode())){
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_vehicleTypeNotSupportLoad,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                if(fetchLoadIds != null && !fetchLoadIds.contains("") && !fetchLoadIds.contains(pod.getLoadCode())){
                    canUsePod = false;
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],指定的载具[{}]中无当前载具!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,Util.GSON.toJson(fetchLoadIds));
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_fetchLoadHasAppointLoad,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                }
                if(canUsePod && needLockLoad != null && needLockLoad && !commonSiteMemory.canLockLoad(podId,taskId)){
                    canUsePod = false;
                    canSwitchPod.add(podId);
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_canNotLockLoad,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法锁中载具[{}],准备尝试载具是否可以切换!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId);
                }
                if(canUsePod && memoryNeedLockDTO.getLoadType() != null && !memoryNeedLockDTO.getLoadType().equals(pod.getType())){
                    canUsePod = false;
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_taskCanNotUseLoadType,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用载具[{}],任务已有载具类型[{}]!",vehicleInfo.getVehicleCode(),taskId,actionCode,podId,memoryNeedLockDTO.getLoadType());
                }
                //当前点是否需要锁存储点
                //当前点是否需要锁中
                //小车容器空间已满切没有当前货架
                //当前货架点位是否已经有小车存在
                if(canUsePod && fetchLoadIds != null && containers.size() == containerLoads.size()  && !containerLoads.contains(podId)){
                    canUsePod = false;
                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_vehicleIsFull,actionCode,podId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]无法使用载具[{}],小车[{}]储位已满且无当前载具!",taskId,actionCode,podId,vehicleInfo.getVehicleCode());
                }
//                VehicleInfo atCellVehicle = commonSiteMemory.getVehicleInfoByLocationId(locationId);
//                if(canUsePod && atCellVehicle != null && !atCellVehicle.getId().equals(vehicleInfo.getId())){
//                    canUsePod = false;
//                    vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_locationHasVehicle,actionCode,podId,atCellVehicle.getId());
//                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
//                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]小车[{}]无法使用载具[{}],当前载具下已有小车[{}]!",taskId,actionCode,vehicleInfo.getVehicleCode(),podId,atCellVehicle.getVehicleCode());
//                }
                //锁点位所在区域
                if(!commonSiteMemory.canLockCellAreaTask(locationId,taskId,vehicleInfo)){
                    canUsePod = false;
                    vehicleTaskPrepare.setFailedReasons(locationId,MessageConstant.platform_task_failed_canNotLockArea,actionCode,podCell.getLocationId());
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                }
                if(canUsePod && needLockTarget != null && needLockTarget){
                    Integer targetAngle = vehicleInfo.getDirection();
                    boolean lockTargetArea = formTemplateService.getParamValue(siteId,"All","lockTargetMethod",true);
                    if(lockTargetArea){
                        targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(locationId,matrixMap,commonSiteMemory);
                    }
                    ResultDTO<List<LockCell>> resultDTO = targetLocationLockService.canLockTargetCellUsingTask(cell,taskId,targetAngle,vehicleInfo);
                    if(!"0".equals(resultDTO.getCode())){
                        LockCell taskTargetLock = targetLocationLockService.getTargetCellValue(siteId,locationId);
                        String waitTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                        VehicleTask waitTask = commonSiteMemory.getTaskFromExecute(waitTaskId);
                        //rmsLogService.trace(siteId,"当前任务等待切换任务[{}],小车任务[{}],当前小车状态[{}]",memoryNeedLockDTO.getSwitchTaskId(),waitTaskId,Util.GSON.toJson(vehicleWorkStatusDTO));
                        if(taskTargetLock != null && (memoryNeedLockDTO.getSwitchTaskId() == null || memoryNeedLockDTO.getSwitchTaskId().equals(waitTaskId))
                                && waitTask != null && TaskStatus.Wait.equals(waitTask.getTaskStatus())
                                && waitTaskId.equals(taskTargetLock.getTaskId()) && VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){

                        }else{
                            canUsePod = false;
                            vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_canNotLockLoadTarget,actionCode,podId,Util.GSON.toJson(resultDTO.getData()));
                            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                            //rmsLogService.trace(siteId,"任务[{}]节点[{}]小车[{}]锁不中目标点锁，无法使用载具[{}]!",taskId,actionCode,vehicleInfo.getVehicleCode(),podId);
                            if((loads.size() == 1 || (useLastVehicle && i == 0))){
                                driveAway(commonSiteMemory,vehicleInfo.getId(),pod.getLocationId(),vehicleTask,vehicleTask.getCanUseVehicles(),resultDTO.getData());
                            }
                        }
                    }
                }

                if(canUsePod && fetchLoad != null && !CollectionUtils.isEmpty(fetchLoad.getTo_vehicle_storages())){
                    String index = fetchLoad.getTo_vehicle_storages().get(0);
                    long count = vehicleContainers.stream().filter(customLoadParam -> Integer.parseInt(customLoadParam.getStorageId()) >= Integer.parseInt(index) && (customLoadParam.getLoadId() == null || podId.equals(customLoadParam.getLoadId()))).count();
                    if(count <= 0){
                        canUsePod = false;
                        vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_vehicleIsFull,actionCode,podId);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        //rmsLogService.trace(siteId,"任务[{}]节点[{}]无法使用载具[{}],小车[{}]储位已满!",taskId,actionCode,podId,vehicleInfo.getVehicleCode());
                    }
                }
                if(canUsePod && needLockStore != null && needLockStore && pod.getStorageUniqueId() != null){

                    LockRes lockRes = storageLockService.canLockStorageForTask(commonSiteMemory.getSiteId(),pod.getStorageUniqueId(),podCell,taskId,pod.getLoadCode(),commonSiteMemory.getLoadSpecification(pod.getLoadSpecificationCode()),pod.getAngle());
                    if(lockRes.getCode() != 0){
                        canUsePod = false;
                        vehicleTaskPrepare.setFailedReasons(podId,MessageConstant.platform_task_failed_canNotLockLoadStorage,actionCode,podId);
                        //rmsLogService.trace(siteId,"任务[{}]节点[{}]小车[{}]锁不中储位锁，无法使用载具[{}]!",taskId,actionCode,vehicleInfo.getVehicleCode(),podId);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    }
                }
                //不能使用载具则解除当前节点锁中的资源锁
                if(!canUsePod){
                    commonSiteMemory.unlockAreaByTask(locationId,taskId,vehicleInfo.getId());
                    if(needLockTarget != null && needLockTarget){
                        //解除当前节点锁的目标点锁
                        if(memoryNeedLockDTO.getTargetLocations() == null || !memoryNeedLockDTO.getTargetLocations().contains(locationId)){
                            targetLocationLockService.unlockTargetLocationLockedByTask(siteId,taskId,locationId);
                        }
                    }
                    if(needLockStore != null && needLockStore){
                        String storageId = pod.getStorageUniqueId();
                        if(memoryNeedLockDTO.getStorages() == null || !memoryNeedLockDTO.getStorages().contains(storageId)){
                            storageLockService.removeTaskIdFromStorageLock(siteId,storageId,taskId);
                        }
                    }
                    if(needLockLoad != null && needLockLoad){
                        if(memoryNeedLockDTO.getLoads() == null || !pod.getType().equals(memoryNeedLockDTO.getLoadType()) || !memoryNeedLockDTO.getLoads().contains(pod.getLoadCode())){
                            commonSiteMemory.unLockLoadByTaskId(podId,taskId);
                        }
                    }
                }else{
                    useLoad = pod;
                    useCell = cell;
                    break;
                }
            }
        }
        //当前未能找到可用货架,尝试使用能够切换任务的货架,且货架不是深层货架
        if(useLoad == null && !CollectionUtils.isEmpty(canSwitchPod)){
            for(String podId : loads){
                rmsLogService.trace(siteId,"任务[{}]小车[{}]尝试使用载具[{}]切换!",taskId,vehicleInfo.getVehicleCode(),podId);
                if(!storeCellDTOS.containsKey(podId)){
                    //todo
                    Load pod = commonSiteMemory.getLoadMap().get(podId);
                    if(pod != null && pod.getLocationId() != null && (memoryNeedLockDTO.getLoadType() == null || memoryNeedLockDTO.getLoadType().equals(pod.getType()))){
                        SysCell podCell = layout.getSysCellMap().get(pod.getLocationId());
                        if(podCell == null || podCell.getCellMap() == null){
                            continue;
                        }
                        MatrixMap matrixMap = mapService.getVehicleLocationMap(vehicleModel,podCell);
                        if(matrixMap == null){
                            continue;
                        }
                        Cell cell = podCell.getCellMap().get(matrixMap.getId());
                        if(cell == null){
                            continue;
                        }
                        String waitTaskId = commonSiteMemory.getLoadLockMap().get(podId);
                        rmsLogService.trace(siteId,"当前任务等待切换任务[{}],载具锁任务[{}],当前小车状态[{}]",memoryNeedLockDTO.getSwitchTaskId(),waitTaskId,Util.GSON.toJson(vehicleWorkStatusDTO));
                        if(waitTaskId != null && (memoryNeedLockDTO.getSwitchTaskId() == null || memoryNeedLockDTO.getSwitchTaskId().equals(waitTaskId))){
                            VehicleTask waitTask = commonSiteMemory.getTaskFromExecute(waitTaskId);
                            if(waitTask != null){
                                rmsLogService.trace(siteId,"等待任务[{}]状态[{}],当前小车[{}],等待任务小车[{}],当前任务适配器[{}],等待任务适配器[{}],小车状态[{}]",waitTask.getTaskId(),waitTask.getTaskStatus(),currentVehicleCode,waitTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),waitTask.getVehicleModel(),vehicleWorkStatusDTO.getVehicleStatus());
                                if(TaskStatus.Wait.equals(waitTask.getTaskStatus())
                                        && currentVehicleCode.equals(waitTask.getCurrentVehicleCode())
                                        && vehicleTask.getVehicleModel().equals(waitTask.getVehicleModel())
                                        && vehicleWorkStatusDTO != null
                                        && VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){

                                    memoryNeedLockDTO.setSwitchTaskId(waitTaskId);
                                    useLoad = pod;
                                    useCell = cell;
                                    break;
                                }
                                if(taskService.checkVehicleCanInterrupter(false,vehicleInfo,commonSiteMemory)){
                                    memoryNeedLockDTO.setSwitchTaskId(waitTaskId);
                                    useLoad = pod;
                                    useCell = cell;
                                    break;
                                }
                            }

                        }
                    }
                }
            }
        }

        if(useLoad != null){
            if(needLockTarget != null && needLockTarget){
                memoryNeedLockDTO.addTargetCellId(actionCode,useCell.getLocationId());
            }
            if(needLockStore != null && needLockStore && useLoad.getStorageUniqueId() != null){
                memoryNeedLockDTO.addStoreCellId(actionCode,useLoad.getStorageUniqueId());
            }
            if(needLockLoad != null && needLockLoad){
                memoryNeedLockDTO.addLoads(useLoad.getLoadCode());
                memoryNeedLockDTO.addActionLoad(actionCode,useLoad.getLoadCode());
                memoryNeedLockDTO.setLoadType(useLoad.getType());
            }

            if(fetchLoad != null){
                fetchLoad.setLoadId(useLoad.getId());
                fetchLoad.setLoadCode(useLoad.getLoadCode());
                fetchLoad.setAngle(useLoad.getAngle());
                if(useLoad.getStorageUniqueId() != null){
                    fetchLoad.setFrom_storages(Arrays.asList(useLoad.getStorageUniqueId()));
                }else{
                    //查看是否在小车身上
                    for(CustomLoadParam customLoadParam : vehicleContainers){
                        if(useLoad.getId().equals(customLoadParam.getLoadId())){
                            fetchLoad.setFrom_storages(Arrays.asList(customLoadParam.getStorageId()));
                            customLoadParam.setLoadId(null);
                            customLoadParam.setLoadCode(null);
                            customLoadParam.setAngle(null);
                        }
                    }
                }
                if(fetchLoad.getTo_vehicle_storages() != null){
                    List<String> toVehicleStorages = new ArrayList<>();
                    for(String container : fetchLoad.getTo_vehicle_storages()){
                        int index = Integer.parseInt(container);
                        while (index < vehicleContainers.size()){
                            CustomLoadParam customLoadParam = vehicleContainers.get(index);
                            if(customLoadParam.getLoadId() != null && !customLoadParam.getLoadId().equals(useLoad.getId())){
                                index = index + 1;
                            }else{
                                customLoadParam.setLoadId(useLoad.getId());
                                customLoadParam.setLoadCode(useLoad.getLoadCode());
                                customLoadParam.setAngle(useLoad.getAngle());
                                customLoadParam.setStorageId(container);
                                vehicleContainers.set(index,customLoadParam);
                                toVehicleStorages.add(String.valueOf(index));
                                break;
                            }
                        }
                    }
                    fetchLoad.setTo_vehicle_storages(toVehicleStorages);
                }
            }
        }
        return useLoad;
    }

    @Override
    public String getCanUseRestLocation(List<TaskLimiter> taskLimiters,String paramKey,List<CustomLoadParam> containerLoads,CustomLoadParam fetchLoad,CustomLoadParam putLoad,LoadSpecification loadSpecification,
                                        Map<String,Object> appointTargetMap,String type,List<String> resourceCodes,AppointResource targetResource,SysCell currentCell,
                                        VehicleInfo vehicleInfo,VehicleTask vehicleTask,VehicleTaskPrepare vehicleTaskPrepare,CommonSiteMemory commonSiteMemory,
                                        Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,MemoryNeedLockDTO memoryNeedLockDTO,
                                        String code,String nextActionCode,String name,String stepResource,String stepResourceType,String stepTargetLocation,String stepTargetAngle,String stepTargetLogic,
                                        Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode) {
        CellAngle cellAngle = getRestLocation(taskLimiters,fetchLoad,putLoad,containerLoads,resourceCodes,type,needLockTarget,needLockStore,needLockLoad,loadSpecification,code,nextActionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,replaceParams,appointTarget,ParamType.REST,scopeCode,vehicleTaskPrepare,false);
        Layout layout = mapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
        String targetCode = null;
        Integer targetAngle = null;
        String areaCode = null;
        if(cellAngle != null){
            Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
            SysCell cell = layout.getSysCellMap().get(cellAngle.getLocationId());
            MatrixMap matrixMap = mapService.getVehicleLocationMap(vehicleModel,cell);
            targetCode = cellAngle.getLocationId();
            areaCode = cell.getAreaCode();
            targetAngle = cellAngle.getVehicleAngle();
            if(targetAngle == null){
                targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(targetCode,matrixMap,commonSiteMemory);
            }
        }else{
            //去地面储位找找
            CustomResourceService customResourceService = findStorageModeResourceService(ParamType.GROUND.toString());
            if(customResourceService != null){
                targetCode = customResourceService.getOtherRestLocation(taskLimiters,fetchLoad,putLoad,containerLoads,null,ParamType.REST.toString(),needLockTarget,needLockStore,needLockLoad,loadSpecification,code,nextActionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell.getLocationId(),memoryNeedLockDTO,replaceParams,appointTarget,null,scopeCode,vehicleTaskPrepare);
            }
        }
        if(targetCode != null){
            //判断下当前点上有没有储位
            if(paramKey != null){
                appointTargetMap.put(stepResource,targetCode);
                appointTargetMap.put(stepResourceType,ParamType.REST);
                appointTargetMap.put(stepTargetLocation,targetCode);
                appointTargetMap.put(stepTargetLogic,areaCode);
                appointTargetMap.put(stepTargetAngle,targetAngle);
                //appointTargetMap.put(stepLoad,loads);
            }else{
                //前置节点
                appointTargetMap.put(code+"_id",targetCode);
                appointTargetMap.put(code+"_type",ParamType.REST);
                appointTargetMap.put(code+"_location",targetCode);
                appointTargetMap.put(code+"_logic",areaCode);
                appointTargetMap.put(code+"_angle",targetAngle);
            }
            appointTargetMap.put(ParamType.TARGET+"-"+ParamType.CELL,targetCode);
            appointTargetMap.put(Constant.vehicleLogic,areaCode);
            return targetCode;
        }
        return null;
    }

    /**
     * 获取可用停车区点
     * @param taskLimiters
     * @param fetchLoad
     * @param putLoad
     * @param containerLoads
     * @param codes
     * @param type
     * @param needLockTarget
     * @param needLockStore
     * @param needLockLoad
     * @param loadSpecification
     * @param actionCode
     * @param nextActionCode
     * @param commonSiteMemory
     * @param vehicleTask
     * @param vehicleInfo
     * @param currentCell
     * @param memoryNeedLockDTO
     * @param replaceParams
     * @param appointTarget
     * @param paramType
     * @param scopeCode
     * @param vehicleTaskPrepare
     * @param needBalance
     * @return
     */
    public CellAngle getRestLocation(List<TaskLimiter> taskLimiters,CustomLoadParam fetchLoad,CustomLoadParam putLoad,List<CustomLoadParam> containerLoads,
                                     List<String> codes,String type,
                                     Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,LoadSpecification loadSpecification,
                                     String actionCode,String nextActionCode,CommonSiteMemory commonSiteMemory,
                                     VehicleTask vehicleTask,VehicleInfo vehicleInfo,SysCell currentCell,MemoryNeedLockDTO memoryNeedLockDTO,
                                     Map<String,Object> replaceParams,Map<String,Object> appointTarget,ParamType paramType,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare,Boolean needBalance){
        Integer siteId = commonSiteMemory.getSiteId();
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicle.getVehicleType());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);

        List<ResourceGroup> resourceGroups = new ArrayList<>();
        if(CollectionUtils.isEmpty(codes)){
            //没有指定组内容
            //根据小车所在组查找停车区
            //根据小车类型所在组查找停车区
            List<ResourceGroup> groups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleInfo.getId(),ParamType.REST.toString());
            if(!CollectionUtils.isEmpty(groups)){
                resourceGroups.addAll(groups);
            }
            groups = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE+"_"+ParamType.TYPE,vehicleInfo.getVehicleType(),ParamType.REST.toString());
            if(!CollectionUtils.isEmpty(groups)){
                resourceGroups.addAll(groups);
            }
        }else{
            List<ResourceGroup> customGroups = commonSiteMemory.getCustomGroups(codes);
            if(!CollectionUtils.isEmpty(customGroups)){
                resourceGroups.addAll(customGroups);
            }
        }
        if(!CollectionUtils.isEmpty(resourceGroups)){
            for(ResourceGroup resourceGroup : resourceGroups){
                String code = resourceGroup.getCode();
                TaskLimiter taskLimiter = taskLimiterService.taskIsLimit(taskLimiters,code,type,vehicleTask,commonSiteMemory,false,needBalance);
                if(taskLimiter != null){
                    continue;
                }
                RestCell restCell = MatrixMapUtil.getRestCell(layout,code);
                CellAngle cellAngle = getCanUseRestLocation(restCell,vehicleType,vehicleModel,taskLimiters,fetchLoad,putLoad,containerLoads,type,needLockTarget,needLockStore,needLockLoad,loadSpecification,actionCode,nextActionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,replaceParams,appointTarget,paramType,scopeCode,vehicleTaskPrepare);
                if(cellAngle != null){
                    return cellAngle;
                }
            }
        }else{
            //未指定任何的停车区
            //优先使用当前区域的
            if(!ParamType.ELEVATOR.toString().equals(currentCell.getAreaCode())){
                LogicMap logicMap = layout.getAreaList().get(currentCell.getAreaCode());
                if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getRestLocations())){
                    for(RestCell restCell : logicMap.getRestLocations()){
                        CellAngle cellAngle = getCanUseRestLocation(restCell,vehicleType,vehicleModel,taskLimiters,fetchLoad,putLoad,containerLoads,type,needLockTarget,needLockStore,needLockLoad,loadSpecification,actionCode,nextActionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,replaceParams,appointTarget,paramType,scopeCode,vehicleTaskPrepare);
                        if(cellAngle != null){
                            return cellAngle;
                        }
                    }
                }
            }

            for(LogicMap logicMap : layout.getAreaList().values()){
                if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getRestLocations())){
                    for(RestCell restCell : logicMap.getRestLocations()){
                        CellAngle cellAngle = getCanUseRestLocation(restCell,vehicleType,vehicleModel,taskLimiters,fetchLoad,putLoad,containerLoads,type,needLockTarget,needLockStore,needLockLoad,loadSpecification,actionCode,nextActionCode,commonSiteMemory,vehicleTask,vehicleInfo,currentCell,memoryNeedLockDTO,replaceParams,appointTarget,paramType,scopeCode,vehicleTaskPrepare);
                        if(cellAngle != null){
                            return cellAngle;
                        }
                    }
                }
            }
        }
        return null;
    }

    public CellAngle getCanUseRestLocation(RestCell restCell,VehicleType vehicleType,VehicleModel vehicleModel,List<TaskLimiter> taskLimiters,CustomLoadParam fetchLoad,CustomLoadParam putLoad,List<CustomLoadParam> containerLoads, String type,
                                           Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,LoadSpecification loadSpecification,
                                           String actionCode,String nextActionCode,CommonSiteMemory commonSiteMemory,
                                           VehicleTask vehicleTask,VehicleInfo vehicleInfo,SysCell currentCell,MemoryNeedLockDTO memoryNeedLockDTO,
                                           Map<String,Object> replaceParams,Map<String,Object> appointTarget,ParamType paramType,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare){
        if(restCell != null && !CollectionUtils.isEmpty(restCell.getRestLocations())){
            boolean flag = false;
            List<SupportType> supportTypes = restCell.getSupportTypes();
            if(CollectionUtils.isEmpty(supportTypes)){
                flag = true;
            }
            for(SupportType supportType : supportTypes){
                if((supportType.getVehicleType() == null || supportType.getVehicleType().equals(vehicleType.getCode()))
                        && (CollectionUtils.isEmpty(supportType.getVehicleModels()) || supportType.getVehicleModels().contains(vehicleModel.getCode()))){
                    flag = true;
                    break;
                }
            }
            if(flag){
                List<ResourceScore> scores = computeScore(null,restCell.getRestLocations().stream().map(CellAngle::getLocationId).collect(Collectors.toList()),ParamType.REST,vehicleType,commonSiteMemory,currentCell,containerLoads,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode,false,restCell.getSortType());
                List<String> restLocations = scores.stream().sorted(Comparator.comparing(ResourceScore::getScore,Comparator.reverseOrder())).map(ResourceScore::getItem).collect(Collectors.toList());
                Map<String,Object> requestParams = vehicleTask.getRequestParams();
                if(requestParams != null){
                    List<String> blockLocations = ReplaceUtil.getListValue(requestParams.get("blockLocations"));
                    if(!CollectionUtils.isEmpty(blockLocations)){
                        restLocations.removeAll(blockLocations);
                    }
                }
                String restLocation = getTaskCanUseLocation(taskLimiters, fetchLoad, putLoad, containerLoads, restLocations, type, needLockTarget, needLockStore, needLockLoad, loadSpecification, actionCode, nextActionCode, commonSiteMemory, vehicleTask, vehicleInfo, currentCell.getLocationId(), memoryNeedLockDTO, replaceParams, appointTarget, paramType, scopeCode, vehicleTaskPrepare);
                if(restLocation != null){
                    return restCell.getRestLocationMap().get(restLocation);
                }
            }
        }
        return null;
    }

    @Override
    public String getOtherRestLocation(List<TaskLimiter> taskLimiters, CustomLoadParam fetchLoad, CustomLoadParam putLoad, List<CustomLoadParam> containerLoads,
                                       List<String> codes, String type,
                                       Boolean needLockTarget, Boolean needLockStore, Boolean needLockLoad, LoadSpecification loadSpecification,
                                       String actionCode, String nextActionCode, CommonSiteMemory commonSiteMemory,
                                       VehicleTask vehicleTask, VehicleInfo vehicleInfo, String currentLocationId, MemoryNeedLockDTO memoryNeedLockDTO,
                                       Map<String,Object> replaceParams, Map<String,Object> appointTarget, ParamType paramType, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare){
        return null;
    }

    /**
     * 区分储位
     * 普通储位/出口储位/深层储位/队列储位等
     *
     */
    @Override
    public Storage switchStorage(List<TaskLimiter> taskLimiters, String actionCode, String nextActionCode, List<CustomLoadParam> vehicleContainers, CustomLoadParam putLoad,
                                 List<String> storages, CommonSiteMemory commonSiteMemory,CustomLimit customLimit,
                                 Boolean needLockTarget, Boolean needLockStore, LoadSpecification loadSpecification,
                                 String taskId, VehicleTask vehicleTask, VehicleInfo vehicleInfo, Integer siteId, MemoryNeedLockDTO memoryNeedLockDTO,
                                 Map<String,Object> replaceParams, Map<String,Object> requestParams, Map<String,Object> appointTarget, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare, SysCell currentCell, boolean needBalance){
        Integer index = null;
        String putLoadId = null;
        Load vehicleLoad = null;
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
        if(putLoad != null){
            List<String> putLoads = getPutLoads(putLoad,replaceParams,requestParams,appointTarget);
            if(putLoads == null){
                //rmsLogService.trace(siteId,"任务[{}]使用小车[{}]放载具时,节点动作[{}]放载具未提供小车储位!",taskId,vehicleInfo.getId(),actionCode);
                vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_putLoadNotFoundLoad,MessageConstant.platform_task_failed_putLoadNotFoundLoad,actionCode);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                return null;
            }
            if(putLoads.size() > 1 && !putLoads.contains("")){
                String loadCode = putLoads.get(0);
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                List<String> supportLoadTypeCodes = vehicleModel.getSupportLoadTypes();
                Map<String,String> vehicleLoads = vehicleContainers.stream().collect(Collectors.toMap(CustomLoadParam::getLoadId,CustomLoadParam::getStorageId,(k1,k2)->k1));
                if(!CollectionUtils.isEmpty(supportLoadTypeCodes) && !CollectionUtils.isEmpty(vehicleLoads)){
                    for(String loadTypeCode : supportLoadTypeCodes){
                        String id = Util.createId(vehicleInfo.getSiteId(),loadTypeCode,loadCode);
                        if(vehicleLoads.containsKey(id)){
                            vehicleLoad = commonSiteMemory.getLoadById(id);
                            if(vehicleLoad != null && vehicleLoad.getDisabled() != null && !vehicleLoad.getDisabled()){
                                index = Integer.parseInt(vehicleLoads.get(id));
                                putLoadId = id;
                                break;
                            }
                        }
                    }
                }
            }else if(!CollectionUtils.isEmpty(putLoad.getFrom_vehicle_storages())){
                String vehicleStorage = putLoad.getFrom_vehicle_storages().get(0);
                Integer vehicleStorageIndex = null;
                if(vehicleStorage.startsWith("@")){
                    List<String> loads = ReplaceUtil.getActionCodes(replaceParams, requestParams, appointTarget, vehicleStorage);
                    if(!CollectionUtils.isEmpty(loads)){
                        vehicleStorageIndex = Integer.parseInt(loads.get(0));
                    }
                }else{
                    vehicleStorageIndex = Integer.parseInt(vehicleStorage);
                }
                if(vehicleStorageIndex != null){
                    putLoadId = vehicleContainers.get(vehicleStorageIndex).getLoadId();
                    vehicleLoad = commonSiteMemory.getLoadById(putLoadId);
                    index = vehicleStorageIndex;
                }
            }
        }

        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        List<String> blockLocations = getVehicleMapBlockLocations(vehicleModel,scopeCode);
        boolean useSameLogicResource = formTemplateService.getParamValue(siteId, "All", "useSameLogicResource", true);
        if (null != customLimit && null != customLimit.getUseMultipleLogic() && customLimit.getUseMultipleLogic()) {
            useSameLogicResource = false;
        }
        String vehicleAreaCode = currentCell.getAreaCode();
        String result = null;
        for(String storageId : storages){
            Storage storage = commonSiteMemory.getStorageById(storageId);
            if(storage != null) {
                if (storage.getDisabled() != null && storage.getDisabled()) {
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]不可用!",taskId,actionCode,vehicleInfo.getId(),storageId);
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_canNotUseStorage,actionCode,storageId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                StorageType storageType = commonSiteMemory.getStorageType(storage.getStorageType());
                if (memoryNeedLockDTO.getLoadType() != null && (storageType == null || CollectionUtils.isEmpty(storageType.getSupportLoadTypes()) || !storageType.getSupportLoadTypes().contains(memoryNeedLockDTO.getLoadType()))) {
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]不知道任务的载具类型!",taskId,actionCode,vehicleInfo.getId(),storageId);
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageNotSupportLoadType,actionCode,storageId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                StorageModel storageModel = storage.getModel();
                if(storageModel == null){
                    storageModel = storageModelRepository.findByCode(storage.getStorageModel());
                }

                if(!ParamType.GROUND.toString().equals(storage.getStorageType())){
                    if(storageModel == null || storageModel.getSupportLoadModels() == null || storageModel.getSupportLoadModels().contains(vehicleLoad.getLoadSpecificationCode())){
                        vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageNotSupportLoadModel,actionCode,storageId);
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        continue;
                    }
                }

                TaskLimiter storageLimit = taskLimiterService.taskIsLimit(taskLimiters,storageId, ParamType.STORE.toString(), vehicleTask, commonSiteMemory,false,needBalance);
                if (storageLimit != null) {
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]被限流[{}]!",taskId,actionCode,vehicleInfo.getId(),storageId,Util.GSON.toJson(storageLimit));
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageIsLimit,actionCode,storageId,Util.GSON.toJson(storageLimit));
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }

                TaskLimiter storageTypeLimit = taskLimiterService.taskIsLimit(taskLimiters,storage.getStorageType().toString(), ParamType.STORE + "_" + ParamType.TYPE,  vehicleTask, commonSiteMemory,false,needBalance);
                if (storageTypeLimit != null) {
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]类型被限流[{}]!",taskId,actionCode,vehicleInfo.getId(),storageId,Util.GSON.toJson(storageTypeLimit));
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageTypeIsLimit,actionCode,storageId,Util.GSON.toJson(storageTypeLimit));
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                String locationId = storage.getLocationId();
                SysCell sysCell = layout.getSysCellMap().get(locationId);
                if (sysCell == null || sysCell.getCellMap() == null) {
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]点位不存在!",taskId,actionCode,vehicleInfo.getId(),storageId,storage.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsNotFound,actionCode,storageId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                MatrixMap matrixMap = mapService.getVehicleLocationMap(vehicleModel,sysCell);
                if(matrixMap == null){
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]点位不存在!",taskId,actionCode,vehicleInfo.getId(),storageId,storage.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsNotFound,actionCode,storageId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }

                Cell cell = sysCell.getCellMap().get(matrixMap.getId());
                if(cell == null){
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]点位不存在!",taskId,actionCode,vehicleInfo.getId(),storageId,storage.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsNotFound,actionCode,storageId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                if (blockLocations.contains(locationId)) {
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]点位是block点!",taskId,actionCode,vehicleInfo.getId(),storageId,storage.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsBlock,actionCode,storageId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                TemporaryLockCellValue temporaryLockCellValue = commonSiteMemory.getTemporaryLockCellValueMap().get(locationId);
                if (temporaryLockCellValue != null && (temporaryLockCellValue.getVehicleUniqueId() == null || temporaryLockCellValue.getVehicleUniqueId().equals(vehicleInfo.getId()))) {
                    //rmsLogService.trace(siteId,"任务[{}]节点[{}]使用小车[{}]使用的储位[{}]点位是临时不可走点!",taskId,actionCode,vehicleInfo.getId(),storageId,storage.getLocationId());
                    vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsTemporaryBlock,actionCode,storageId);
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                if(useSameLogicResource && !ParamType.ELEVATOR.toString().equals(sysCell.getAreaCode()) && !ParamType.ELEVATOR.toString().equals(vehicleAreaCode) && !sysCell.getAreaCode().equals(vehicleAreaCode)){
                    vehicleTaskPrepare.setFailedReasons(cell.getLocationId(),MessageConstant.platform_task_failed_logicIsNotSame,actionCode,cell.getLocationId());
                    taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                    continue;
                }
                if(needLockTarget != null && needLockTarget){
                    Integer targetAngle = vehicleInfo.getDirection();
                    boolean lockTargetArea = formTemplateService.getParamValue(siteId,"All","lockTargetMethod",true);
                    if(lockTargetArea){
                        targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(cell.getLocationId(), matrixMap,commonSiteMemory);
                    }
                    ResultDTO<List<LockCell>> resultDTO = targetLocationLockService.canLockTargetCellUsingTask(cell,taskId,targetAngle,vehicleInfo);
                    if(!"0".equals(resultDTO.getCode())){

                        vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_canNotLockStorageTarget,actionCode,storageId,Util.GSON.toJson(resultDTO.getData()));
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用储位[{}],无法锁中目标点[{}]",vehicleInfo.getVehicleCode(),taskId,actionCode,storageId,cell.getLocationId());
                        continue;
                    }
                }
                result = checkCanPutLoad(commonSiteMemory,putLoad,replaceParams,requestParams,appointTarget,vehicleTask,actionCode,vehicleInfo,vehicleType,vehicleContainers,needLockTarget,needLockStore,Arrays.asList(storageId),vehicleLoad,loadSpecification,index,scopeCode,memoryNeedLockDTO,vehicleTaskPrepare,currentCell);
                if(result != null){
                    break;
                }
            }else{
                vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_canNotUseStorage,actionCode,storageId);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);

            }
        }

        return commonSiteMemory.getStorageById(result);
    }

    public String checkCanPutLoad(CommonSiteMemory commonSiteMemory,CustomLoadParam put,Map<String,Object> replaceParams,Map<String,Object> requestParams,Map<String,Object> appointTarget,
                                   VehicleTask vehicleTask,String actionCode,VehicleInfo vehicleInfo,VehicleType vehicleType,List<CustomLoadParam> vehicleContainers,Boolean needLockTarget,Boolean needLockStore,
                                   List<String> storageIds,Load putLoad,LoadSpecification loadSpecification,Integer index,String scopeCode,MemoryNeedLockDTO memoryNeedLockDTO,VehicleTaskPrepare vehicleTaskPrepare,SysCell currentCell){
        Integer siteId = commonSiteMemory.getSiteId();
        String taskId = vehicleTask.getTaskId();
        String useStorageId = null;
        boolean useLastVehicle = formTemplateService.getParamValue(siteId, "All", "use_last_vehicle", false);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
        if(vehicleWorkStatusDTO == null){
            //rmsLogService.trace(siteId,"任务[{}]使用小车[{}]失败，当前小车无状态!",taskId,vehicleInfo.getVehicleCode());
            vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleStatusCanNotUse,MessageConstant.platform_task_failed_vehicleStatusCanNotUse);
            taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            return null;
        }
        String loadCode = null;
        String loadId = null;
        LoadSpecification loadModel = null;
        Integer loadAngel = null;
        if(putLoad != null){
            loadId = putLoad.getId();
            loadCode = putLoad.getLoadCode();
            loadModel = commonSiteMemory.getLoadSpecification(putLoad.getLoadSpecificationCode());
            loadAngel = putLoad.getAngle();
        }else{
            loadId = taskId;
            loadCode = taskId;
            loadModel = loadSpecification;
            loadAngel = 0;
            index = 0;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        for(int i = 0;i < storageIds.size();i++){
            String storageId = storageIds.get(i);
            Storage storage = commonSiteMemory.getStorageById(storageId);
            String locationId = null;
            String storageType = null;
            if(storage == null){
                storageType = ParamType.GROUND.toString();
                locationId = storageId.substring(storageId.lastIndexOf(storageType.toString())+storageType.toString().length()+1);
            }else{
                locationId = storage.getLocationId();
                storageType = storage.getStorageType();
            }
            if(locationId == null){
                vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsNotFound,actionCode,storageId);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            SysCell cell = layout.getSysCellMap().get(locationId);
            if(cell == null || cell.getCellMap() == null){
                //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用储位[{}],当前储位点[{}]在地图[{}]中不存在!",vehicleInfo.getVehicleCode(),taskId,actionCode,storageId,locationId,matrixMap.getName());
                vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsNotFound,actionCode,storageId);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            MatrixMap matrixMap = mapService.getVehicleLocationMap(vehicleModel,cell);
            if(matrixMap == null){
                //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用储位[{}],当前储位点[{}]在地图[{}]中不存在!",vehicleInfo.getVehicleCode(),taskId,actionCode,storageId,locationId,matrixMap.getName());
                vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsNotFound,actionCode,storageId);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            Cell storageCell = cell.getCellMap().get(matrixMap.getId());
            if(storageCell == null){
                //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法使用储位[{}],当前储位点[{}]在地图[{}]中不存在!",vehicleInfo.getVehicleCode(),taskId,actionCode,storageId,locationId,matrixMap.getName());
                vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_storageLocationIsNotFound,actionCode,storageId);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                continue;
            }
            boolean canUse = true;
            //锁点位所在区域
            if(!commonSiteMemory.canLockCellAreaTask(locationId,taskId,vehicleInfo)){
                canUse = false;
                vehicleTaskPrepare.setFailedReasons(locationId,MessageConstant.platform_task_failed_canNotLockArea,actionCode,cell.getLocationId());
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
            }
            if(canUse && needLockTarget != null && needLockTarget){
                Integer targetAngle = vehicleInfo.getDirection();
                boolean lockTargetArea = formTemplateService.getParamValue(siteId,"All","lockTargetMethod",true);
                if(lockTargetArea){
                    targetAngle = taskBuildService.getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle)).getTargetLocationVehicleAngle(locationId, matrixMap,commonSiteMemory);
                }
                ResultDTO<List<LockCell>> resultDTO = targetLocationLockService.canLockTargetCellUsingTask(storageCell,taskId,targetAngle,vehicleInfo);
                if(!"0".equals(resultDTO.getCode())){
                    LockCell taskTargetLock = targetLocationLockService.getTargetCellValue(siteId,locationId);
                    String waitTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                    VehicleTask waitTask = commonSiteMemory.getTaskFromExecute(waitTaskId);
                    //rmsLogService.trace(siteId,"当前任务等待切换任务[{}],小车任务[{}],当前小车状态[{}]",memoryNeedLockDTO.getSwitchTaskId(),waitTaskId,Util.GSON.toJson(vehicleWorkStatusDTO));
                    if(taskTargetLock != null && (memoryNeedLockDTO.getSwitchTaskId() == null || memoryNeedLockDTO.getSwitchTaskId().equals(waitTaskId))
                            && waitTask != null && TaskStatus.Wait.equals(waitTask.getTaskStatus())
                            && waitTaskId.equals(taskTargetLock.getTaskId()) && VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){

                    }else{
                        //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法锁中储位[{}]目标点[{}]!",vehicleInfo.getVehicleCode(),taskId,actionCode,storageId,locationId);
                        vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_canNotLockStorageTarget,actionCode,storageId,Util.GSON.toJson(resultDTO.getData()));
                        taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                        canUse = false;
                        if(storageIds.size() == 1 || (useLastVehicle && i == 0)){
                            driveAway(commonSiteMemory,vehicleInfo.getId(),cell.getLocationId(),vehicleTask,resultDTO.getData());
                        }
                    }
                }
            }
            if(canUse && needLockStore != null && needLockStore && 0 != storageLockService.canLockStorageForTask(siteId,storageId,cell,taskId,loadCode,loadModel,loadAngel).getCode()){
                //rmsLogService.trace(siteId,"小车[{}]任务[{}]节点[{}]无法锁中储位[{}]!",vehicleInfo.getVehicleCode(),taskId,actionCode,storageId);
                vehicleTaskPrepare.setFailedReasons(storageId,MessageConstant.platform_task_failed_canNotLockStorage,actionCode,storageId);
                taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,vehicleTask.getTaskId(),vehicleTaskPrepare.getVehicleUniqueId(),vehicleTaskPrepare);
                canUse = false;
            }
            if(canUse){
                if(put != null){
                    CustomLoadParam customLoadParam = vehicleContainers.get(index);
                    customLoadParam.setLoadId(null);
                    customLoadParam.setLoadCode(null);
                    customLoadParam.setAngle(null);
                    vehicleContainers.set(index,customLoadParam);
                    put.setLoadId(loadId);
                    put.setLoadCode(loadCode);
                    put.setAngle(loadAngel);
                    put.setTo_storages(Arrays.asList(storageId));
                    put.setFrom_vehicle_storages(Arrays.asList(String.valueOf(index)));
                }
                useStorageId = storageId;
                break;
            }else{
                commonSiteMemory.unlockAreaByTask(locationId,taskId,vehicleInfo.getId());
                if(needLockTarget != null && needLockTarget){
                    //解除当前节点锁的目标点锁
                    if(memoryNeedLockDTO.getTargetLocations() != null && !memoryNeedLockDTO.getTargetLocations().contains(locationId)){
                        targetLocationLockService.unlockTargetLocationLockedByTask(siteId,taskId,locationId);
                    }
                }
                if(needLockStore != null && needLockStore && (memoryNeedLockDTO.getStorages() == null || !memoryNeedLockDTO.getStorages().contains(storageId))){
                    storageLockService.unlockStoreCellsByTaskId(siteId,taskId,storageId);
                }
            }
        }
        return useStorageId;
    }

    protected List<String> getFetchLoads(CustomLoadParam fetchLoad,Map<String,Object> replaceParams,Map<String,Object> requestParams,Map<String,Object> appointTarget){
        List<String> fetchLoadIds = null;
        if(fetchLoad != null){
            String fetchLoadId = fetchLoad.getLoadId();
            if(StringUtils.isEmpty(fetchLoadId)){
                fetchLoadIds = Arrays.asList("");
            }else{
                if(fetchLoadId.contains("@")){
                    fetchLoadIds= ReplaceUtil.getActionCodes(replaceParams,requestParams,appointTarget,fetchLoadId);
                }else{
                    fetchLoadIds = new ArrayList<>();
                    fetchLoadIds.add(fetchLoadId);
                }
            }
        }
        return fetchLoadIds;
    }

    protected List<String> getPutLoads(CustomLoadParam putLoad,Map<String,Object> replaceParam,Map<String,Object> requestParams,Map<String,Object> appointTargetMap){
        List<String> putLoads = null;
        if(putLoad != null){
            putLoads = new ArrayList<>();
            if(putLoad.getLoadCode() != null){
                if(putLoad.getLoadCode().startsWith("@")){
                    List<String> loads = ReplaceUtil.getActionCodes(replaceParam, requestParams, appointTargetMap, putLoad.getLoadCode());
                    if(!CollectionUtils.isEmpty(loads)){
                        putLoads.addAll(loads);
                    }
                }else{
                    putLoads.add(putLoad.getLoadCode());
                }
            }else{
                putLoads.add("");
            }
        }
        return putLoads;
    }

    /**
     * 驱离目标点的空闲小车
     *
     * @param commonSiteMemory
     * @param locationId
     */
    public VehicleTask driveAway(CommonSiteMemory commonSiteMemory,String useVehicleUniqueId,String locationId,VehicleTask prepareTask,List<String> canUseVehicle,List<LockCell> lockCells){
        return customTaskService.driveAway(commonSiteMemory, useVehicleUniqueId, locationId, prepareTask, canUseVehicle, lockCells);
    }

    /**
     * 驱离目标点的空闲小车
     *
     * @param commonSiteMemory
     * @param locationId
     */
    public VehicleTask driveAway(CommonSiteMemory commonSiteMemory,String vehicleUniqueId,String locationId,VehicleTask vehicleTask,List<LockCell> lockCells){
        return driveAway(commonSiteMemory,vehicleUniqueId, locationId, vehicleTask,null,lockCells);
    }

    /**
     * 指定小车所有可以休息的点位，如果小车当前点位已经是可休息的，也会一起返回
     *
     * @param vehicleTask
     * @return
     */
    public List<String> getRestStoreCells(VehicleInfo vehicleInfo, VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, Layout layout, String scopeCode, SysCell currentCell) {
        return taskService.getRestStoreCells(vehicleInfo, vehicleTask, commonSiteMemory, layout, scopeCode, currentCell);
    }




    /**
     * 获取block点
     * @param vehicleModel
     * @param scopeCode
     * @return
     */
    public List<String> getVehicleMapBlockLocations(VehicleModel vehicleModel,String scopeCode){
        List<String> blockLocations = new ArrayList<>();
        if(!CollectionUtils.isEmpty(vehicleModel.getSupportMapIds())){
            for(String mapId : vehicleModel.getSupportMapIds()){
                MatrixMap matrixMap = mapService.getMemoryMatrixMap(mapId);
                if(matrixMap != null){
                    blockLocations.addAll(MatrixMapUtil.getAllBlockCells(matrixMap,scopeCode));
                }
            }
        }
        return blockLocations;
    }

    private CustomResourceService findStorageModeResourceService(String storageType) {
        if(storageType != null){
            String code = Constant.STORAGE_MODE+storageType;
            CustomResourceService customResourceService = SpringUtil.getBeanByName(code,CustomResourceService.class);
            if(customResourceService != null){
                return customResourceService;
            }
        }
        return this;
    }

    private String getStepResource(CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,String actionCode,Map<String,Object> appointTarget,ParamType paramType){
        return taskService.getStepResource(commonSiteMemory,vehicleTask,actionCode,appointTarget,paramType);
    }

}
