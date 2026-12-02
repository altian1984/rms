package com.dao.scene.custom;


import com.dao.common.SortType;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.resource.MemberDTO;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.plugin.PluginProgram;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.entity.*;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.entity.TaskLimiter;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.*;

@Component
@Slf4j
public class CustomTaskDispatcher {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private AbstractResourceService abstractResourceService;


    private CustomResourceService findCustomResourceService(VehicleTask vehicleTask,String actionCode,Integer siteId,String method) {
        CustomResourceService customResourceService = null;
        if(vehicleTask.getItem() != null){
            customResourceService = SpringUtil.getBeanByName(Constant.CUSTOM_TASK+vehicleTask.getItem(),CustomResourceService.class);
        }
        String code = null;
        if(customResourceService == null){
            if (siteId != null) {
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
                if(customTask != null){
                    if(customTask.getCustomActions() != null && customTask.getCustomActions().containsKey(actionCode)){
                        CustomAction customAction = customTask.getCustomActions().get(actionCode);
                        if(customAction.getItem() != null){
                            code = Constant.CUSTOM_TASK+customAction.getItem();
                        }
                    }else if(customTask.getCustomPreActions() != null && customTask.getCustomPreActions().containsKey(actionCode)){
                        CustomAction customAction = customTask.getCustomPreActions().get(actionCode);
                        if(customAction.getItem() != null){
                            code = Constant.CUSTOM_TASK+customAction.getItem();
                        }
                    }else{
                        CustomWaitAction customWaitAction = customTask.getCustomWaits().get(actionCode);
                        if(customWaitAction != null && customWaitAction.getItem() != null){
                            code = Constant.CUSTOM_TASK+customWaitAction.getItem();
                        }
                    }
                    customResourceService = SpringUtil.getBeanByName(code,CustomResourceService.class);
                }
                if(customResourceService == null){
                    PluginProgram pluginProgram = commonSiteMemory.getPluginProgramMap().get(method);
                    if(pluginProgram != null && !StringUtils.isEmpty(pluginProgram.getPluginCode())){
                        code = pluginProgram.getPluginCode();
                        customResourceService = SpringUtil.getBeanByName(code,CustomResourceService.class);
                    }
                }
            }
        }
        if(customResourceService == null){
            customResourceService = abstractResourceService;
        }
        return customResourceService;
    }


    public Load getTaskCanUseLoad(List<TaskLimiter> taskLimiters,List<String> codes,List<CustomLoadParam> vehicleContainers,CustomLoadParam fetchLoad,
                                  String actionCode,String nextActionCode,String type,String paramType,String currentLocationId,
                                  Boolean needLockStore,Boolean needLockTarget,Boolean needLockLoad,
                                  CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,VehicleInfo vehicleInfo,
                                  MemoryNeedLockDTO memoryNeedLockDTO,
                                  Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare){
        CustomResourceService customResourceService = findCustomResourceService(vehicleTask,actionCode,commonSiteMemory.getSiteId(),"getTaskCanUseLoad");
        return customResourceService.getTaskCanUseLoad(taskLimiters, codes, vehicleContainers, fetchLoad, actionCode, nextActionCode, type, paramType, currentLocationId, needLockStore, needLockTarget, needLockLoad, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare);
    }

    public Storage getTaskCanUseStorage(List<TaskLimiter> taskLimiters,
                                        List<String> codes, String modelType,
                                        List<CustomLoadParam> vehicleContainers,
                                        CustomLoadParam fetchLoad, CustomLoadParam putLoad,
                                        String actionCode, String nextActionCode,
                                        AppointResource target, String currentLocationId,
                                        Boolean needLockStore, Boolean needLockTarget, Boolean needLockLoad, LoadSpecification loadSpecification,
                                        CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo, MemoryNeedLockDTO memoryNeedLockDTO,
                                        Map<String,Object> replaceParams, Map<String,Object> appointTarget,
                                        String scopeCode, VehicleTaskPrepare vehicleTaskPrepare){
        CustomResourceService customResourceService = findCustomResourceService(vehicleTask,actionCode,commonSiteMemory.getSiteId(),"getTaskCanUseStorage");
        return customResourceService.getTaskCanUseStorage(taskLimiters, codes, modelType, vehicleContainers, fetchLoad, putLoad, actionCode, nextActionCode, target, currentLocationId, needLockStore, needLockTarget, needLockLoad, loadSpecification, commonSiteMemory, vehicleTask, vehicleInfo, memoryNeedLockDTO, replaceParams, appointTarget, scopeCode, vehicleTaskPrepare);
    }

