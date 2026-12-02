package com.dao.task;

import com.dao.common.log.RMSLogService;
import com.dao.dto.adapter.vehicle.AdapterResponseDTO;
import com.dao.dto.adapter.vehicle.AdapterTaskStatus;
import com.dao.dto.base.vda5050.*;
import com.dao.dto.task.vda5050.VehicleOrder;
import com.dao.entity.action.*;
import com.dao.entity.adapter.ActionTime;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.entity.CustomLoadParam;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficLockService;
import com.dao.util.*;
import com.dao.vehicle.adapter.AdapterInfoInter;
import com.dao.vehicle.adapter.AdapterTaskBuildInter;
import com.dao.vehicle.adapter.impl.AdapterCommonService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.mvel2.MVEL;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TaskBuildService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private AdapterCommonService adapterCommonService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @LazyInjectOnce
    private TrafficLockService trafficLockService;

    public AdapterTaskBuildInter getAdapterTaskBuild(String adapterType) {
        AdapterTaskBuildInter adapterTaskBuildInter = null;
        try {
            adapterTaskBuildInter = SpringUtil.getBean(Constant.ADAPTER_ABUTMENT + adapterType, AdapterTaskBuildInter.class);
        } catch (Exception e) {
            //rmsLogService.error(null, "当前未找到适配器[{}]任务实现类", adapterType);
        }
        if (adapterTaskBuildInter == null) {
            adapterTaskBuildInter = adapterCommonService;
        }
        return adapterTaskBuildInter;
    }

    public AdapterInfoInter getAdapterInfo(String adapterType) {
        AdapterInfoInter adapterInfoInter = null;
        try {
            adapterInfoInter = SpringUtil.getBean(Constant.ADAPTER_ABUTMENT + adapterType, AdapterInfoInter.class);
        } catch (Exception e) {
            rmsLogService.error(null, "当前未找到适配器[{}]实现类", adapterType);
        }
        if (adapterInfoInter == null) {
            adapterInfoInter = adapterCommonService;
        }
        return adapterInfoInter;
    }

    public OrderNode buildOrderNodeLock(OrderNode orderNode, OrderNode lastOrderNode, CommonSiteMemory commonSiteMemory,
                                        VehicleModel vehicleModel, VehicleInfo vehicleInfo, Map<String,Object> params) {
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        String adapterType = vehicleModel.getAdapterType(vehicle);
        AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(adapterType);
        return adapterTaskBuildInter.buildOrderNodeLock(orderNode, lastOrderNode, commonSiteMemory, vehicleModel, vehicleInfo, params);
    }

    public void buildPathAction(PathActionTask pathActionTask, OrderNode lastOrderNode, OrderEdge lastOrderEdge, OrderNode orderNode, OrderEdge orderEdge,
                                VehicleModel vehicleModel, String vehicleUniqueId, CommonSiteMemory commonSiteMemory) {
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(orderNode.getVehicleUniqueId());
        String adapterType = vehicleModel.getAdapterType(vehicle);
        AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(adapterType);
        adapterTaskBuildInter.buildPathAction(pathActionTask, lastOrderNode, lastOrderEdge, orderNode, orderEdge, vehicleModel, vehicleUniqueId, commonSiteMemory);

        if (true) { // TODO: 预留flag，方便开关
            Integer siteId = pathActionTask.getSiteId();
            // 计算线上最终速度
            if (lastOrderEdge != null) {
                boolean isNodeHasAction = !CollectionUtils.isEmpty(orderNode.getActions());
                boolean isEndNode = orderEdge == null;
                if (isNodeHasAction && isEndNode) {
                    lastOrderEdge.setEstimatedEndSpeed(0);
                } else {
                    double startSpeed = lastOrderEdge.getEstimatedStartSpeed();
                    double acceleration = lastOrderEdge.getMaxAcc();
                    double distance = lastOrderEdge.getDistance() / 1000.0;
                    // v^2 = u^2 + 2as  (v:最终速度，u:初速度，a:加速度，s:距离)
                    double finalVelocitySquared = Math.pow(startSpeed, 2) + 2 * acceleration * distance;
                    double endSpeed = Math.sqrt(finalVelocitySquared);
                    if (endSpeed > lastOrderEdge.getMaxSpeed()) {
                        endSpeed = lastOrderEdge.getMaxSpeed();
                    }
                    lastOrderEdge.setEstimatedEndSpeed(endSpeed);
                    orderNode.setEstimatedSpeed(endSpeed);
                    if (orderEdge != null) {
                        orderEdge.setEstimatedStartSpeed(endSpeed);
                    }
                }
            }

            // 预估时间计算
            ActionTemplate actionTemplate = vehicleModel.getActionTemplate();
            Map<String, ActionModel> actionModels = actionTemplate.getActionModels();

            // 计算线上动作预估消耗时间
            if (lastOrderEdge != null) {
                List<VehicleAction> vehicleActions = lastOrderEdge.getActions();
                for (VehicleAction vehicleAction: vehicleActions) {
                    String actionId = vehicleAction.getActionId();
                    ActionModel actionModel = actionModels.get(actionId);
                    if (actionModel != null) {
                        List<ActionTime> actionTimes = actionModel.getActionTimes();
                        if (CollectionUtils.isEmpty(actionTimes)) {
                            vehicleAction.setEstimatedCost(1.0);
                        } else {
                            ActionTime actionTime;
                            Map<String, Object> conditions = new HashMap<>();
                            for (ActionParameter actionParameter : vehicleAction.getActionParameters()) {
                                conditions.put(actionParameter.getKey(), actionParameter.getValue());
                            }

                            if (actionTimes.size() != 1) {
                                actionTimes.sort(new Comparator<ActionTime>() {
                                    @Override
                                    public int compare(ActionTime o1, ActionTime o2) {
                                        int c1 = TimeUtil.findMapValueEquals(o1.getConditions(), conditions);
                                        int c2 = TimeUtil.findMapValueEquals(o2.getConditions(), conditions);
                                        return c2 - c1;
                                    }
                                });
                            }
                            actionTime = actionTimes.get(0);
                            String type = actionTime.getType(); // number、 formula和 jsCode
                            if (StringUtils.equalsIgnoreCase(type, "number")) {
                                double t = actionTime.getValue();
                                vehicleAction.setEstimatedCost(t);
                            }
                            else if (StringUtils.equalsIgnoreCase(type, "formula")) {
                                try {
                                    String v = actionTime.getFormula();
                                    Map<String, String> map = CalcUtil.getNamValMap(lastOrderEdge, false);
                                    String formattedExpression = CalcUtil.substitute(v, map);
                                    Object result = MVEL.eval(formattedExpression);
                                    if (result == null) {
                                        LogUtil.error(siteId, "执行表达式无返回值, 表达式[{}], 动作[{}]", formattedExpression, Util.GSON.toJson(vehicleAction));
                                    } else {
                                        double d = Double.parseDouble(result.toString());
                                        vehicleAction.setEstimatedCost(d);
                                    }
                                } catch (Exception e) {
                                    LogUtil.error(null,"发生异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
                                }
                            }
                            else if (StringUtils.equalsIgnoreCase(type, "jsCode")) {
                                try {
                                    String j = actionTime.getJsCode();
                                    Map<String, String> map = CalcUtil.getNamValMap(lastOrderEdge, false);
                                    String formattedExpression = CalcUtil.substitute(j, map);
                                    Object result = CalcUtil.runJsScript(formattedExpression);
                                    if (result == null) {
                                        LogUtil.error(siteId, "执行脚本无返回值, 脚本内容[{}], 动作[{}]", formattedExpression, Util.GSON.toJson(vehicleAction));
                                    } else {
                                        double d = Double.parseDouble(result.toString());
                                        vehicleAction.setEstimatedCost(d);
                                    }
                                } catch (Exception e) {
                                    LogUtil.error(null,"发生异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
                                }
                            }
                        }
                    }
                }
            }

            // 计算点上预估消耗时间
            for (VehicleAction vehicleAction : orderNode.getActions()) {
                if ("Vehicle".equalsIgnoreCase(vehicleAction.getAdapterType().getCode())) {
                    String actionId = vehicleAction.getActionId();
                    ActionModel actionModel = actionModels.get(actionId);
                    if (actionModel != null) {
                        List<ActionTime> actionTimes = actionModel.getActionTimes();
                        if (CollectionUtils.isEmpty(actionTimes)) {
                            vehicleAction.setEstimatedCost(1.0);
                        } else {
                            ActionTime actionTime;
                            Map<String, Object> conditions = new HashMap<>();
                            // 遍历前先判断vehicleAction.getActionParameters()是不是null
                            if (vehicleAction.getActionParameters() != null) {
                                for (ActionParameter actionParameter : vehicleAction.getActionParameters()) {
                                    conditions.put(actionParameter.getKey(), actionParameter.getValue());
                                }
                            }

                            if (actionTimes.size() != 1) {
                                actionTimes.sort(new Comparator<ActionTime>() {
                                    @Override
                                    public int compare(ActionTime o1, ActionTime o2) {
                                        int c1 = TimeUtil.findMapValueEquals(o1.getConditions(), conditions);
                                        int c2 = TimeUtil.findMapValueEquals(o2.getConditions(), conditions);
                                        return c2 - c1;
                                    }
                                });
                            }

                            actionTime = actionTimes.get(0);
                            String type = actionTime.getType(); // number、 formula和 jsCode
                            if (StringUtils.equalsIgnoreCase(type, "number")) {
                                try {
                                    double t = actionTime.getValue();
                                    vehicleAction.setEstimatedCost(t);
                                } catch (Exception e) {
                                    LogUtil.error(null,"发生异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
                                }
                            }
                            else if (StringUtils.equalsIgnoreCase(type, "formula")) {
                                try {
                                    String v = actionTime.getFormula();
                                    Map<String, String> map = CalcUtil.getActionParamMap(vehicleAction.getActionParameters());
                                    String formattedExpression = CalcUtil.substitute(v, map);
                                    Object result = MVEL.eval(formattedExpression);
                                    if (result == null) {
                                        LogUtil.error(siteId, "执行表达式无返回值, 表达式[{}], 动作[{}]", formattedExpression, Util.GSON.toJson(vehicleAction));
                                    } else {
                                        double d = Double.parseDouble(result.toString());
                                        vehicleAction.setEstimatedCost(d);
                                    }
                                } catch (Exception e) {
                                    LogUtil.error(null,"发生异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
                                }
                            } else if (StringUtils.equalsIgnoreCase(type, "jsCode")) {
                                try {
                                    String j = actionTime.getJsCode();
                                    Map<String, String> map = CalcUtil.getActionParamMap(vehicleAction.getActionParameters());
                                    String formattedExpression = CalcUtil.substitute(j, map);
                                    map = CalcUtil.getNamValMap(orderNode, false);
                                    formattedExpression = CalcUtil.substitute(formattedExpression, map);
                                    Object result = CalcUtil.runJsScript(formattedExpression);
                                    if (result != null) {
                                        double d = Double.parseDouble(result.toString());
                                        vehicleAction.setEstimatedCost(d);
                                    } else {
                                        LogUtil.error(siteId, "执行脚本无返回值, 脚本内容[{}], 动作[{}]", formattedExpression, Util.GSON.toJson(vehicleAction));
                                    }
                                } catch (Exception e) {
                                    LogUtil.error(null,"发生异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
                                }
                            }
                        }
                    }
                }
            }

            // 根据预估时间，设置
            long sTime = System.currentTimeMillis(); // 开始时间
            if (lastOrderEdge != null){
                sTime = lastOrderEdge.getEstimatedEndTime();
            }

            // 设置edge时间
            if (lastOrderEdge != null && lastOrderNode != null) {

                sTime = lastOrderNode.getEstimatedEndTime();
                lastOrderEdge.setEstimatedStartTime(sTime);
                long estimatedEndTime = sTime;
                long maxCost = 0;
                for (VehicleAction vehicleAction: lastOrderEdge.getActions()) {
                    BlockingType blockingType = vehicleAction.getBlockingType();
                    long estimatedCost = (long) (vehicleAction.getEstimatedCost() * 1000); // 预估时间

                    if (BlockingType.HARD.equals(blockingType)) {
                        long endTime = sTime + estimatedCost + maxCost;
                        vehicleAction.setEstimatedStartTime(sTime);
                        vehicleAction.setEstimatedEndTime(endTime);

                        sTime = endTime;
                        maxCost = 0;
                    }
                    else {
                        vehicleAction.setEstimatedStartTime(sTime);
                        vehicleAction.setEstimatedEndTime(sTime + estimatedCost);
                        if (maxCost < estimatedCost) {
                            maxCost = estimatedCost;
                        }
                    }

                    if (ActionType.Go.name().equalsIgnoreCase(vehicleAction.getActionType()) || BlockingType.HARD.equals(blockingType) || BlockingType.SOFT.equals(blockingType)) {
                        if (estimatedEndTime < vehicleAction.getEstimatedEndTime()) {
                            estimatedEndTime = vehicleAction.getEstimatedEndTime();
                        }
                    }
                }
                lastOrderEdge.setEstimatedEndTime(estimatedEndTime);
                double cost = (lastOrderEdge.getEstimatedEndTime() - lastOrderEdge.getEstimatedStartTime()) / 1000.0;
                lastOrderEdge.setEstimatedCost(cost);
                sTime = estimatedEndTime;
            }

            // 设置node时间
            {
                orderNode.setEstimatedStartTime(sTime);
                long estimatedEndTime = sTime;
                long maxCost = 0;
                for (VehicleAction vehicleAction: orderNode.getActions()) {
                    BlockingType blockingType = vehicleAction.getBlockingType();
                    long estimatedCost = (long) (vehicleAction.getEstimatedCost() * 1000); // 预估时间

                    if (BlockingType.HARD.equals(blockingType)) {
                        long endTime = sTime + estimatedCost + maxCost;
                        vehicleAction.setEstimatedStartTime(sTime);
                        vehicleAction.setEstimatedEndTime(endTime);

                        sTime = endTime;
                        maxCost = 0;
                    }
                    else {
                        vehicleAction.setEstimatedStartTime(sTime);
                        vehicleAction.setEstimatedEndTime(sTime + estimatedCost);
                        if (maxCost < estimatedCost) {
                            maxCost = estimatedCost;
                        }
                    }

                    if (BlockingType.HARD.equals(blockingType) || BlockingType.SOFT.equals(blockingType)) {
                        if (estimatedEndTime < vehicleAction.getEstimatedEndTime()) {
                            estimatedEndTime = vehicleAction.getEstimatedEndTime();
                        }
                    }
                }
                orderNode.setEstimatedEndTime(estimatedEndTime);
                double cost = (orderNode.getEstimatedEndTime() - orderNode.getEstimatedStartTime()) / 1000.0;
                orderNode.setEstimatedCost(cost);

            }
        }
    }

    public List<VehicleAction> buildOrderNode(PathActionTask pathActionTask, OrderNode lastOrderNode, OrderNode orderNode,
                                              VehicleModel vehicleModel, VehicleAction vehicleAction,
                                              Map<String, Object> params, CommonSiteMemory commonSiteMemory) {
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(orderNode.getVehicleUniqueId());
        String adapterType = vehicleModel.getAdapterType(vehicle);
        if (!actionExecuteParam(vehicleAction.getExecuteParams(), params, pathActionTask.getTaskId(), commonSiteMemory)) {
            return null;
        }
        AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(adapterType);
        List<VehicleAction> vehicleActions = adapterTaskBuildInter.buildOrderNode(pathActionTask, lastOrderNode, orderNode,
                vehicleModel, vehicleAction, params, commonSiteMemory);
        if (!CollectionUtils.isEmpty(vehicleActions)) {
            //build锁格内容
            for (VehicleAction action : vehicleActions) {
                action.setVehicleUniqueId(vehicle.getId());
                trafficLockService.buildTaskLockCell(commonSiteMemory.getSiteId(),orderNode,action, params);
            }
        }
        return vehicleActions;
    }

    public VehicleAction buildOrderEdge(PathActionTask pathActionTask, OrderNode lastOrderNode, OrderEdge lastOrderEdge, OrderNode orderNode, OrderEdge orderEdge,
                                        VehicleModel vehicleModel, VehicleAction vehicleAction,
                                        List<VehicleAction> nodeCanUseAction, Map<String, Object> params,
                                        CommonSiteMemory commonSiteMemory) {
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(orderNode.getVehicleUniqueId());
        String adapterType = vehicleModel.getAdapterType(vehicle);
        if (!actionExecuteParam(vehicleAction.getExecuteParams(), params, pathActionTask.getTaskId(), commonSiteMemory)) {
            return null;
        }
        AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(adapterType);
        VehicleAction action = adapterTaskBuildInter.buildOrderEdge(pathActionTask, lastOrderNode, lastOrderEdge, orderNode, orderEdge,
                vehicleModel, vehicleAction, nodeCanUseAction, params, commonSiteMemory);
        if (action.getOperateType() == null || OperateType.add.toString().equals(action.getOperateType())) {
            orderEdge.addAction(action);
        } else {
            List<VehicleAction> actions = orderEdge.getActions();
            Iterator<VehicleAction> vehicleActionIterator = actions.iterator();
            int sequenceId = 0;
            while (vehicleActionIterator.hasNext()) {
                VehicleAction oldAction = vehicleActionIterator.next();
                if (action.getActionType().equals(oldAction.getActionType())) {
                    if (OperateType.delete.toString().equals(action.getOperateType())) {
                        vehicleActionIterator.remove();
                        sequenceId = sequenceId - 1;
                    } else {
                        oldAction.setActionId(action.getActionId());
                        oldAction.setActionParameters(action.getActionParameters());
                        oldAction.setSequenceId(oldAction.getSequenceId() + sequenceId);
                    }
                }
            }
        }
        return action;
    }

    public void orderNodeActionSort(OrderNode orderNode, String adapterType, Integer siteId) {
        AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(adapterType);
        adapterTaskBuildInter.orderNodeActionSort(orderNode, siteId);
    }

    public boolean checkCanUseVehicle(VehicleInfo vehicleInfo, VehicleTask vehicleTask, CustomTask customTask) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle));
        return adapterTaskBuildInter.checkCanUseVehicle(vehicleInfo, vehicleTask, customTask);
    }

    public boolean checkAdapterIsExist(Integer siteId, String adapterType) {
        try {
            AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(adapterType);
            if (adapterTaskBuildInter != null) {
                return true;
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, e, "checkAdapterIsExist error[{}]", e.getMessage());
        }
        return false;
    }

    public List<CustomLoadParam> checkUpAndDownSort(Integer siteId, String adapterType, List<VehicleAction> actions) {
        AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(adapterType);
        return adapterTaskBuildInter.checkUpAndDownSort(actions);
    }

    public PathActionTask buildPathJoint(PathActionTask pathActionTask, PathActionTask nextTask) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId());
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(Util.createId(pathActionTask.getSiteId(),
                pathActionTask.getVehicleModel(), pathActionTask.getVehicleCode()));
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(pathActionTask.getVehicleModel());
        AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(vehicleModel.getAdapterType(vehicle));
        return adapterTaskBuildInter.buildPathJoint(pathActionTask, nextTask);
    }

    public VehicleAction getVehicleAction(VehicleAction vehicleAction, VehicleInfo vehicleInfo) {
        if(vehicleInfo == null){
            return vehicleAction;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(Util.createId(vehicleInfo.getSiteId(),
                vehicleInfo.getVehicleModel(), vehicleInfo.getVehicleCode()));
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        AdapterInfoInter adapterInfoInter = getAdapterInfo(vehicleModel.getAdapterType(vehicle));
        return adapterInfoInter.getActionByActionId(vehicleAction, vehicleModel);
    }

    public AdapterResponseDTO sendPath(CommonSiteMemory commonSiteMemory, String vehicleModelCode, String vehicleCode, String adapterType, VehicleOrder vehicleOrder) {
        if (commonSiteMemory != null && null != vehicleCode && adapterType != null) {
            AdapterTaskBuildInter adapterTaskBuildInter = getAdapterTaskBuild(adapterType);
            AdapterResponseDTO adapterResponseDTO = adapterTaskBuildInter.handleVehicleTask(commonSiteMemory.getSiteId(), vehicleModelCode, vehicleCode, vehicleOrder);
            if (adapterResponseDTO != null) {
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode, adapterType);
                vehicleInfo.setAdapterTaskStatus(AdapterTaskStatus.HasNormalTask);
                commonSiteMemory.removeFormVehicleNextCellNoChange(vehicleCode, adapterType);
            }
            return adapterResponseDTO;
        }
        return null;
    }

    public AdapterResponseDTO cancelTask(CommonSiteMemory commonSiteMemory, String vehicleModelCode, String vehicleCode,
                                         String adapterType, String orderId, boolean isForce) {
        if (commonSiteMemory != null && null != orderId) {
            AdapterTaskBuildInter adapterTaskBuildInter = SpringUtil.getBean(Constant.ADAPTER_ABUTMENT + adapterType, AdapterTaskBuildInter.class);
            if (isForce) {
                adapterTaskBuildInter.forceCancelVehicleTask(commonSiteMemory.getSiteId(), vehicleCode, orderId);
            } else {
                adapterTaskBuildInter.cancelVehicleTask(commonSiteMemory.getSiteId(), vehicleModelCode, vehicleCode, orderId);
            }
        }
        return null;
    }

    //动作执行条件
    private boolean actionExecuteParam(ExecuteParam executeParam, Map<String, Object> params,
                                       String taskId, CommonSiteMemory commonSiteMemory) {
        if (executeParam == null) {
            return true;
        }
        Boolean hasLoad = executeParam.getHasLoad();
        boolean loadFlag = true;
        if (hasLoad != null) {
            List<CustomLoadParam> customLoadParams = ReplaceUtil.getListValue(params.get(ParamType.VEHICLE + Constant.HYPHEN + ParamType.STORE));
            boolean vehicleLoads = true;
            if (CollectionUtils.isEmpty(customLoadParams)) {
                vehicleLoads = false;
            } else {
                long count = customLoadParams.stream().filter(customLoadParam -> customLoadParam.getLoadCode() != null).count();
                if (count <= 0) {
                    vehicleLoads = false;
                }
            }
            if (vehicleLoads != hasLoad) {
                loadFlag = false;
            }
        }
        List<String> loadGroups = executeParam.getLoadGroups();
        boolean loadGroupFlag = true;
        if (!CollectionUtils.isEmpty(loadGroups)) {
            List<CustomLoadParam> customLoadParams = ReplaceUtil.getListValue(params.get(ParamType.VEHICLE + Constant.HYPHEN + ParamType.STORE));
            if (CollectionUtils.isEmpty(customLoadParams)) {
                loadGroupFlag = false;
            } else {
                List<String> loadUniqueIds = customLoadParams.stream().map(CustomLoadParam::getLoadId).filter(Objects::nonNull).collect(Collectors.toList());
                List<String> loads = commonSiteMemory.getCustomGroupCodes(loadGroups);
                if (CollectionUtils.isEmpty(loadUniqueIds) || Collections.disjoint(loads, loadUniqueIds)) {
                    loadGroupFlag = false;
                }
            }
        }
        List<String> customTaskCodes = executeParam.getCustomTaskCodes();
        boolean codeFlag = true;
        if (!CollectionUtils.isEmpty(customTaskCodes)) {
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
            if (!customTaskCodes.contains(vehicleTask.getCustomCode())) {
                codeFlag = false;
            }
        }
        return loadFlag && loadGroupFlag && codeFlag;
    }
}
