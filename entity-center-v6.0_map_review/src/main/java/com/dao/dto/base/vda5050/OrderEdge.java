package com.dao.dto.base.vda5050;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.path.Event;
import com.dao.matrixMap.entity.Relation;
import lombok.*;
import org.springframework.util.CollectionUtils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author Jie.Tan
 * @date 2022/4/1 4:12 PM
 */
@Getter
@Setter
@EqualsAndHashCode(of = {"taskId","edgeId","sequenceId"}, callSuper = false)
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class OrderEdge implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "edgeId",name = "edgeId",desc = "起始导航码")
    String edgeId;
    @Program(code = "sequenceId",name = "sequenceId",desc = "路径步骤")
    Integer sequenceId;
    @Program(code = "edgeDescription",name = "edgeDescription",desc = "路径描述")
    String edgeDescription;
    @Program(code = "released",name = "released",desc = "是否锁中",type = ProgramConstant.BOOLEAN)
    Boolean released;
    ActionState actionState;
    @Program(code = "startNodeId",name = "startNodeId",desc = "起始导航码")
    String startNodeId;
    @Program(code = "endNodeId",name = "endNodeId",desc = "目标导航码")
    String endNodeId;
    @Program(code = "vehicleUniqueId",name = "vehicleUniqueId",desc = "小车唯一id")
    String vehicleUniqueId;
    /**
     * 单位:mm
     */
    @Program(code = "distance",name = "distance",desc = "距离",type = ProgramConstant.INTEGER)
    Integer distance = 1000;
    /**
     * 单位:m/s
     */
    @Program(code = "maxSpeed",name = "maxSpeed",desc = "最大速度",type = ProgramConstant.INTEGER)
    Float maxSpeed = 1.0F;
    /**
     * 单位:m/s2
     */
    @Program(code = "maxAcc",name = "maxSpeed",desc = "最大加速度",type = ProgramConstant.INTEGER)
    Float maxAcc = 1.0F;
    /**
     * 单位:m/s2
     */
    @Program(code = "maxDec",name = "maxSpeed",desc = "最大减速度",type = ProgramConstant.INTEGER)
    Float maxDec = 1.0F;
    @Program(code = "maxHeight",name = "maxHeight",desc = "最大高度",type = ProgramConstant.INTEGER)
    Float maxHeight;
    @Program(code = "minHeight",name = "minHeight",desc = "最小高度",type = ProgramConstant.INTEGER)
    Float minHeight;
    Float orientation;
    String orientationType;
    @Program(code = "direction",name = "direction",desc = "角度")
    String direction;
    @Program(code = "taskId",name = "taskId",desc = "任务id")
    String taskId;
    @Program(code = "relation",name = "relation",desc = "地图路径详情",type = ProgramConstant.OBJECT)
    Relation relation;
    Boolean rotationAllowed;
    //是否前进
    Boolean isForward = true;
    //是否不纠偏
    Boolean isGoDirect = false;
    //是否跟车
    Boolean isFollow = false;

    Float maxRotationSpeed;

    Float startSpeed; // 起始速度

    Float endSpeed; // 结束速度

    Trajectory trajectory;
    Float length;
    @Program(code = "actions",name = "actions",desc = "action数组",type = ProgramConstant.LIST)
    List<VehicleAction> actions;
    @Program(code = "finishTime",name = "finishTime",desc = "完成时间",type = ProgramConstant.INTEGER)
    long finishTime;
    /**
     * 开始时间
     */
    Long startTime;