    public String getTaskCanUseLocation(List<TaskLimiter> taskLimiters, CustomLoadParam fetchLoad, CustomLoadParam putLoad, List<CustomLoadParam> containerLoads,
                                 List<String> codes, String type,
                                 Boolean needLockTarget, Boolean needLockStore, Boolean needLockLoad, LoadSpecification loadSpecification,
                                 String actionCode, String nextActionCode, CommonSiteMemory commonSiteMemory,
                                 VehicleTask vehicleTask, VehicleInfo vehicleInfo, String currentLocationId, MemoryNeedLockDTO memoryNeedLockDTO,
                                 Map<String,Object> replaceParams, Map<String,Object> appointTarget, ParamType paramType, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare){
        CustomResourceService customResourceService = findCustomResourceService(vehicleTask,actionCode,commonSiteMemory.getSiteId(),"getTaskCanUseLocation");
        return customResourceService.getTaskCanUseLocation(taskLimiters, fetchLoad, putLoad, containerLoads, codes, type, needLockTarget, needLockStore, needLockLoad, loadSpecification, actionCode, nextActionCode, commonSiteMemory, vehicleTask, vehicleInfo, currentLocationId, memoryNeedLockDTO, replaceParams, appointTarget, paramType, scopeCode, vehicleTaskPrepare);
    }

    public List<ResourceScore> computeScore(String paramType, List<String> codes, ParamType type, VehicleType vehicleType, CommonSiteMemory commonSiteMemory, SysCell currentCell, List<CustomLoadParam> loadParams, VehicleInfo vehicleInfo, String scopeCode, VehicleTask vehicleTask, VehicleTaskPrepare vehicleTaskPrepare, String actionCode, boolean computeVehicle, SortType sortType){
        CustomResourceService customResourceService = findCustomResourceService(vehicleTask,actionCode,commonSiteMemory.getSiteId(),"computeScore");
        return customResourceService.computeScore(paramType, codes, type, vehicleType, commonSiteMemory, currentCell,loadParams,vehicleInfo,scopeCode,vehicleTask.getTaskId(),vehicleTaskPrepare,actionCode, computeVehicle, sortType);
    }

    public String getCanUseRestLocation(List<TaskLimiter> taskLimiters,String paramKey,List<CustomLoadParam> containerLoads,CustomLoadParam fetchLoad,CustomLoadParam putLoad,LoadSpecification loadSpecification,
                                        Map<String,Object> appointTargetMap,String type,List<String> resourceCodes,AppointResource targetResource,SysCell currentCell,
                                        VehicleInfo vehicleInfo,VehicleTask vehicleTask,VehicleTaskPrepare vehicleTaskPrepare,CommonSiteMemory commonSiteMemory,
                                        Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,MemoryNeedLockDTO memoryNeedLockDTO,
                                        String code,String nextActionCode,String name,String stepResource,String stepResourceType,String stepTargetLocation,String stepTargetAngle,String stepTargetLogic,
                                        Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode){
        CustomResourceService customResourceService = findCustomResourceService(vehicleTask,code,commonSiteMemory.getSiteId(),"getCanUseRestLocation");
        return customResourceService.getCanUseRestLocation(taskLimiters, paramKey, containerLoads, fetchLoad, putLoad, loadSpecification, appointTargetMap, type, resourceCodes, targetResource, currentCell, vehicleInfo, vehicleTask, vehicleTaskPrepare, commonSiteMemory, needLockTarget, needLockStore, needLockLoad, memoryNeedLockDTO, code, nextActionCode, name, stepResource, stepResourceType, stepTargetLocation, stepTargetAngle, stepTargetLogic, replaceParams, appointTarget, scopeCode);
    }
}
