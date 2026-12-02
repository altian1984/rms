package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.CustomWaitAction;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleWaitTask;
import com.dao.tasklog.TaskLogService;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficLockService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.dao.vehicle.service.VehicleStatusService;
import com.dao.webhook.eventhanlder.RMSEventBus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component("ExecuteWaitAction")
public class ExecuteWaitAction extends SystemAction{
    private RMSLogService rmsLogService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private RMSEventBus rmsEventBus;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private TrafficLockService trafficLockService;

    @Autowired
    private TaskLogService taskLogService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public ExecuteWaitAction(){
        //小车进入wait状态，下一步是wait节点顺便一起计算路径
        code = Constant.SYSTEM_ACTION_PREFIX+ ExecuteWaitAction.class.getSimpleName();
        name = "小车待命";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_WAIT_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.HARD;
    }


    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        vehicleAction.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
        vehicleAction.setVehicleModel(pathActionTask.getVehicleModel());
        vehicleAction.setVehicleType(pathActionTask.getVehicleType());
        return vehicleAction;
    }

    @Override
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public void handler(Integer siteId, VehicleAction vehicleAction) {
        if (vehicleAction != null && !ActionState.FINISHED.equals(vehicleAction.getActionState())){
            String vehicleUniqueId = vehicleAction.getVehicleUniqueId();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
            VehicleModel model = commonSiteMemory.getVehicleModel(vehicleAction.getVehicleModel());
            Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
            if(vehicleInfo != null && model != null && vehicle != null){
                try {
                    VehicleWaitTask vehicleWaitTask = null;
                    PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskMap().get(vehicleUniqueId);
                    if(pathActionTask != null){
                        Integer nextStep = pathActionTask.getStep()+1;
                        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(pathActionTask.getTaskId());
                        Map<String, CustomWaitAction> customWaits = customTask.getCustomWaits();
                        List<String> actionCodes = customTask.getActionCodes();
                        if(nextStep < actionCodes.size()){
                            String nextActionCode = actionCodes.get(nextStep);
                            if(customWaits != null && customWaits.get(nextActionCode) != null){
                                CustomWaitAction customWaitAction = customWaits.get(nextActionCode);
                                vehicleWaitTask = customWaitAction.getVehicleWaitTask();
                                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
                                if(vehicleTask != null && vehicleTask.getVehicleStepTasks() != null && vehicleTask.getVehicleStepTasks().get(nextStep) != null && vehicleTask.getVehicleStepTasks().get(nextStep).get(nextActionCode) != null){
                                    vehicleTask.setCurrentStepId(nextStep);
                                    vehicleTask.setCurrentActionCode(nextActionCode);
                                }
                            }
                        }
                    }


                    VehicleStatusService vehicleStatusService = (VehicleStatusService) SpringUtil.getBean(Constant.VEHICLE_STATUS+model.getAdapterType(vehicle));
                    if(vehicleStatusService == null){
                        vehicleStatusService = (VehicleStatusService) SpringUtil.getBean(Constant.ADAPTER_ABUTMENT+model.getAdapterType(vehicle));
                    }
                    if(vehicleStatusService == null){
                        vehicleStatusService = (VehicleStatusService) SpringUtil.getBean(Constant.VEHICLE_STATUS+Constant.NORMAL);
                    }
                    if(vehicleStatusService != null){
                        vehicleStatusService.goIntoVehicleStatusStandBy(siteId,vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel(),vehicleWaitTask);
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"小车[{}]待命异常:{}",vehicleUniqueId,Util.getExceptionInfo(e));
                }
            }
            vehicleAction.setActionState(ActionState.FINISHED);
            rmsLogService.debug(siteId, "小车[{}]完成系统动作[{}]",vehicleUniqueId,vehicleAction.getActionType());
            commonSiteMemoryService.deleteSystemAction(vehicleAction, commonSiteMemory);
            vehicleAction.setFinishTime(System.currentTimeMillis());
        }
    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }

}
