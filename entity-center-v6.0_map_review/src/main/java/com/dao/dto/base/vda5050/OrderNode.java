package com.dao.dto.base.vda5050;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.lock.Point;
import com.dao.entity.path.Event;
import com.dao.matrixMap.entity.Relation;
import lombok.*;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * @author Jie.Tan
 * @date 2022/4/1 4:12 PM
 */
@Getter
@Setter
@EqualsAndHashCode(of = {"taskId","nodeId","sequenceId","taskActionCode"}, callSuper = false)
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class OrderNode implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * 对应naviId（小车上报的点位）
     */
    @Program(code = "nodeId",name = "nodeId",desc = "地图点位导航码")
    String nodeId;
    /**
     * 同一个任务中，按顺序递增
     */
    @Program(code = "sequenceId",name = "sequenceId",desc = "步骤id",type = ProgramConstant.INTEGER)
    Integer sequenceId;
    @Program(code = "nextSequenceId",name = "nextSequenceId",desc = "下一个步骤id",type = ProgramConstant.INTEGER)
    Integer nextSequenceId;
    @Program(code = "nodeDescription",name = "nodeDescription",desc = "当前节点描述")
    String nodeDescription;
    @Transient
    @Program(code = "vehicleUniqueId",name = "vehicleUniqueId",desc = "小车唯一id")
    String vehicleUniqueId;
    @Transient
    @Program(code = "taskId",name = "taskId",desc = "任务id")
    String taskId;
    @Transient
    @Program(code = "taskActionCode",name = "taskActionCode",desc = "任务节点code")
    String taskActionCode;
    @Program(code = "released",name = "released",desc = "是否锁中",type = ProgramConstant.BOOLEAN)
    boolean released;//锁住的就是TRUE
    @Program(code = "releaseLock",name = "releaseLock",desc = "release锁",type = ProgramConstant.BOOLEAN)
    boolean releaseLock = false; // release锁
    AtomicLong releaseLockViewTime = new AtomicLong(0); // 锁的查看时间
    @Program(code = "releaseTime",name = "releaseTime",desc = "锁中时间",type = ProgramConstant.INTEGER)
    long releaseTime;
    @Program(code = "atTime",name = "releaseTime",desc = "到达时间",type = ProgramConstant.INTEGER)
    long atTime;
    ActionState actionState;//点位所有动作完成，点位也完成
    @Program(code = "nodePosition",name = "nodePosition",desc = "点位信息",type = ProgramConstant.OBJECT)
    NodePosition nodePosition;
    /**
     * 小车入点角度
     */
    @Program(code = "angle",name = "angle",desc = "小车到点角度",type = ProgramConstant.INTEGER)
    Integer angle;
    @Program(code = "nAngle",name = "nAngle",desc = "小车到点导航角度",type = ProgramConstant.INTEGER)
    Integer nAngle;
    /**
     * 车头方向（如果接下来线路要倒着走，那么车头方向和线路方向相反）
     */
    @Program(code = "targetAngle",name = "targetAngle",desc = "小车在点位目标角度",type = ProgramConstant.INTEGER)
    Integer targetAngle;
    @Program(code = "targetNAngle",name = "targetNAngle",desc = "小车在点位目标导航角度",type = ProgramConstant.INTEGER)
    Integer targetNAngle;
    @Program(code = "finalAngle",name = "finalAngle",desc = "任务最终小车角度",type = ProgramConstant.INTEGER)
    Integer finalAngle;//小车最终的方向

    Map<LockLevel, Integer> otherLevelAngle; // 其他层级到点


    Map<LockLevel, LockCell> otherLevelLock;//其他层级到点

    Dimension arriveLock;//到达点位期望锁格

    Dimension leaveLock;//离开点位期望锁格

    Integer lockSequenceId;

    Map<LockLevel, LockCell> otherLevelTargetLock; // 其他层级目标
    boolean slowActionFlag = false; // 暂停锁格,等待点位动作全部完成
    boolean canSkipCell = true; //可跳过点
    Boolean isTurnWith = false; //是否协同转弯
    @Transient
    @Program(code = "mapId",name = "mapId",desc = "地图id")
    String mapId;
    @Program(code = "scopeCode",name = "scopeCode",desc = "地图路线code")
    String scopeCode;
    @Program(code = "actions",name = "actions",desc = "action数组",type = ProgramConstant.LIST)
    List<VehicleAction> actions = new ArrayList<>();
    @Program(code = "startTime",name = "startTime",desc = "节点开始时间",type = ProgramConstant.INTEGER)
    long startTime;
    @Program(code = "responseTime",name = "responseTime",desc = "节点回复时间",type = ProgramConstant.INTEGER)
    long responseTime;
    @Program(code = "runTime",name = "runTime",desc = "节点运行时间",type = ProgramConstant.INTEGER)
    long runTime;
    @Program(code = "finishTime",name = "finishTime",desc = "节点完成时间",type = ProgramConstant.INTEGER)
    long finishTime;
    @Program(code = "lastRelation",name = "lastRelation",desc = "上一个路线",type = ProgramConstant.OBJECT)
    Relation lastRelation;

    NodePosition nextNodePosition;
    /**
     * 逻辑区ID
     */
    @Program(code = "areaCode",name = "areaCode",desc = "地图逻辑区")
    private String areaCode;
    /**
     * 事件，锁格暂停，等待点协议，等等非小车真实动作
     */
    @Program(code = "cellEventAction",name = "cellEventAction",desc = "action数组",type = ProgramConstant.LIST)
    Map<String, VehicleAction> cellEventAction = new HashMap<>();

    @Program(code = "additional",name = "additional",desc = "节点附加信息",type = ProgramConstant.MAP)
    Map<String, Object> additional = new HashMap<>();

    double estimatedCost = 0; //预估耗时；秒
    long estimatedStartTime = 0; //预估开始时间；时间戳-毫秒
    long estimatedEndTime = 0; //预估结束时间；时间戳-毫秒

    double estimatedSpeed = 0; // 预估车辆在点位的速度，单位 m/s。 如果车辆在点位停留，数值应该为0；如果不停留，是其经过的速度。

    /**
     * 添加事件动作
     *
     * @param action
     * @param params
     */
    public void addEventAction(String action, List<ActionParameter> params) {
        if (this.cellEventAction==null){
            cellEventAction = new HashMap<>(3);
        }
        VehicleAction vehicleAction = new VehicleAction();
        vehicleAction.setActionId(action);
        vehicleAction.setActionType(action);
        vehicleAction.setActionParameters(params);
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
        vehicleAction.setAdapterType(adapterType);
//        vehicleAction.setActionType(params);
        addAction(vehicleAction);
    }

    public void addAction(VehicleAction vehicleAction) {
        if (this.actions==null){
            actions = new ArrayList<>();
        }
        vehicleAction.setSequenceId(actions.size());
        actions.add(vehicleAction);
    }

    public void addLockCell(LockCell lockCell){
        if(this.otherLevelLock == null){
            this.otherLevelLock = new HashMap<>();
        }
        this.otherLevelLock.put(lockCell.getLockLevel(),lockCell);
    }

    public void addLockCells(Map<LockLevel, LockCell> lockCell){
        if(this.otherLevelLock == null){
            this.otherLevelLock = new HashMap<>();
        }
        this.otherLevelLock.putAll(lockCell);
    }

    public void addTargetLockCell(LockCell lockCell){
        if(this.otherLevelTargetLock == null){
            this.otherLevelTargetLock = new HashMap<>();
        }
        this.otherLevelTargetLock.put(lockCell.getLockLevel(),lockCell);
    }

    public void addTargetLockCells(Map<LockLevel, LockCell> lockCell){
        if(this.otherLevelTargetLock == null){
            this.otherLevelTargetLock = new HashMap<>();
        }
        this.otherLevelTargetLock.putAll(lockCell);
    }

    public void setReleaseTime(long time){
        if(this.releaseTime > 0){

        }else{
            this.releaseTime = time;
        }
    }

    /**
     * 更新node状态
     *
     * @param actionState
     */
    public void updateNodeStatus(ActionState actionState) {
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
