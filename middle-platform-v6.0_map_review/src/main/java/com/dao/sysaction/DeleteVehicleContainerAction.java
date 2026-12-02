package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.load.ContainerDTO;
import com.dao.load.LoadService;
import com.dao.load.VehicleContainerDTO;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.ReplaceUtil;
import com.dao.util.Util;
import com.google.gson.reflect.TypeToken;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component("DeleteVehicleContainerAction")
public class DeleteVehicleContainerAction extends SystemAction{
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
    private CommonSiteMemoryService commonSiteMemoryService;


    public DeleteVehicleContainerAction(){
        code = Constant.SYSTEM_ACTION_PREFIX+ DeleteVehicleContainerAction.class.getSimpleName();
        name = "删除车辆储位货物";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_DeleteVehicleContainerAction_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.HARD;

        SystemActionParam goodsCountParam = new SystemActionParam();
        goodsCountParam.setCode(ParamType.COUNT.toString());
        goodsCountParam.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_AddVehicleContainerAction_PARAM_goodsCount_DESC);
        goodsCountParam.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_AddVehicleContainerAction_PARAM_goodsCount_NAME);
        goodsCountParam.setType(ValueDataType.SELECTS);
        systemActionParamList.add(goodsCountParam);
    }

    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
        if(vehicleTask != null){
            List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
            for(ActionParameter actionParameter : actionParameters){
                String value = actionParameter.getValue();
                if(value != null && value.startsWith("@")){
                    List<String> results = ReplaceUtil.getActionCodes(null,vehicleTask.getRequestParams(), vehicleTask.getActualTarget(), value);
                    if(!CollectionUtils.isEmpty(results)){
                        actionParameter.setValue(Util.GSON.toJson(results));
                    }
                }
            }
        }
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
                List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
                CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                if (!CollectionUtils.isEmpty(actionParameters)){
                    rmsLogService.debug(siteId, "开始删除货物到车辆储位中");
                    VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleAction.getVehicleUniqueId());
                    ActionParameter actionParameter = actionParameters.get(0);
                    String value = actionParameter.getValue();
                    List<String> result = null;
                    if(value != null){
                        String regex = "\\[(.*)]";
                        if(value.matches(regex)){
                            Type type = new TypeToken<List<String>>(){}.getType();
                            result = Util.GSON.fromJson(value,type);
                        }else{
                            result = Arrays.asList(value.split(","));
                        }
                    }
                    if(!CollectionUtils.isEmpty(result)){
                        VehicleContainerDTO vehicleContainerDTO = new VehicleContainerDTO();
                        vehicleContainerDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                        vehicleContainerDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                        vehicleContainerDTO.setSiteId(siteId);
                        List<ContainerDTO> containerList = new ArrayList<>();
                        for (String goodsCount : result){
                            if (goodsCount.matches("\\d+")) {
                                Integer count = Integer.valueOf(goodsCount);
                                ContainerDTO Container = new ContainerDTO();
                                Container.setIndex(count);
                                Container.setLoadCode(null);
                                Container.setLoadUniqueId(null); //加#virtual判断货物是否在我们系统
                                containerList.add(Container);

                            }else {
                                rmsLogService.debug(siteId, "删除储位货物的系统动作的参数[数量]不是数字");
                            }
                        }
                        vehicleContainerDTO.setContainerDTOS(containerList);
                        loadService.setVehicleContainers(vehicleContainerDTO);
                        rmsLogService.debug(siteId, "小车[{}]删除储位货物[{}]，储位信息[{}]", vehicleInfo.getId(),Util.GSON.toJson(vehicleContainerDTO), Util.GSON.toJson(vehicleInfo.getContainers()));
                    }
                }
                vehicleAction.setActionState(ActionState.FINISHED);
                commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
                vehicleAction.setFinishTime(System.currentTimeMillis());
            }
        }catch (Exception exception){
            rmsLogService.debug(siteId, "小车删除储位货物出现异常[{}]",Util.getExceptionInfo(exception));
        }

    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
