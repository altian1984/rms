package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.load.LoadService;
import com.dao.load.LoadSpecificationRepository;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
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
import org.springframework.util.StringUtils;

import java.util.*;

@Slf4j
@Component("AddLoadAction")
public class AddLoadAction extends SystemAction{
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private LoadService loadService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private LoadSpecificationRepository loadSpecificationRepository;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    @Autowired
    private MatrixMapService mapService;


    public AddLoadAction(){
        code = Constant.SYSTEM_ACTION_PREFIX+AddLoadAction.class.getSimpleName();
        name = "添加随机货架";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.HARD;

//        SystemActionParam addLoadParam = new SystemActionParam();
//        addLoadParam.setCode(ParamType.CODE.toString());
//        addLoadParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADCODE_DESC);
//        addLoadParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADCODE_NAME);
//        addLoadParam.setType(ValueDataType.STRING);
//        systemActionParamList.add(addLoadParam);

        SystemActionParam loadAngleParam = new SystemActionParam();
        loadAngleParam.setCode(ParamType.ANGLE.toString());
        loadAngleParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADANGLE_DESC);
        loadAngleParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADANGLE_NAME);
        loadAngleParam.setType(ValueDataType.STRING);
        loadAngleParam.setIsSupportVariable(true);
        systemActionParamList.add(loadAngleParam);

        SystemActionParam loadSpecificationParam = new SystemActionParam();
        loadSpecificationParam.setCode(ParamType.TYPE.toString());
        loadSpecificationParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_loadSpecification_DESC);
        loadSpecificationParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_loadSpecification_NAME);
        loadSpecificationParam.setType(ValueDataType.SELECT);
        loadSpecificationParam.setIsOptional(false);
        systemActionParamList.add(loadSpecificationParam);

        SystemActionParam loadLocationIdParam = new SystemActionParam();
        loadLocationIdParam.setCode(ParamType.CELL.toString());
        loadLocationIdParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADLOCATION_DESC);
        loadLocationIdParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_LOADLOCATION_NAME);
        loadLocationIdParam.setType(ValueDataType.STRING);
        loadSpecificationParam.setIsSupportVariable(true);
        systemActionParamList.add(loadLocationIdParam);

        SystemActionParam storageTypeParam = new SystemActionParam();
        storageTypeParam.setCode(ParamType.STORE.toString());
        storageTypeParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_STORAGETYPE_DESC);
        storageTypeParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_STORAGETYPE_NAME);
        storageTypeParam.setType(ValueDataType.STRING);
        systemActionParamList.add(storageTypeParam);

