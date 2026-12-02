package com.dao.vehicle.adapter.impl;

import com.dao.entity.vehicle.ActionProgress;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.vehicle.repository.VehicleInfoRepository;
import com.google.gson.reflect.TypeToken;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.common.log.RMSLogService;
import com.dao.dto.adapter.vehicle.AdapterResponseDTO;
import com.dao.dto.base.ResultDTO;
import com.dao.dto.base.vda5050.*;
import com.dao.dto.msg.VehicleStatusDTO;
import com.dao.dto.task.vda5050.VehicleOrder;
import com.dao.entity.action.ActionModel;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.ParamType;
import com.dao.entity.adapter.AdapterType;
import com.dao.entity.charger.Charger;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.load.Load;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.scene.charger.VehicleChargeService;
import com.dao.scene.custom.entity.CustomLoadParam;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.task.entity.VehicleTask;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficLockService;
import com.dao.util.*;
import com.dao.vehicle.VehicleInterface;
import com.dao.vehicle.adapter.AdapterInfoInter;
import com.dao.vehicle.adapter.AdapterTaskBuildInter;
import com.dao.vehicle.adapter.SimulatorService;
import com.dao.vehicle.dto.VehicleFindDTO;
import com.dao.vehicle.repository.VehicleModelRepository;
import com.dao.vehicle.repository.VehicleTypeRepository;
import com.dao.vehicle.service.AbstractService;
import com.dao.vehicle.service.AbstractServiceImpl;
import com.dao.vehicle.service.VehicleStatusService;
import com.dao.vehicle.service.VehicleStatusServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.lang.reflect.Type;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class AdapterCommonService extends VehicleStatusServiceImpl implements AdapterTaskBuildInter, SimulatorService,
        VehicleStatusService, AdapterInfoInter, VehicleChargeService, VehicleInterface {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    protected FormTemplateService formTemplateService;

    @Autowired
    private TrafficLockService trafficLockService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private VehicleModelRepository vehicleModelRepository;

    @Autowired
    private VehicleTypeRepository vehicleTypeRepository;

    @Autowired
    private VehicleInfoRepository vehicleInfoRepository;

    @Override
    public void initAdapter() {

    }

    @Override
    public AdapterType registeredAdapter() {
        return null;
    }

    @Override
    public VehicleAction getActionByActionId(VehicleAction action, VehicleModel vehicleModel) {
        if (vehicleModel == null || action == null) {
            if(action != null){
                action.setAdapterType(com.dao.dto.base.vda5050.AdapterType.VEHICLE);
            }
            return action;
        }
        //VehicleModel model = null;
        //model = GlobalMemory.vehicleModelMap.get(vehicleModel.getCode());
        //if (model == null) {
        //    model = vehicleModel;
        //}

        VehicleAction vehicleAction;
        if (action.getActionId() == null) {
            String actionType = action.getActionType();
            List<VehicleAction> actions = vehicleModel.getActionTemplate().getActionModels().values().stream()
                    .filter(actionModel -> !actionModel.isDisable() && actionModel.getVehicleAction() != null && actionType.equals(actionModel.getVehicleAction().getActionType()))
                    .map(ActionModel::getVehicleAction).collect(Collectors.toList());
            if (CollectionUtils.isEmpty(actions)) {
                action.setActionId(actionType);
                action.setAdapterType(com.dao.dto.base.vda5050.AdapterType.VEHICLE);
                return action;
            }
            vehicleAction = actions.get(0);
        } else {
            String actionId = action.getActionId();
            vehicleAction = vehicleModel.getActionTemplate().getActionModels().values().stream()
                    .filter(actionModel -> !actionModel.isDisable() && actionModel.getVehicleAction() != null && actionId.equals(actionModel.getVehicleAction().getActionId()))
                    .map(ActionModel::getVehicleAction).findFirst().orElse(null);
        }

        if (vehicleAction != null) {
            String clone = Util.GSON.toJson(vehicleAction);
            VehicleAction cloneAction = Util.GSON.fromJson(clone, VehicleAction.class);
            if(!CollectionUtils.isEmpty(action.getActionParameters())){
                List<ActionParameter> needAddParameters = new ArrayList<>();
                if(!CollectionUtils.isEmpty(cloneAction.getActionParameters())){
                    //vehicleAction的参数是车辆规格中的，action的参数是地图编程或自定义任务里面的，后续车辆规格有改动时，参数可能会有变动，需要做merge
                    for(ActionParameter actionParameter : action.getActionParameters()){
                        boolean flag = false;
                        for(ActionParameter parameter : cloneAction.getActionParameters()){
                            if(actionParameter.getKey().equals(parameter.getKey()) || actionParameter.getCode().equals(parameter.getCode())){
                                flag = true;
                                parameter.setValue(actionParameter.getValue());
                                break;
                            }
                        }
                        if(!flag){
                            needAddParameters.add(actionParameter);
                        }
                    }
                }else{
                    needAddParameters.addAll(action.getActionParameters());
                }
                if(!CollectionUtils.isEmpty(needAddParameters)){
                    if(cloneAction.getActionParameters() == null){
                        cloneAction.setActionParameters(needAddParameters);
                    }else{
                        cloneAction.getActionParameters().addAll(needAddParameters);
                    }
                }
            }
            action = cloneAction;
        }
        if (action.getActionId() == null) {
            action.setActionId(action.getActionType());
        }
        action.setAdapterType(com.dao.dto.base.vda5050.AdapterType.VEHICLE);
        return action;
    }


    @Override
    public List<VehicleAction> buildOrderNode(PathActionTask pathActionTask, OrderNode lastOrderNode, OrderNode orderNode,
                                              VehicleModel vehicleModel, VehicleAction action,
                                              Map<String, Object> params, CommonSiteMemory commonSiteMemory) {
        List<VehicleAction> actions = new ArrayList<>();
        if (orderNode != null && action != null) {
            String paramKey = pathActionTask.getParamKey();
            VehicleAction vehicleAction = getActionByActionId(action,vehicleModel);
            switch (vehicleAction.getActionType()) {
                case "Charge":
                    String resource = String.valueOf(params.get(Constant.stepTargetResource + "-" + paramKey));
                    Layout layout = matrixMapService.getCachedActiveMapBySiteId(pathActionTask.getSiteId());
                    MapCharger mapCharger = MatrixMapUtil.getMapCharger(layout, resource);
                    if (mapCharger != null) {
                        List<ChargerCell> chargerCells = mapCharger.getChargingCells().stream()
                                .filter(chargerCell -> orderNode.getNodePosition().getLocationId().equals(chargerCell.getLocationId())).collect(Collectors.toList());
                        if (!CollectionUtils.isEmpty(chargerCells)) {
                            ChargerCell chargerCell = chargerCells.get(0);
                            Integer chargerAngle = chargerCell.getAngle();
                            Integer targetAngle = chargerAngle + 180;
                            if (targetAngle >= 360) {
                                targetAngle = targetAngle - 360;
                            }
                            if (orderNode.getAngle() != null && !orderNode.getAngle().equals(targetAngle)) {

                                ActionParameter actionParameter = new ActionParameter(ParamType.ANGLE.toString(), String.valueOf(targetAngle));
                                VehicleAction turnAction = new VehicleAction();
                                turnAction.setActionType(ActionType.Turn.toString());
                                turnAction = getActionByActionId(turnAction, vehicleModel);
                                turnAction.setActionParameters(Arrays.asList(actionParameter));
                                orderNode.setTargetAngle(targetAngle);
                                orderNode.setAngle(targetAngle);
                                actions.add(turnAction);
                            }
                        }
                    }
                    vehicleAction.setActionId("I0");
                    Map<String, String> others = vehicleAction.getOtherInfo();
                    if (others == null) {
                        others = new HashMap<>();
                    }
                    if (mapCharger != null) {
                        List<Charger> chargers = GlobalMemory.chargerMap.values().stream()
                                .filter(item -> resource.equals(item.getMapChargerCode())).collect(Collectors.toList());
                        if (!CollectionUtils.isEmpty(chargers)) {
                            others.put("chargerId", chargers.get(0).getChargerId());
                        }
                        List<ChargerCell> chargerCells = mapCharger.getChargingCells().stream()
                                .filter(item -> item.getLocationId().equals(orderNode.getNodePosition().getLocationId())
                                        && item.getChargerLocationId() != null).collect(Collectors.toList());
                        if (!CollectionUtils.isEmpty(chargerCells)) {
                            SysCell sysCell = layout.getSysCellMap().get(String.valueOf(chargerCells.get(0).getChargerLocationId()));
                            MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel, sysCell);
                            Cell cell = sysCell.getCellMap().get(matrixMap.getId());
                            if (cell != null) {
                                others.put("chargerCellId", cell.getNaviId());
                            }
                        }
                    }
                    vehicleAction.setOtherInfo(others);
                    break;
                case "Fetch":

                    String loadUniqueId = null;
                    String fromStorageId = null;
                    Object o = params.get(Constant.stepLoad + "-" + paramKey);
                    if (o != null) {
                        if (o instanceof List<?>) {
                            for (Object load : (List<?>) o) {
                                if (load instanceof CustomLoadParam) {
                                    CustomLoadParam fetchLoad = (CustomLoadParam) load;
                                    if (!CollectionUtils.isEmpty(fetchLoad.getTo_vehicle_storages())) {
                                        loadUniqueId = fetchLoad.getLoadId();
                                        if(!CollectionUtils.isEmpty(fetchLoad.getFrom_storages())){
                                            fromStorageId = fetchLoad.getFrom_storages().get(0);
                                        }
                                        break;
                                    }
                                }
                            }
                        }
                    }

                    if (loadUniqueId != null) {
                        Load load = commonSiteMemory.getLoadById(loadUniqueId);
                        if(load != null){
                            if(vehicleAction.getActionParameters() != null){
                                String storageCode = null;
                                if(fromStorageId != null){
                                    Storage storage = commonSiteMemory.getStorageById(fromStorageId);
                                    if(storage != null){
                                        storageCode = storage.getScanCode();
                                        if(storageCode == null){
                                            storageCode = storage.getCode();
                                        }
                                    }else{
                                        if(fromStorageId.contains(ParamType.GROUND.toString())){
                                            storageCode = fromStorageId.substring(fromStorageId.lastIndexOf(ParamType.GROUND.toString()) + ParamType.GROUND.toString().length() + 1);
                                        }else{
                                            //看下是否是站点
                                            Object stationCode = params.get(Constant.stepTargetResource + "-" + paramKey);
                                            if (stationCode != null) {
                                                Layout l = matrixMapService.getCachedActiveMapBySiteId(pathActionTask.getSiteId());
                                                Station   station   = MatrixMapUtil.getStationByStationCode(l, stationCode.toString());
                                                if (station != null) {
                                                    storageCode = station.getCode();
                                                }
                                            }
                                        }
                                    }
                                }
                                for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
                                    if(ParamType.LOAD.toString().equals(actionParameter.getKey()) || ParamType.LOAD.toString().equals(actionParameter.getCode())){
                                        actionParameter.setValue(load.getLoadCode());
                                        actionParameter.setUniqueId(loadUniqueId);
                                    }
                                    if(ParamType.STORE.toString().equals(actionParameter.getKey()) || ParamType.STORE.toString().equals(actionParameter.getCode())){
                                        if(storageCode != null){
                                            actionParameter.setValue(storageCode);
                                            actionParameter.setUniqueId(fromStorageId);
                                        }
                                    }
                                }
                            }
                        }
                    }
                    break;
                case "LoadTurn":
                    String rotateAngle = null;
                    String regex = "-?\\d+(\\.\\d+)?";
                    if (!CollectionUtils.isEmpty(vehicleAction.getActionParameters())) {
                        for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
                            if(ParamType.ANGLE.toString().equals(actionParameter.getKey()) || ParamType.ANGLE.toString().equals(actionParameter.getCode())){
                                String turnValue = actionParameter.getValue();
                                if (turnValue.matches(regex)) {
                                    rotateAngle = turnValue;
                                } else if (turnValue.startsWith("@")) {
                                    VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(orderNode.getTaskId());
                                    List<String> values = ReplaceUtil.getActionCodes(null,vehicleTask.getRequestParams(), params,turnValue);
                                    if (!CollectionUtils.isEmpty(values)) {
                                        for (String turnAngle : values) {
                                            if (turnAngle != null && turnAngle.matches(regex)) {
                                                rotateAngle = turnAngle;
                                                break;
                                            }
                                        }
                                    }
                                }
                                if(rotateAngle != null){
                                    actionParameter.setValue(String.valueOf(Double.valueOf(rotateAngle).intValue()));
                                }
                                break;
                            }
                        }

                    }
                    break;
                case "Turn":
                    Integer targetAngle = orderNode.getTargetAngle();
                    if (!CollectionUtils.isEmpty(vehicleAction.getActionParameters())) {
                        for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
                            if(ParamType.ANGLE.toString().equals(actionParameter.getKey()) || ParamType.ANGLE.toString().equals(actionParameter.getCode())){
                                String turnValue = actionParameter.getValue();
                                if (turnValue.chars().allMatch(Character::isDigit)) {
                                    targetAngle = Integer.parseInt(turnValue);
                                } else if (turnValue.startsWith("@")) {
                                    List<String> values = ReplaceUtil.getParamValue(turnValue, params);
                                    if (!CollectionUtils.isEmpty(values)) {
                                        for (String turnAngle : values) {
                                            if (turnAngle != null && turnAngle.chars().allMatch(Character::isDigit)) {
                                                targetAngle = Integer.parseInt(turnAngle);
                                                break;
                                            }
                                        }
                                    }
                                }
                                actionParameter.setValue(String.valueOf(targetAngle));
                                break;
                            }
                        }

                    }
                    break;
                case "Put":
                    String storageId = null;
                    Object object          = params.get(Constant.stepLoad + "-" + paramKey);
                    if (object instanceof List<?>) {
                        for (Object load : (List<?>) object) {
                            if (load instanceof CustomLoadParam) {
                                CustomLoadParam putLoad = (CustomLoadParam) load;
                                if (!CollectionUtils.isEmpty(putLoad.getTo_storages())) {
                                    storageId = putLoad.getTo_storages().get(0);
                                    break;
                                }
                            }
                        }
                    }
                    if (storageId != null) {
                        String storageCode = null;
                        Storage storage = commonSiteMemory.getStorageById(storageId);
                        if(storage != null){
                            storageCode = storage.getScanCode();
                            if(storageCode == null){
                                storageCode = storage.getCode();
                            }
                        }else{
                            if(storageId.contains(ParamType.GROUND.toString())){
                                storageCode = storageId.substring(storageId.lastIndexOf(ParamType.GROUND.toString()) + ParamType.GROUND.toString().length() + 1);
                            }else{
                                //看下是否是站点
                                Object stationCode = params.get(Constant.stepTargetResource + "-" + paramKey);
                                if (stationCode != null) {
                                    Layout l = matrixMapService.getCachedActiveMapBySiteId(pathActionTask.getSiteId());
                                    Station   station   = MatrixMapUtil.getStationByStationCode(l, stationCode.toString());
                                    if (station != null) {
                                        storageCode = station.getCode();
                                    }
                                }
                            }
                        }
                        if(storageCode != null){
                            if(vehicleAction.getActionParameters() != null){
                                for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
                                    if(ParamType.STORE.toString().equals(actionParameter.getKey()) || ParamType.STORE.toString().equals(actionParameter.getCode())){
                                        actionParameter.setValue(storageCode);
                                        actionParameter.setUniqueId(storageId);
                                        break;
                                    }
                                }
                            }
                        }
                    }
                    break;
            }
            vehicleAction.setVehicleType(action.getVehicleType());
            vehicleAction.setVehicleModel(action.getVehicleModel());
            actions.add(vehicleAction);
        }
        return actions;
    }

    @Override
    public VehicleAction buildOrderEdge(PathActionTask pathActionTask, OrderNode lastOrderNode, OrderEdge lastOrderEdge, OrderNode orderNode, OrderEdge orderEdge,
                                        VehicleModel vehicleModel, VehicleAction action,
                                        List<VehicleAction> nodeCanUseAction, Map<String, Object> params, CommonSiteMemory commonSiteMemory) {
        VehicleAction vehicleAction = null;
        if (orderEdge != null && action != null) {
            String json = Util.GSON.toJson(action);
            vehicleAction = Util.GSON.fromJson(json, VehicleAction.class);
            switch (action.getActionType()) {
                case "Go":
                    String vehicleUniqueId = orderNode.getVehicleUniqueId();
                    double costBase = 0.0;
                    String method = null;
                    for (ActionParameter actionParameter : vehicleAction.getActionParameters()) {
                        if (ParamType.SPEED.toString().equals(actionParameter.getKey())) {
                            String value = actionParameter.getValue();
                            if (value != null) {
                                if (value.chars().allMatch(Character::isDigit)) {
                                    costBase = Double.parseDouble(value);
                                } else if (value.startsWith("@")) {
                                    List<String> values = ReplaceUtil.getParamValue(value, params);
                                    if (!CollectionUtils.isEmpty(values)) {
                                        for (String speed : values) {
                                            if (speed != null && speed.chars().allMatch(Character::isDigit)) {
                                                costBase = Double.parseDouble(speed);
                                                break;
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (ParamType.METHOD.toString().equals(actionParameter.getKey())) {
                            String value = actionParameter.getValue();
                            if (value != null) {
                                if (value.startsWith("@")) {
                                    List<String> values = ReplaceUtil.getParamValue(value, params);
                                    if (!CollectionUtils.isEmpty(values)) {
                                        method = values.get(0);
                                    }
                                } else {
                                    method = value;
                                }
                            }

                        }
                    }

                    if (orderEdge.getMaxSpeed() == null) {
                        orderEdge.setMaxSpeed((float) costBase);
                    }

                    //看下是否需要旋转小车去倒车
                    //路线最终到点角度
                    Integer targetAngle = Integer.parseInt(orderEdge.getDirection());

                    Integer actualAngle = targetAngle + 180;
                    if (actualAngle >= 360) {
                        actualAngle = actualAngle - 360;
                    }
                    VehicleAction turnAction = null;
                    if (!CollectionUtils.isEmpty(orderNode.getActions())) {
                        List<VehicleAction> turnActions = orderNode.getActions().stream()
                                .filter(turn -> ActionType.Turn.toString().equals(turn.getActionType())).collect(Collectors.toList());
                        if (!CollectionUtils.isEmpty(turnActions)) {
                            turnAction = turnActions.get(turnActions.size() - 1);
                        }
                    }

                    boolean addTurn = false;
                    if (turnAction != null) {
                        List<ActionParameter> actionParameters = turnAction.getActionParameters();
                        ActionParameter actionParameter = actionParameters.get(0);
                        String turnAngle = actionParameters.get(0).getValue();
                        if (turnAngle == null || !actualAngle.equals(Integer.parseInt(turnAngle))) {
                            if (turnAction.getOperateType() == null) {
                                //操作是空的说明是默认加上的旋转
                                actionParameter.setValue(String.valueOf(actualAngle));
                                turnAction.setActionParameters(Arrays.asList(actionParameter));
                            } else {
                                addTurn = true;
                            }
                        }
                    } else {
                        addTurn = true;
                    }

                    if (addTurn) {
                        VehicleAction turn = new VehicleAction();
                        turn.setActionType(ActionType.Turn.toString());
                        turn = getActionByActionId(turn, vehicleModel);
                        ActionParameter actionParameter = new ActionParameter(ParamType.ANGLE.toString(), String.valueOf(actualAngle));
                        turn.setActionParameters(Arrays.asList(actionParameter));
                        turn.setVehicleUniqueId(vehicleUniqueId);
                        trafficLockService.buildTaskLockCell(pathActionTask.getSiteId(),orderNode,vehicleAction,params);
                        orderNode.addAction(turn);

                    }

                    ActionParameter actionParameter = new ActionParameter(ParamType.METHOD.toString(), method);
                    vehicleAction.setActionParameters(Arrays.asList(actionParameter));
                    break;
            }

            vehicleAction.setVehicleType(action.getVehicleType());
            vehicleAction.setVehicleModel(action.getVehicleModel());
        }

        return vehicleAction;
    }

    @Override
    public void buildPathAction(PathActionTask pathActionTask, OrderNode lastOrderNode, OrderEdge lastOrderEdge, OrderNode orderNode, OrderEdge orderEdge,
                                VehicleModel vehicleModel, String vehicleUniqueId, CommonSiteMemory commonSiteMemory) {
        List<VehicleAction> vehicleActions = orderNode.getActions();
        Integer angle = orderNode.getAngle();
        if(!CollectionUtils.isEmpty(vehicleActions)){
            for(int i = vehicleActions.size()-1;i >= 0;i--){
                VehicleAction vehicleAction = vehicleActions.get(i);
                if(ActionType.Turn.toString().equals(vehicleAction.getActionType())){
                    angle = Integer.parseInt(vehicleAction.getActionParameters().get(0).getValue());
                    break;
                }
            }
        }

//        if(orderNode.getLastRelation() != null && lastOrderNode != null){
//            boolean isBackUp = Util.getMapAdditional(orderNode.getLastRelation().getAdditional(),"isBackUp",false);
//            angle = (int)CoordinateTransformUtil.getLineAngle(orderNode.getLastRelation(),lastOrderNode.getNodePosition(),orderNode.getNodePosition(),true,isBackUp);
//        }

        Integer targetAngle = orderNode.getTargetAngle();
        if(orderEdge == null && orderNode.getFinalAngle() != null){
            targetAngle = orderNode.getFinalAngle();
        }
//        if(orderEdge == null){
//            targetAngle = angle;
//        }else{
//            boolean isBackUp = Util.getMapAdditional(orderEdge.getRelation().getAdditional(),"isBackUp",false);
//            targetAngle = (int)CoordinateTransformUtil.getLineAngle(orderEdge.getRelation(),orderNode.getNodePosition(),orderNode.getNextNodePosition(),false,isBackUp);
//        }

        //小车转弯
        boolean turnFlag = AngleUtil.checkAngle(angle, targetAngle, vehicleModel.getAngleDeviationRange().intValue());

        if (!turnFlag) {
            VehicleAction turnAction = new VehicleAction();
            turnAction.setActionType(ActionType.Turn.toString());
            turnAction = getActionByActionId(turnAction, vehicleModel);
            if(!CollectionUtils.isEmpty(turnAction.getActionParameters())){
                for(ActionParameter actionParameter : turnAction.getActionParameters()){
                    if(actionParameter.getKey() != null && ParamType.ANGLE.toString().equalsIgnoreCase(actionParameter.getKey())){
                        actionParameter.setValue(String.valueOf(targetAngle));
                        break;
                    }
                }
            }else{
                ActionParameter actionParameter = new ActionParameter(ParamType.ANGLE.toString(), String.valueOf(targetAngle));
                turnAction.setActionParameters(Arrays.asList(actionParameter));
            }
            turnAction.setVehicleUniqueId(orderNode.getVehicleUniqueId());
            boolean needTurn = true;
            for(ActionParameter actionParameter : turnAction.getActionParameters()){
                if(actionParameter.getKey() != null && actionParameter.getKey().equals("TURN_FLAG") && actionParameter.getValue() != null){
                    needTurn = Boolean.parseBoolean(actionParameter.getValue());
                }
            }
            if(needTurn){
                trafficLockService.buildTaskLockCell(pathActionTask.getSiteId(),orderNode,turnAction,null);
            }
            orderNode.addAction(turnAction);
            orderNode.setTargetAngle(targetAngle);
        }
        if (orderEdge != null) {
            //直行

            boolean isBackUp = Util.getMapAdditional(orderEdge.getRelation().getAdditional(),"isBackUp",false);

            VehicleAction go = new VehicleAction();
            go.setActionType(ActionType.Go.toString());
            go = getActionByActionId(go, vehicleModel);
            if(!CollectionUtils.isEmpty(go.getActionParameters())){
                for(ActionParameter actionParameter : go.getActionParameters()){
                    String key = actionParameter.getKey();
                    if(key != null){
                        if(ParamType.BACKWARD.toString().equals(key)){
                            actionParameter.setValue(String.valueOf(isBackUp));
                        }
                    }
                }
            }else{
                ActionParameter actionParameter = new ActionParameter(ParamType.BACKWARD.toString(), String.valueOf(isBackUp));
                go.setActionParameters(Arrays.asList(actionParameter));
            }
            orderEdge.addAction(go);
        }
    }

    @Override
    public void orderNodeActionSort(OrderNode orderNode, Integer siteId) {

    }

    @Override
    public PathActionTask buildPathJoint(PathActionTask firstTask, PathActionTask nextTask) {
        List<OrderNode> firstOrderNode = firstTask.getOrderNodes();
        if (firstOrderNode == null || firstOrderNode.size() == 0) {
            return nextTask;
        }
        List<OrderNode> nextOrderNode = nextTask.getOrderNodes();
        OrderNode finishNode = firstOrderNode.get(firstOrderNode.size() - 1);
        OrderNode startNode = nextOrderNode.get(0);
        finishNode.getActions().removeIf(action->ActionType.Finish.toString().equals(action.getActionType()));
        finishNode.setTargetAngle(startNode.getTargetAngle());
        finishNode.setTargetNAngle(startNode.getTargetNAngle());
        if (startNode.getIsTurnWith() != null) {
            finishNode.setIsTurnWith(startNode.getIsTurnWith());
        }
        if (!CollectionUtils.isEmpty(startNode.getOtherLevelLock())) {
            for (Map.Entry<LockLevel, LockCell> lockCellEntry : startNode.getOtherLevelLock().entrySet()) {
                LockLevel lockLevel = lockCellEntry.getKey();
                if (finishNode.getOtherLevelLock() != null && finishNode.getOtherLevelLock().containsKey(lockLevel)
                        && finishNode.getOtherLevelLock().get(lockLevel).getBoxType().equals(BoxType.GOTO_ROTATING)) {
                    finishNode.getOtherLevelLock().get(lockLevel).setOpenAngle(startNode.getTargetAngle());
                    continue;
                }
                finishNode.addLockCell(lockCellEntry.getValue());
            }
        }
        if (!CollectionUtils.isEmpty(startNode.getOtherLevelTargetLock())) {
            for (Map.Entry<LockLevel, LockCell> lockCellEntry : startNode.getOtherLevelTargetLock().entrySet()) {
                LockLevel lockLevel = lockCellEntry.getKey();
                if (finishNode.getOtherLevelTargetLock() != null && finishNode.getOtherLevelTargetLock().containsKey(lockLevel)
                        && finishNode.getOtherLevelTargetLock().get(lockLevel).getBoxType().equals(BoxType.Circle)) {
                    continue;
                }
                finishNode.addTargetLockCell(lockCellEntry.getValue());
            }
        }

        finishNode.getCellEventAction().putAll(startNode.getCellEventAction());
        List<VehicleAction> finishAction = finishNode.getActions();
        if (!CollectionUtils.isEmpty(startNode.getActions())) {
            for (int i = 0; i < startNode.getActions().size(); i++) {
                VehicleAction vehicleAction = startNode.getActions().get(i);
//                List<VehicleAction> vehicleActions = finishAction.stream()
//                        .filter(action -> action.getActionType().equals(vehicleAction.getActionType())).collect(Collectors.toList());
//                if (vehicleActions.size() == 0) {
//                    vehicleAction.setSequenceId(finishAction.size());
//                    finishAction.add(vehicleAction);
//                } else {
//                    VehicleAction lastAction = vehicleActions.get(vehicleActions.size() - 1);
//                    vehicleAction.setSequenceId(lastAction.getSequenceId());
//                    finishAction.set(lastAction.getSequenceId(), vehicleAction);
//                }
                vehicleAction.setSequenceId(finishAction.size());
                finishAction.add(vehicleAction);
            }
        }
        finishNode.setActions(finishAction);
        finishNode.setCanSkipCell(false);
        nextOrderNode.remove(0);
        int sequenceId = finishNode.getSequenceId();
        for (int i = 0; i < nextOrderNode.size(); i++) {
            OrderNode node = nextOrderNode.get(i);
            node.setSequenceId(sequenceId + i + 1);
            firstOrderNode.add(node);
        }

        List<OrderEdge> firstOrderEdge = firstTask.getOrderEdges();
        if (CollectionUtils.isEmpty(firstOrderEdge)) {
            firstOrderEdge = new ArrayList<>();
        }
        List<OrderEdge> nextOrderEdge = nextTask.getOrderEdges();
        if (!CollectionUtils.isEmpty(nextOrderEdge)) {
            for (OrderEdge edge : nextOrderEdge) {
                edge.setSequenceId(firstOrderEdge.size());
                firstOrderEdge.add(edge);
            }
        }
        firstTask.setOrderEdges(firstOrderEdge);
        return firstTask;
    }

    @Override
    public void cancelVehicleTask(Integer siteId, String vehicleModelCode, String serialNumber, String orderId) {

    }

    @Override
    public void forceCancelVehicleTask(Integer siteId, String serialNumber, String orderId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String vehicleUniqueId = siteMemory.getPathActionTaskMap().values().stream()
                .filter(item -> item.getTaskStepId().equals(orderId)).map(PathActionTask::getVehicleUniqueId)
                .findFirst().orElse(null);
        //模拟车取消任务后，直接更新小车可用状态
        if (StringUtils.hasText(vehicleUniqueId)) {
            Vehicle vehicle = siteMemory.getVehicleMap().get(vehicleUniqueId);
            if (vehicle != null && vehicle.getIsSimulator()) {
                trafficLockService.goIntoIdleAfterCancel(siteId, vehicleUniqueId);
            }
        }
    }

    @Override
    public List<CustomLoadParam> checkUpAndDownSort(List<VehicleAction> vehicleActions) {
        List<CustomLoadParam> check = new ArrayList<>();
        if (vehicleActions == null) {
            return check;
        }
        check = new ArrayList<>();
        if (!CollectionUtils.isEmpty(vehicleActions)) {
            for (VehicleAction vehicleAction : vehicleActions) {
                if (ActionType.Put.toString().equals(vehicleAction.getActionType())) {
                    CustomLoadParam customLoadParam = new CustomLoadParam();
                    customLoadParam.setFrom_vehicle_storages(Arrays.asList("0"));
                    customLoadParam.setActionId(vehicleAction.getActionType());
                    check.add(customLoadParam);
                } else if (ActionType.Fetch.toString().equals(vehicleAction.getActionType())) {
                    CustomLoadParam customLoadParam = new CustomLoadParam();
                    List<ActionParameter> actionParameters = vehicleAction.getActionParameters();
                    if (!CollectionUtils.isEmpty(actionParameters)) {
                        for (ActionParameter actionParameter : actionParameters) {
                            if (ParamType.LOAD.toString().equals(actionParameter.getCode())) {
                                customLoadParam.setLoadId(actionParameter.getValue());
                            }
                        }
                    }
                    customLoadParam.setTo_vehicle_storages(Arrays.asList("0"));
                    customLoadParam.setActionId(vehicleAction.getActionType());
                    check.add(customLoadParam);
                }
            }
        }
        return check;
    }

    @Override
    public OrderNode buildOrderNodeLock(OrderNode orderNode, OrderNode lastOrderNode,
                                        CommonSiteMemory commonSiteMemory, VehicleModel vehicleModel, VehicleInfo vehicleInfo, Map<String,Object> params) {
        trafficLockService.buildTaskOrderLockCell(commonSiteMemory.getSiteId(),lastOrderNode,orderNode,vehicleModel,vehicleInfo, params);
        return orderNode;
    }

    @Override
    public boolean checkCanUseVehicle(VehicleInfo vehicleInfo, VehicleTask vehicleTask, CustomTask customTask) {
        if (vehicleInfo == null || vehicleTask == null || customTask == null) {
            return false;
        }
//        if (!CollectionUtils.isEmpty(vehicleInfo.getContainers())) {
//            long count = vehicleInfo.getContainers().stream().filter(container -> container.getLoadUniqueId() != null).count();
//            boolean useLoad = false;
//            long actionLoadCount = customTask.getCustomActions().values().stream()
//                    .filter(customAction -> customAction.getTargetAction() != null && customAction.getTargetAction().getTarget().containsKey(ParamType.LOAD.toString())).count();
//            if (actionLoadCount > 0) {
//                useLoad = true;
//            }
//            if (!useLoad && customTask.getCustomPreActions() != null) {
//                long preLoadCount = customTask.getCustomPreActions().values().stream()
//                        .filter(customAction -> customAction.getTargetAction() != null && customAction.getTargetAction().getTarget().containsKey(ParamType.LOAD.toString())).count();
//                if (preLoadCount > 0) {
//                    useLoad = true;
//                }
//            }
//            if (count > 0 && !useLoad) {
//                return false;
//            }
//        }
        return true;
    }

    @Override
    public AdapterResponseDTO handleVehicleTask(Integer siteId, String vehicleModelCode, String vehicleCode, VehicleOrder vehicleOrder) {
        return null;
    }

    @Override
    public Integer getTargetLocationVehicleAngle(String locationId, MatrixMap matrixMap, CommonSiteMemory commonSiteMemory) {
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
        if (matrixMap != null && layout != null) {
            SysCell sysCell = layout.getSysCellMap().get(locationId);
            if (sysCell != null && sysCell.getCellMap() != null) {
                Cell cell = sysCell.getCellMap().get(matrixMap.getId());
                if (cell != null) {
                    if (cell.getAdditional() != null && cell.getAdditional().get(Constant.dao) != null) {
                        try {
                            Type type = new TypeToken<Map<String, Object>>() {
                            }.getType();
                            Map<String, Object> dao = Util.GSON.fromJson(Util.GSON.toJson(cell.getAdditional().get(Constant.dao)), type);
                            if (dao.containsKey("vehicleAngle")) {
                                return Double.valueOf(String.valueOf(dao.get("vehicleAngle"))).intValue();
                            }
                        } catch (Exception e) {
                            rmsLogService.error(commonSiteMemory.getSiteId(), "获取点[{}]上停车角度失败{}", cell.getLocationId(), Util.getExceptionInfo(e));
                        }
                    }
                    List<Storage> storages = commonSiteMemory.getStorageByLocationId(cell.getLocationId());
                    if (!CollectionUtils.isEmpty(storages)) {
                        for (Storage storage : storages) {
                            if (storage.getVehicleAngle() != null) {
                                return storage.getVehicleAngle();
                            }
                        }
                    }
                    for(LogicMap logicMap : layout.getAreaList().values()){
                        if(!CollectionUtils.isEmpty(logicMap.getStationList())){
                            for(Station station : logicMap.getStationList()){
                                if(cell.getLocationId().equals(station.getStopLocationId())){
                                    if (station.getVehicleAngle() != null) {
                                        return station.getVehicleAngle();
                                    }
                                }
                            }
                        }
                        if(!CollectionUtils.isEmpty(logicMap.getRestLocations())){
                            for(RestCell restCell : logicMap.getRestLocations()){
                                if(!CollectionUtils.isEmpty(restCell.getRestLocationMap())){
                                    CellAngle cellAngle = restCell.getRestLocationMap().get(cell.getLocationId());
                                    if(cellAngle != null && cellAngle.getVehicleAngle() != null){
                                        return cellAngle.getVehicleAngle();
                                    }
                                }
                            }
                        }
                    }

                }
            }
        }
        return null;
    }

    @Override
    public void vehicleLogin(VehicleFindDTO vehicleFindDTO) {
        //模拟车登陆
        if (vehicleFindDTO.getIsSimulator()) {
            //模拟车登陆
            VehicleStatusDTO vehicleStatusDTO = vehicleFindDTO.getVehicleStatusDTO();
            vehicleStatusDTO.setIsSimulator(true);
            vehicleStatusDTO.setBattery(100f);
            vehicleStatusDTO.setBatteryVoltage(54f);
            //模拟车重启后，恢复角度，防止转到一半锁格异常
            String vehicleUniqueId = Util.createId(vehicleFindDTO.getSiteId(),
                    vehicleFindDTO.getVehicleStatusDTO().getVehicleModel(),
                    vehicleFindDTO.getVehicleStatusDTO().getVehicleCode());
            Optional<VehicleInfo> vehicleInfoOptional = vehicleInfoRepository.findById(vehicleUniqueId);
            if (vehicleInfoOptional.isPresent()) {
                VehicleInfo vehicleInfo = vehicleInfoOptional.get();
                Map<String, ActionProgress> actionProgressMap = vehicleInfo.getActionProgressMap();
                if (actionProgressMap != null && !actionProgressMap.isEmpty()) {
                    actionProgressMap.values().stream()
                            .filter(item -> ActionType.Turn.toString().equals(item.getActionName()))
                            .map(ActionProgress::getTargetAngle).findFirst().ifPresent(vehicleStatusDTO::setAngle);
                    Integer loadTargetAngle = actionProgressMap.values().stream()
                            .filter(item -> ActionType.LoadTurn.toString().equals(item.getActionName()))
                            .map(ActionProgress::getTargetAngle).findFirst().orElse(null);
                    for (Container container : vehicleInfo.getContainers()) {
                        container.setLoadAngle(loadTargetAngle);
                    }
                }
            }

            AbstractService abstractService = SpringUtil.getBean(AbstractServiceImpl.class);
            ResultDTO resultDTO = abstractService.vehicleLogin(vehicleStatusDTO);
            if ("1".equals(resultDTO.getCode())) {
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleFindDTO.getSiteId());
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                if(vehicleInfo != null){
                    VehicleStatusDTO statusDTO = new VehicleStatusDTO();
                    statusDTO.setSiteId(vehicleInfo.getSiteId());
                    statusDTO.setMapId(vehicleInfo.getCurrentMapId());
                    statusDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                    statusDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                    statusDTO.setVehicleType(vehicleInfo.getVehicleType());
                    statusDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                    statusDTO.setContainers(vehicleInfo.getContainers());
                    abstractService.changeVehicleContainer(statusDTO);
                }

                changeVehicleOnline(vehicleStatusDTO.getSiteId(), vehicleStatusDTO.getVehicleCode(), vehicleStatusDTO.getVehicleModel(), OnlineStatus.ONLINE);
            }
        }
    }

    @Override
    public Long getOrderTimeCost(Integer siteId, String vehicleModelCode, String vehicleCode, VehicleOrder vehicleOrder) {
        return 0L;
    }

    @Override
    public void setVehicleSiteId(Integer siteId, String vehicleModelCode, String vehicleCode) {

    }

    @Override
    public void setVehicleMapId(Integer siteId, String mapId, String vehicleModelCode, String vehicleCode) {

    }

    @Override
    public void setVehicleModel(Integer siteId, String vehicleModelCode, String vehicleCode) {

    }

    @Override
    public void removeVehicle(Integer siteId, String vehicleModelCode, String vehicleCode) {

    }

    public void clearVehicleLoad(Integer siteId, String vehicleModelCode, String vehicleCode) {

    }

    @Override
    public void setVehicleContainerLoads(Integer siteId, String vehicleModelCode, String vehicleCode, List<Container> containerLoads) {

    }


    @Override
    public void checkBattery(String vehicleCode, String vehicleModel, Integer siteId) {
        VehicleChargeService vehicleChargeService = SpringUtil.getBean(Constant.VEHICLE_CHARGE + Constant.NORMAL, VehicleChargeService.class);
        vehicleChargeService.checkBattery(vehicleCode, vehicleModel, siteId);
    }

    @Override
    public VehicleTask createChargeTask(Integer siteId, String vehicleCode, String vehicleModel, Boolean isFullCharger, ChargingStrategy chargingStrategy, Boolean isManualCharge) {
        VehicleChargeService vehicleChargeService = SpringUtil.getBean(Constant.VEHICLE_CHARGE + Constant.NORMAL, VehicleChargeService.class);
        return vehicleChargeService.createChargeTask(siteId, vehicleCode, vehicleModel, isFullCharger, chargingStrategy, isManualCharge);
    }

    @Override
    public String autoFinishCharge(Integer siteId, String vehicleCode, String vehicleModel, String activeBy, Vehicle vehicle) {
        VehicleChargeService vehicleChargeService = SpringUtil.getBean(Constant.VEHICLE_CHARGE + Constant.NORMAL, VehicleChargeService.class);
        return vehicleChargeService.autoFinishCharge(siteId, vehicleCode, vehicleModel, activeBy, vehicle);
    }

    @Override
    public boolean interruptChargerTask(Integer siteId, String vehicleCode, String vehicleModel, String chargerId, String interruptTaskId){
        VehicleChargeService vehicleChargeService = SpringUtil.getBean(Constant.VEHICLE_CHARGE + Constant.NORMAL, VehicleChargeService.class);
        return vehicleChargeService.interruptChargerTask(siteId, vehicleCode, vehicleModel, chargerId, interruptTaskId);
    }

    @Override
    public boolean interruptCharging(Integer siteId, String vehicleCode, String vehicleModel, String chargerId, String interruptTaskId) {
        VehicleChargeService vehicleChargeService = SpringUtil.getBean(Constant.VEHICLE_CHARGE + Constant.NORMAL, VehicleChargeService.class);
        return vehicleChargeService.interruptCharging(siteId, vehicleCode, vehicleModel, chargerId, interruptTaskId);
    }

    @Override
    public boolean vehicleChargerMinTime(Integer siteId, String vehicleCode) {
        VehicleChargeService vehicleChargeService = SpringUtil.getBean(Constant.VEHICLE_CHARGE + Constant.NORMAL, VehicleChargeService.class);
        return vehicleChargeService.vehicleChargerMinTime(siteId, vehicleCode);
    }

    @Override
    public boolean checkVehicleBatteryTemperature(Integer siteId, String vehicleCode) {
        VehicleChargeService vehicleChargeService = SpringUtil.getBean(Constant.VEHICLE_CHARGE + Constant.NORMAL, VehicleChargeService.class);
        return vehicleChargeService.vehicleChargerMinTime(siteId, vehicleCode);
    }

    @Override
    public VehicleType saveVehicleType(VehicleType vehicleType) {
        return vehicleTypeRepository.save(vehicleType);
    }

    @Override
    public void deleteVehicleType(String id) {
        vehicleTypeRepository.deleteById(id);
    }

    @Override
    public VehicleModel addVehicleModel(VehicleModel vehicleModel) {
        return vehicleModelRepository.save(vehicleModel);
    }

    @Override
    public void deleteVehicleModels(List<String> codes) {
        vehicleModelRepository.deleteByCodeIn(codes);
    }
}
