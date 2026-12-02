package com.dao.sysaction;

import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.load.LoadService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component("UnloadGoodsAction")
public class UnloadGoodsAction extends SystemAction{
    @Autowired
    private LoadService loadService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    public UnloadGoodsAction(){
        code = Constant.SYSTEM_ACTION_PREFIX+ UnloadGoodsAction.class.getSimpleName();
        name = "卸下载具货物";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_UNLOADGOODS_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.HARD;

        SystemActionParam loadAngleParam = new SystemActionParam();
        loadAngleParam.setCode(ParamType.TYPE.toString());
        loadAngleParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_ISUSETASKLOAD_DESC);
        loadAngleParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_ISUSETASKLOAD_NAME);
        loadAngleParam.setType(ValueDataType.BOOLEAN);
        systemActionParamList.add(loadAngleParam);
    }

    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        String vehicleUniqueId = vehicleAction.getVehicleUniqueId();
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId());
        List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
        if (!CollectionUtils.isEmpty(actionParameters)){
            for (ActionParameter actionParameter : actionParameters){
                String parameterCode = actionParameter.getCode();
                if (ParamType.TYPE.toString().equals(parameterCode)){
                    String isUseTaskLoad = actionParameter.getValue();
                    if("true".equals(isUseTaskLoad)){
                        VehicleTask vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                        if (vehicleTask != null && !CollectionUtils.isEmpty(vehicleTask.getLoads())){
                            return vehicleAction;
                        }else {
                            return null;
                        }
                    }else {
                        List<Container> containers = vehicleInfo.getContainers();
                        if (!CollectionUtils.isEmpty(containers)){
                            for (Container container : containers){
                                if (!StringUtils.isEmpty(container.getLoadUniqueId())){
                                    return vehicleAction;
                                }
                            }
                            return null;
                        }else {
                            return null;
                        }
                    }
                }
            }
        }
        return null;
    }

    @Override
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public void handler(Integer siteId, VehicleAction vehicleAction) {
        if (vehicleAction == null){
            return;
        }
        vehicleAction.setActionState(ActionState.RUNNING);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String vehicleUniqueId = vehicleAction.getVehicleUniqueId();
        VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleUniqueId);
        List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
        if (vehicleInfo != null){
            List<Load> loadList = new ArrayList<>();
            for (ActionParameter actionParameter : actionParameters){
                String parameterCode = actionParameter.getCode();
                if (ParamType.TYPE.toString().equals(parameterCode)){
                    String value = actionParameter.getValue();
                    if ("true".equals(value)){ //从任务中获取载具
                        VehicleTask vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                        if (vehicleTask != null && !CollectionUtils.isEmpty(vehicleTask.getLoads())){
                            for (String loadCode : vehicleTask.getLoads()){
                                List<Load> loads = siteMemory.getLoadByLoadCode(loadCode);
                                if(!CollectionUtils.isEmpty(loads)){
                                    loadList.addAll(loads);
                                }
                            }
                        }
                    }else { //从小车身上获取载具
                        List<Container> vehicleContainers = vehicleInfo.getContainers();
                        if (!CollectionUtils.isEmpty(vehicleContainers)){
                            List<String> loadUniqueIds = vehicleContainers.stream().map(Container::getLoadUniqueId).collect(Collectors.toList());

                            for (String loadId : loadUniqueIds){
                                Load load = siteMemory.getLoadById(loadId);
                                if(load != null){
                                    loadList.add(load);
                                }
                            }
                        }
                    }
                }
            }
            if (!CollectionUtils.isEmpty(loadList)){
                loadList.forEach(load -> {
                    load.setFullEfficiency(0f);
                });
                loadService.saveLoad(loadList,true,true,true,siteId);
            }
        }
        vehicleAction.setActionState(ActionState.FINISHED);
        commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
        vehicleAction.setFinishTime(System.currentTimeMillis());
    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
