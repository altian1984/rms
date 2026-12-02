package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.memory.GlobalMemory;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Map;

@Slf4j
@Component("AddLockCellAction")
public class AddLockCellAction extends SystemAction{

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    public AddLockCellAction(){
        code = Constant.SYSTEM_ACTION_PREFIX+AddLockCellAction.class.getSimpleName();
        name = "替换锁格";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_LOCKCELLACTION_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.NONE;


        SystemActionParam front = new SystemActionParam();
        front.setCode("front");
        front.setDesc("front");
        front.setName("front");
        front.setType(ValueDataType.INTEGER);
        systemActionParamList.add(front);

        SystemActionParam rear = new SystemActionParam();
        rear.setCode("rear");
        rear.setDesc("rear");
        rear.setName("rear");
        rear.setType(ValueDataType.INTEGER);
        systemActionParamList.add(rear);

        SystemActionParam left = new SystemActionParam();
        left.setCode("left");
        left.setDesc("left");
        left.setName("left");
        left.setType(ValueDataType.INTEGER);
        systemActionParamList.add(left);

        SystemActionParam right = new SystemActionParam();
        right.setCode("right");
        right.setDesc("right");
        right.setName("right");
        right.setType(ValueDataType.INTEGER);
        systemActionParamList.add(right);

        SystemActionParam radius = new SystemActionParam();
        radius.setCode("radius");
        radius.setDesc("radius");
        radius.setName("radius");
        radius.setType(ValueDataType.INTEGER);
        systemActionParamList.add(radius);

        SystemActionParam actionParameter = new SystemActionParam();
        actionParameter.setCode("lockLevel");
        actionParameter.setDesc("lockLevel");
        actionParameter.setName("lockLevel");
        actionParameter.setType(ValueDataType.SELECT);
        systemActionParamList.add(actionParameter);
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        vehicleAction.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
        List<ActionParameter> actionParameterList = vehicleAction.getActionParameters();
        if(CollectionUtils.isEmpty(actionParameterList) || actionParameterList.size() < 6){
            return null;
        }
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(pathActionTask.getVehicleModel());
        if(vehicleModel == null){
            return null;
        }
        ActionParameter front = actionParameterList.get(0);
        ActionParameter back = actionParameterList.get(1);
        ActionParameter left = actionParameterList.get(2);
        ActionParameter right = actionParameterList.get(3);
        ActionParameter radius = actionParameterList.get(4);
        ActionParameter lockLevel = actionParameterList.get(5);

        LockLevel level = LockLevel.BODY;
        if(lockLevel.getValue() != null){
            level = LockLevel.valueOf(lockLevel.getValue());
        }

        Dimension dimension = new Dimension();
        dimension.setHeight(vehicleModel.getGeoModel().getDimension().getHeight());
        dimension.setFront(Integer.parseInt(front.getValue()));
        dimension.setRear(Integer.parseInt(back.getValue()));
        dimension.setLeft(Integer.parseInt(left.getValue()));
        dimension.setRight(Integer.parseInt(right.getValue()));
        dimension.setRadius(Integer.parseInt(radius.getValue()));

        NodePosition nodePosition = orderNode.getNodePosition();
        Position position = new Position();
        position.setX(nodePosition.getX().intValue());
        position.setY(nodePosition.getY().intValue());
        LockCell lockCell = new LockCell(dimension, position, orderNode.getTargetAngle());
        lockCell.setVehicleUniqueId(orderNode.getVehicleUniqueId());
        lockCell.setBoxType(BoxType.Rectangle);
        lockCell.setNodeId(orderNode.getNodePosition().getNaviId());
        lockCell.setLocationId(orderNode.getNodePosition().getLocationId());
        lockCell.setNavId(orderNode.getNodeId());
        lockCell.setLockLevel(level);

        Map<LockLevel, LockCell> lockCellMap = orderNode.getOtherLevelTargetLock();
        lockCellMap.put(level,lockCell);
        orderNode.addTargetLockCells(lockCellMap);

        LockCell cell = Util.GSON.fromJson(Util.GSON.toJson(lockCell),LockCell.class);
        orderNode.addLockCell(cell);

        return null;
    }

    @Override
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return null;
    }

    @Override
    public void handler(Integer siteId, VehicleAction vehicleAction) {
//        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
//        VehicleInfo vehicleInfo = GlobalMemory.vehicleInfoMap.get(vehicleAction.getVehicleUniqueId());
//        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType(),vehicleInfo.getAdapterType());
//
//        List<ActionParameter> actionParameterList = vehicleAction.getActionParameters();
//        if(CollectionUtils.isEmpty(actionParameterList) || actionParameterList.size() < 4){
//
//        }else{
//            ActionParameter front = actionParameterList.get(0);
//            ActionParameter back = actionParameterList.get(1);
//            ActionParameter left = actionParameterList.get(2);
//            ActionParameter right = actionParameterList.get(3);
//            ActionParameter radius = actionParameterList.get(4);
//
//            vehicleType.getVehicleModel().getGeoModel().getDimension().setFront(Integer.parseInt(front.getValue()));
//            vehicleType.getVehicleModel().getGeoModel().getDimension().setRear(Integer.parseInt(back.getValue()));
//            vehicleType.getVehicleModel().getGeoModel().getDimension().setLeft(Integer.parseInt(left.getValue()));
//            vehicleType.getVehicleModel().getGeoModel().getDimension().setRight(Integer.parseInt(right.getValue()));
//            vehicleType.getVehicleModel().getGeoModel().getDimension().setRadius(Integer.parseInt(radius.getValue()));
//        }
        vehicleAction.setActionState(ActionState.FINISHED);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemoryService.deleteSystemAction(vehicleAction, siteMemory);
        vehicleAction.setFinishTime(System.currentTimeMillis());
    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
