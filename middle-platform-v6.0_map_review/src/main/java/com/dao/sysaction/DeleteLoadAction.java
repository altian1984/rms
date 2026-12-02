package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.load.LoadService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component("DeleteLoadAction")
public class DeleteLoadAction extends SystemAction{

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private LoadService loadService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    public DeleteLoadAction(){
        code = Constant.SYSTEM_ACTION_PREFIX+DeleteLoadAction.class.getSimpleName();
        name = "删除货架";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_DELETELOAD_DESC;//国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.HARD;

//        SystemActionParam addLoadParam = new SystemActionParam();
//        addLoadParam.setCode(ParamType.CODE.toString());
//        addLoadParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADCODE_DESC);
//        addLoadParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADCODE_NAME);
//        addLoadParam.setType(ValueDataType.STRING);
//        systemActionParamList.add(addLoadParam);

//        SystemActionParam loadAngleParam = new SystemActionParam();
//        loadAngleParam.setCode(ParamType.ANGLE.toString());
//        loadAngleParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADANGLE_DESC);
//        loadAngleParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADANGLE_NAME);
//        loadAngleParam.setType(ValueDataType.STRING);
//        systemActionParamList.add(addLoadParam);

//        SystemActionParam loadSpecificationParam = new SystemActionParam();
//        loadSpecificationParam.setCode(ParamType.TYPE.toString());
//        loadSpecificationParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_loadSpecification_DESC);
//        loadSpecificationParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_loadSpecification_NAME);
//        loadSpecificationParam.setType(ValueDataType.STRING);
//        systemActionParamList.add(loadSpecificationParam);

        SystemActionParam loadLocationIdParam = new SystemActionParam();
        loadLocationIdParam.setCode(ParamType.CELL.toString());
        loadLocationIdParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADLOCATION_DESC);
        loadLocationIdParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADLOCATION_NAME);
        loadLocationIdParam.setType(ValueDataType.STRING);
        loadLocationIdParam.setIsSupportVariable(true);
        systemActionParamList.add(loadLocationIdParam);
    }


    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public void handler(Integer siteId, VehicleAction vehicleAction) {
        if (vehicleAction != null) {
            try {
                vehicleAction.setActionState(ActionState.RUNNING);
                if(vehicleAction.getStartTime() == 0){
                    vehicleAction.setStartTime(System.currentTimeMillis());
                }
                if(System.currentTimeMillis()-vehicleAction.getStartTime() <= 500){
                    return;
                }
                CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleAction.getVehicleUniqueId());
                VehicleTask executeTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
                if (!CollectionUtils.isEmpty(actionParameters)) {
                    String locationId = null;
                    for (ActionParameter actionParameter : actionParameters) {
                        String parameterCode = actionParameter.getCode();
                        if (ParamType.CELL.toString().equals(parameterCode)) {
                            locationId = actionParameter.getValue();
                            if(locationId != null && locationId.contains("@")){
                                CustomTaskDTO customTaskDTO = executeTask.getCustomTaskDTO();
                                Map<String, Object> params = customTaskDTO.getParams();
                                String location = locationId.split("@")[1];
                                List<String> paramList = (List<String>) params.get(location);
                                if (!CollectionUtils.isEmpty(paramList)){
                                    Random random = new Random();
                                    locationId = paramList.get(random.nextInt(paramList.size()));//随机取一个值
                                }
                            }
                        }
                    }
                    List<Load> loadList = new ArrayList<>();
                    if (locationId == null){ //没有填值从任务获取载具
//                        if (executeTask != null && !CollectionUtils.isEmpty(executeTask.getLoads())){
//                            List<String> loadCodes = executeTask.getLoads(); //载具code
//                            for (String loadCode : loadCodes){
//                                List<Load> taskLoads = siteMemory.getLoadByLoadCode(loadCode);
//                                if(!CollectionUtils.isEmpty(taskLoads)){
//                                    loadList.addAll(taskLoads);
//                                }
//                            }
//                        }
                        //从当前点位获取载具
                        String currentLocationId = vehicleInfo.getCurrentLocationId();
                        Map<String, Load> loadMap = siteMemory.getLoadMap();
                        if (!CollectionUtils.isEmpty(loadMap)){
                            List<Load> loads = loadMap.values().stream().filter(load -> currentLocationId.equals(load.getLocationId())).collect(Collectors.toList());
                            loadList.addAll(loads);
                        }
                    }else {
                        Map<String, Load> loadMap = siteMemory.getLoadMap();
                        String finalLocationId = locationId;
                        loadList = loadMap.values().stream().filter(load -> finalLocationId.equals(load.getLocationId())).collect(Collectors.toList());
                    }
                    rmsLogService.info(siteId,"系统动作删除货架列表[{}]",Util.GSON.toJson(loadList));
                    if (!CollectionUtils.isEmpty(loadList)) {
                        List<String> loadUniqueIdList = loadList.stream().map(Load::getId).collect(Collectors.toList());
                        rmsLogService.info(siteId,"系统动作准备删除货架[{}],任务id[{}],小车[{}]",Util.GSON.toJson(loadUniqueIdList),executeTask.getTaskId(),vehicleAction.getVehicleUniqueId());
                        loadService.deleteLoad(loadUniqueIdList, siteId);
                    }
                }
                vehicleAction.setActionState(ActionState.FINISHED);
                commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
                vehicleAction.setFinishTime(System.currentTimeMillis());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
