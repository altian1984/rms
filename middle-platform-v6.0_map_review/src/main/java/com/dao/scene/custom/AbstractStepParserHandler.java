package com.dao.scene.custom;

import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.program.NashornService;
import com.dao.scene.custom.dto.CustomTaskParserParam;
import com.dao.scene.custom.entity.*;
import com.dao.task.TaskBuildService;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.entity.TaskLimiter;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.traffic.PathActionTask;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import javax.script.SimpleBindings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component(Constant.VEHICLE_STEP_TASK+Constant.PARSER)
public class AbstractStepParserHandler extends AbstractStepTaskHandler{

    @Autowired
    private NashornService nashornService;

    @Autowired
    private TaskBuildService taskBuildService;

    @Override
    public Boolean prepare(VehicleTaskPrepare vehicleTaskPrepare, VehicleTask vehicleTask, VehicleInfo vehicleInfo, Map<String, Object> actualTarget, CustomAction customAction, Map<String, CustomAction> customPreActions, List<TaskLimiter> taskLimiters, CommonSiteMemory commonSiteMemory, String paramKey, String actionCode, MemoryNeedLockDTO memoryNeedLockDTO, List<CustomLoadParam> vehicleContainers, SysCell currentCell, String mapScopeCode, String nextActionCode, int index) {
        return true;
    }

    public static void main(String[] args) throws Exception {
        String js = "var a = 1;nochange.nextCellId = a";
        VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
        NashornService nashornService = new NashornService();
        nashornService.bindings.put("nochange",vehicleNoChangeDTO);
        nashornService.runScript(js);
        System.out.println(vehicleNoChangeDTO);
    }

    @Override
    public PathActionTask execute(VehicleInfo vehicleInfo, VehicleType vehicleType, Integer currentTaskStep, String paramKey, String actionCode, Map<String, CustomAction> customActions, Map<String, CustomWaitAction> customWaits, Map<String, Object> appointTargetMap, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, CustomTask customTask) {
        String actionName = null;
        long trafficPriority = 0;
        CustomAction customAction = null;
        CustomWaitAction customWaitAction = null;
        String parser = null;
        if(customActions != null && customActions.containsKey(actionCode)){
            customAction = customActions.get(actionCode);
            actionName = customAction.getActionName();
            parser = customAction.getParser();
            trafficPriority = customAction.getTrafficPriority();
        }else if(customWaits != null && customWaits.containsKey(actionCode)){
            customWaitAction = customWaits.get(actionCode);
            actionName = customWaitAction.getActionName();
            parser = customWaitAction.getParser();
            trafficPriority = customWaitAction.getTrafficPriority();
        }
        PathActionTask actualPathAction = createStepTask(vehicleTask,vehicleInfo.getVehicleModel(),vehicleInfo.getVehicleType(),vehicleInfo.getCurrentMapId(),currentTaskStep,paramKey,trafficPriority);
        actualPathAction.setCustomCode(actionCode);
        actualPathAction.setCustomName(actionName);
        VehicleNoChangeDTO vehicleNoChangeDTO = commonSiteMemory.getFormVehicleNextCellNoChange(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(vehicleInfo.getSiteId());
        SimpleBindings simpleBindings = buildSimpleBindings(vehicleInfo,vehicleModel,commonSiteMemory,actualPathAction,vehicleNoChangeDTO,vehicleTask.getRequestParams(),appointTargetMap,layout);
        try {
            nashornService.runScript(parser,simpleBindings);
            rmsLogService.debug(1,"");
        }catch (Exception e){
            rmsLogService.error(vehicleInfo.getSiteId(),"任务[{}]js出现异常:{}!",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
        }
        return actualPathAction;
    }


    public SimpleBindings buildSimpleBindings(VehicleInfo vehicleInfo, VehicleModel vehicleModel, CommonSiteMemory commonSiteMemory,
                                              PathActionTask pathActionTask, VehicleNoChangeDTO vehicleNoChangeDTO,
                                              Map<String,Object> requestParams, Map<String,Object> actualParams, Layout layout){
        SimpleBindings simpleBindings = new SimpleBindings();
        simpleBindings.put(CustomTaskParserParam.vehicle,vehicleInfo);
        simpleBindings.put(CustomTaskParserParam.loads,commonSiteMemory.getAllLoads());
        simpleBindings.put(CustomTaskParserParam.storages,commonSiteMemory.getStorageMap().values());
        simpleBindings.put(CustomTaskParserParam.memory,commonSiteMemory);
        simpleBindings.put(CustomTaskParserParam.locationLockApi,targetLocationLockService);
        simpleBindings.put(CustomTaskParserParam.storageLockApi,storageLockService);
        simpleBindings.put(CustomTaskParserParam.commonLockApi,commonSiteMemoryService);
        simpleBindings.put(CustomTaskParserParam.pathAction,pathActionTask);
        simpleBindings.put(CustomTaskParserParam.nochange,vehicleNoChangeDTO);
        simpleBindings.put(CustomTaskParserParam.pathApi,pathService);
        simpleBindings.put(CustomTaskParserParam.mapApi,matrixMapService);
        simpleBindings.put(CustomTaskParserParam.requestParams,requestParams);
        simpleBindings.put(CustomTaskParserParam.taskParams,actualParams);
        simpleBindings.put(CustomTaskParserParam.layout,layout);
        simpleBindings.put(CustomTaskParserParam.vehicleModel,vehicleModel);
        simpleBindings.put("rmsLog",rmsLogService);
        simpleBindings.put("gson", Util.GSON);
        simpleBindings.put("stepLoad", new CustomLoadParam());
        simpleBindings.put("stepLoads", new ArrayList<CustomLoadParam>());
        return simpleBindings;
    }
}
