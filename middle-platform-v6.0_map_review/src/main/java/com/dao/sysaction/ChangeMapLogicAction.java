package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficLockService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.ReplaceUtil;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.adapter.SimulatorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component("ChangeMapLogicAction")
public class ChangeMapLogicAction extends SystemAction {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @LazyInjectOnce
    private TrafficLockService trafficLockService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    public ChangeMapLogicAction() {
        //到点位切换地图logic
        code = Constant.SYSTEM_ACTION_PREFIX + ChangeMapLogicAction.class.getSimpleName();
        name = "自定义任务事件";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_CHANGE_MAP_LOGIC_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = true;
        blockingType = BlockingType.HARD;

        SystemActionParam logic = new SystemActionParam();
        logic.setCode("LOGIC");
        logic.setDesc("逻辑区");
        logic.setName("逻辑区");
        logic.setType(ValueDataType.STRING);
        logic.setIsSupportVariable(true);
        systemActionParamList.add(logic);

        SystemActionParam blockingType = new SystemActionParam();
        blockingType.setCode(ParamType.OBJECT_TYPE.toString());
        blockingType.setDesc(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_BLOCKTYPE_DESC);
        blockingType.setName(MessageConstant.PLATFORM_SYSTEM_ACTION_NOTIFY_PARAM_BLOCKTYPE_NAME);
        blockingType.setType(ValueDataType.SELECT);
        List<BlockingType> blockingTypes = Arrays.asList(BlockingType.values());
        Map<String, String> options = new HashMap<>();
        for (BlockingType type : blockingTypes) {
            options.put(type.toString(), type.toString());
        }
        blockingType.setOptions(options);
        systemActionParamList.add(blockingType);
    }


    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction,
                                         CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        if (orderNode != null && vehicleAction != null) {
            vehicleAction.setVehicleUniqueId(orderNode.getVehicleUniqueId());
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(orderNode.getTaskId());
            List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
            if (!CollectionUtils.isEmpty(actionParameters)) {
                for (ActionParameter actionParameter : actionParameters) {
                    String value = actionParameter.getValue();
                    if (value != null && value.startsWith("@")) {
                        List<String> result = ReplaceUtil.getActionCodes(null,
                                vehicleTask.getRequestParams(), vehicleTask.getActualTarget(), value);
                        if (!CollectionUtils.isEmpty(result)) {
                            actionParameter.setValue(result.get(0));
                        }
                    }
                    String blockValue = actionParameter.getValue();
                    for (BlockingType blockType : Arrays.asList(BlockingType.values())) {
                        if (blockType.toString().equals(blockValue)) {
                            vehicleAction.setBlockingType(blockType);
                            break;
                        }
                    }
                }
            }
            return vehicleAction;
        }
        return null;
    }

    @Override
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction,
                                         CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public void handler(Integer siteId, VehicleAction vehicleAction) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        ActionParameter actionParameter = vehicleAction.getActionParameters().get(0);
        String areaCode = actionParameter.getValue();
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleAction.getVehicleUniqueId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleAction.getVehicleUniqueId());
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if (vehicleModel != null && layout != null && areaCode != null) {
            SysCell sysCell = layout.getSysCellMap().get(vehicleInfo.getCurrentLocationId());
            if (sysCell != null) {
                for(String arriveMapId : sysCell.getCellMap().keySet()){
                    Cell cell = sysCell.getCellMap().get(arriveMapId);
                    if(areaCode.equals(cell.getAreaCode())){
                        SimulatorService simulatorService = adapterVehicleService.getSimulatorService(vehicleModel.getAdapterType(vehicle));
                        if (simulatorService != null) {
                            simulatorService.setVehicleMapId(siteId, arriveMapId, vehicleModel.getCode(), vehicleInfo.getVehicleCode());
                        }
                        vehicleInfo.setCurrentMapId(arriveMapId);
                        vehicleInfo.setAreaCode(areaCode);
                        boolean loginStatus = trafficLockService.vehicleLogin(vehicleInfo, vehicleModel);
                        if (!loginStatus) {
                            rmsLogService.error(siteId, "小车[{}]到达logic[{}],切换锁格失败", vehicleInfo.getVehicleCode(), arriveMapId);
                        }
                        break;
                    }
                }
            }
        }
        vehicleAction.setActionState(ActionState.FINISHED);
        commonSiteMemoryService.deleteSystemAction(vehicleAction, commonSiteMemory);
        vehicleAction.setFinishTime(System.currentTimeMillis());
    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