//        SystemActionParam addRepeatLoadParam = new SystemActionParam();
//        addRepeatLoadParam.setCode(ParamType.ALL.toString());
//        addRepeatLoadParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_RepeatLoad_DESC);
//        addRepeatLoadParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ADDLOAD_PARAM_RepeatLoad_NAME);
//        addRepeatLoadParam.setType(ValueDataType.BOOL);
//        systemActionParamList.add(addRepeatLoadParam);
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
        try{
            if (vehicleAction != null){
                vehicleAction.setActionState(ActionState.RUNNING);
                //Thread.sleep(500);
                List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
                CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                if (!CollectionUtils.isEmpty(actionParameters)){
                    rmsLogService.debug(siteId, "开始模拟生成货架");
                    VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleAction.getVehicleUniqueId());
                    VehicleTask vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                    //String loadCode = null;
                    String loadSpecificationCode = null;
                    String loadAngle = null;
                    String locationId = null;
                    String storageType = null;
                    //String isAllowRepeat = null;
                    CustomTaskDTO customTaskDTO = vehicleTask.getCustomTaskDTO();
                    Map<String, Object> params = customTaskDTO.getParams();

                    for (ActionParameter actionParameter : actionParameters){
                        String parameterCode = actionParameter.getCode();
//                        if (ParamType.CODE.toString().equals(parameterCode)){
//                            loadCode = actionParameter.getValue();
//                        }
                        if(ParamType.TYPE.toString().equals(parameterCode)){
                            loadSpecificationCode = actionParameter.getValue();
                        }
                        if(ParamType.ANGLE.toString().equals(parameterCode)){
                            loadAngle = actionParameter.getValue();
                            if(loadAngle != null && loadAngle.contains("@")){
                                String angle = loadAngle.split("@")[1];
                                List<String> paramList = (List<String>) params.get(angle);
                                if (!CollectionUtils.isEmpty(paramList)){
                                    Random random = new Random();
                                    loadAngle = paramList.get(random.nextInt(paramList.size()));//随机取一个值
                                }
                            }
                        }
                        if (ParamType.CELL.toString().equals(parameterCode)){
                            locationId = actionParameter.getValue();
                            if(!StringUtils.isEmpty(locationId) && locationId.contains("@")){
                                String location = locationId.split("@")[1];
                                List<String> paramList = (List<String>) params.get(location);
                                if (!CollectionUtils.isEmpty(paramList)){
                                    Random random = new Random();
                                    locationId = paramList.get(random.nextInt(paramList.size()));//随机取一个值
                                }
                            }
                        }
                        if(ParamType.STORE.toString().equals(parameterCode)){
                            storageType = actionParameter.getValue();
                        }

//                    if (ParamType.ALL.toString().equals(parameterCode)){
//                        isAllowRepeat = actionParameter.getValue();
//                    }
                    }
                    Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                    String currentLocationId = vehicleInfo.getCurrentLocationId();
                    if (loadSpecificationCode == null){
                        SysCell sysCell = null;
                        if(currentLocationId != null){
                            sysCell = layout.getSysCellMap().get(currentLocationId);
                        }
                        if (vehicleTask != null){
                            List<Load> loads = siteMemory.getLoadByTask(vehicleTask.getTaskId());
                            for(Load load : loads){
                                load.setLocationId(currentLocationId);
                                if(sysCell != null){
                                    load.setAreaCode(sysCell.getAreaCode());
                                }
                            }
                            loadService.saveLoad(loads,true,true,false,siteId);
                        }
                    }else {
                        LoadSpecification loadSpecification = siteMemory.getLoadSpecification(loadSpecificationCode);
                        if (storageType == null){
                            storageType = ParamType.GROUND.toString();
                        }
                        if (StringUtils.isEmpty(locationId)){
                            locationId = String.valueOf(vehicleInfo.getCurrentLocationId());
                        }
                        rmsLogService.debug(siteId, "模拟生成货架位置[{}]",locationId);
                        String storageUniqueId = Util.createId(siteId, storageType, locationId);
                        SysCell sysCell = null;
                        if(locationId != null){
                            sysCell = layout.getSysCellMap().get(locationId);
                        }
                        List<Load> loadList = new ArrayList<>();
                        Load load = new Load();
                        Map<String, Load> loadMap = siteMemory.getLoadMap();
                        int size = 0;
                        if (!CollectionUtils.isEmpty(loadMap)){
                            size = loadMap.values().size();
                            Collection<Load> loads = loadMap.values();
                            List<Integer> loadCodes = new ArrayList<>();
                            for (Load l : loads) {
                                try {
                                    if (l.getLoadCode().contains("_")){
                                        String[] split = l.getLoadCode().split("_");
                                        loadCodes.add(Integer.parseInt(split[1]));
                                    }
                                }catch (Exception exception){
                                    rmsLogService.error(siteId, "转换loadCode[{}]异常[{}]",l.getLoadCode(),Util.getExceptionInfo(exception));
                                    continue;
                                }
                            }
                            loadCodes.sort((code1, code2) -> code2.compareTo(code1));
                            if (!CollectionUtils.isEmpty(loadCodes)){
                                size = loadCodes.get(0) + 1;
                            }
                        }
                        String loadCode = "L"+ vehicleInfo.getVehicleCode()+"_"+size;
                        String loadUniqueId = Util.createId(siteId,loadSpecification.getLoadTypeCode(),loadCode);
                        load.setId(loadUniqueId);
                        if (loadAngle == null){
                            loadAngle = "90";
                        }
                        load.setAngle(Integer.valueOf(loadAngle));
                        load.setLoadCode(loadCode);
                        load.setLoadSpecificationCode(loadSpecificationCode);
                        load.setSiteId(siteId);
                        load.setStorageUniqueId(storageUniqueId);
                        load.setLocationId(locationId);
                        if(sysCell != null){
                            load.setAreaCode(sysCell.getAreaCode());
                        }
                        VehicleTask task = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                        load.setCreatedByUser(task.getTaskId());
                        load.setUpdatedByUser(task.getTaskId());
                        loadList.add(load);
                        rmsLogService.debug(siteId, "模拟生成货架信息[{}]",Util.GSON.toJson(loadList));
                        loadService.saveLoad(loadList,true,true,false,siteId);
                    }
                }
                vehicleAction.setActionState(ActionState.FINISHED);
                commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
                vehicleAction.setFinishTime(System.currentTimeMillis());
            }
        }catch (Exception exception){
            rmsLogService.debug(siteId, "模拟生成货架出现异常[{}]",Util.getExceptionInfo(exception));
        }

    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