//    Relation relation;
    /**
     * 事件，锁格暂停，等待点协议，等等非小车真实动作
     */
    @Program(code = "cellEventAction",name = "cellEventAction",desc = "action数组",type = ProgramConstant.MAP)
    Map<String, VehicleAction> cellEventAction;

    /**
     * 附加信息
     */
    @Program(code = "additional",name = "additional",desc = "任务路径附加信息",type = ProgramConstant.MAP)
    Map<String, Object> additional;

    /**
     * 任务路径锁格
     */
    @Program(code = "lockCells",name = "lockCells",desc = "任务路径锁格",type = ProgramConstant.LIST)
    List<LockCell> lockCells;

    double estimatedCost = 0; //预估耗时；秒
    long estimatedStartTime = 0; //预估开始时间；时间戳-毫秒
    long estimatedEndTime = 0; //预估结束时间；时间戳-毫秒

    double estimatedStartSpeed = 0; // 预估起始速度 m/s
    double estimatedEndSpeed = 0; // 预估结束速度 m/s

    /**
     * 添加事件动作
     *
     * @param action
     * @param params
     */
    public void addEventAction(String action, List<String> params) {
        if (this.cellEventAction==null){
            cellEventAction = new HashMap<>(3);
        }
        if (Event.Event.getCode().equals(action)){
            VehicleAction vehicleAction = cellEventAction.get(Event.Event.getCode());
            if (vehicleAction!=null){
//                List<String> actionParams = new ArrayList<>(vehicleAction.getParams());
//                vehicleAction.setParams(actionParams);
//
//                String eventTypes = actionParams.get(0);
//                actionParams.remove(0);
//                eventTypes = eventTypes + "-" + params.get(0);
//                actionParams.add(0,eventTypes);
                return;
            }
        }
        VehicleAction vehicleAction = new VehicleAction();
        vehicleAction.setActionId(action);
//        vehicleAction.setActionType(params);
        cellEventAction.put(action, vehicleAction);
    }

    /**
     * 添加小车动作
     *
     * @param action
     * @param params
     */
    public void addAction(String actionType, String action, List<ActionParameter> params, List<LockLevel> lockLevels, BlockingType blockType, AdapterType adapterType) {
        if (this.actions==null){
            actions = new ArrayList<>();
        }
        if (Event.Event.getCode().equals(action)){
            VehicleAction vehicleAction = cellEventAction.get(Event.Event.getCode());
            if (vehicleAction!=null){
//                List<String> actionParams = new ArrayList<>(vehicleAction.getParams());
//                vehicleAction.setParams(actionParams);
//
//                String eventTypes = actionParams.get(0);
//                actionParams.remove(0);
//                eventTypes = eventTypes + "-" + params.get(0);
//                actionParams.add(0,eventTypes);
                return;
            }
        }
        VehicleAction vehicleAction = new VehicleAction();
        vehicleAction.setActionId(action);
        vehicleAction.setActionType(actionType);
        vehicleAction.setActionParameters(params);
        vehicleAction.setLevels(lockLevels);
        vehicleAction.setBlockingType(blockType);
        vehicleAction.setSequenceId(actions.size());
        vehicleAction.setAdapterType(adapterType);
//        vehicleAction.setActionType(params);
        actions.add(vehicleAction);
    }

    public void addAction(VehicleAction vehicleAction) {
        if (this.actions==null){
            actions = new ArrayList<>();
        }
        List<VehicleAction> vehicleActions = actions.stream().filter(action -> vehicleAction.getActionType().equals(action.getActionType())).collect(Collectors.toList());
        if(CollectionUtils.isEmpty(vehicleActions)){
            vehicleAction.setSequenceId(actions.size());
            actions.add(vehicleAction);
        }else{
            int i = vehicleActions.get(0).getSequenceId();
            vehicleAction.setSequenceId(i);
            actions.set(i,vehicleAction);
        }

    }

    public void addAdditional(String key,Object value){
        if(additional == null){
            additional = new HashMap<>();
        }
        additional.put(key,value);
    }

    /**
     * 更新node状态
     *
     * @param actionState
     */
    public void updateEdgeStatus(ActionState actionState) {
        for (VehicleAction action : actions) {
            if (ActionState.FINISHED.equals(action.getActionState())) {
                continue;
            }
            action.setActionState(actionState);
            if (ActionState.FINISHED.equals(actionState)) {
                action.setFinishTime(System.currentTimeMillis());
            }
        }
        setActionState(actionState);
        if (ActionState.FINISHED.equals(actionState)) {
            setFinishTime(System.currentTimeMillis());
        }
    }
}
