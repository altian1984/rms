package com.dao.dto.base.vda5050;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.BaseAction;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.lock.Point;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

import java.io.Serializable;
import java.util.*;

/**
 * @author Jie.Tan
 * @date 2022/4/1 4:41 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Program(code = "action", name = "action", desc = "动作信息", type = ProgramConstant.OBJECT)
public class VehicleAction extends BaseAction implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * {@link ActionType}
     */
    @Program(code = "actionType", name = "actionType", desc = "动作类型")
    String actionType; //
    @Program(code = "actionId", name = "actionId", desc = "动作id")
    String actionId; // A0
    @Program(code = "actionDescription", name = "actionDescription", desc = "动作描述")
    String actionDescription; // "行驶"
    @Program(code = "sequenceId", name = "sequenceId", desc = "动作步骤", type = ProgramConstant.INTEGER)
    Integer sequenceId;


    List<LockLevel> levels = new LinkedList<>(); // 需要旋转的层级。


    Map<LockLevel, LockAngle> levelAngle = new HashMap<>(); //层级旋转的角度


    Map<LockLevel, LockCell> lockLevelMap = new HashMap<>(); //当前动作层级lockcell

    Dimension tfCell;
    //    Enum {NOTE, SOFT, HARD}:
//    "NONE"- allows driving and other actions;
//    "SOFT"- allows other actions, but not driving;
//    "HARD"- is the only allowed action at that time.
    BlockingType blockingType;
    @Program(code = "released", name = "released", desc = "是否锁中", type = ProgramConstant.BOOLEAN)
    boolean released;
    @Program(code = "releaseTime", name = "releaseTime", desc = "锁中时间", type = ProgramConstant.INTEGER)
    long releaseTime;
    ActionState actionState;
    //     Enum {VEHICLE, SYSTEM, DEVICE}:
//     "VEHICLE"- VEHICLE Adapter actions;
//     "SYSTEM"- VEHICLE Adapter actions;
//     "DEVICE"- DEVICE Adapter actions;
    @Program(code = "adapterType", name = "adapterType", desc = "动作主要类型")
    AdapterType adapterType;
    Boolean isReadOnly = false; //用户是否只读
    Boolean isUserVisible = true;//用户是否可见
    String deviceId; //设备id 设备动作专用
    String deviceType; //设备类型
    String deviceName; //设备名称
    ArriveStatus timing; //
    @Program(code = "actionParameters", name = "actionParameters", desc = "actionParameter数组", type = ProgramConstant.LIST)
    List<ActionParameter> actionParameters;
    @Program(code = "otherInfo", name = "otherInfo", desc = "动作附加信息", type = ProgramConstant.MAP)
    Map<String, String> otherInfo = new HashMap<>();
    ExecuteParam executeParams;
    @Program(code = "vehicleType", name = "vehicleType", desc = "小车类型code")
    String vehicleType;
    @Program(code = "vehicleModel", name = "vehicleModel", desc = "小车规格code")
    String vehicleModel;
    String operateType;//操作类型 add/update/delete/param
    Integer loadAngle;//载具位姿
    String updateActionId;//更换动作
    @Program(code = "finishTime", name = "finishTime", desc = "动作完成时间", type = ProgramConstant.INTEGER)
    long finishTime;
    @Program(code = "startTime", name = "startTime", desc = "动作开始时间", type = ProgramConstant.INTEGER)
    long startTime;
    /**
     * 发送给小车时间
     */
    private long responseTime;

    // 执行时间
    long executeTime;

    Integer priority;

    @Program(code = "vehicleUniqueId", name = "vehicleUniqueId", desc = "小车唯一id")
    String vehicleUniqueId; //小车唯一Id

    Integer multiSpeed = 1;

    Boolean isCommon = true;

    /**
     * 是否更新预估时间
     */
    boolean updateEstimatedCost = false;

    public void setEstimatedCost(double estimatedCost) {
        this.updateEstimatedCost = true;
        this.estimatedCost = estimatedCost;
    }

    double estimatedCost = 0; //预估耗时；秒
    long estimatedStartTime = 0; //预估时间；时间戳-毫秒
    long estimatedEndTime = 0; //预估时间；时间戳-毫秒


    Map<String, Object> sendInfo = new HashMap<>();
    @Program(code = "additional", name = "additional", desc = "动作信息", type = ProgramConstant.MAP)
    Map<String, Object> additional = new HashMap<>();

    public void setReleaseTime(long time) {
        if (this.releaseTime > 0) {

        } else {
            this.releaseTime = time;
        }
    }

    public void addLockLevel(LockLevel lockLevel) {
        if (this.levels == null) {
            this.levels = new ArrayList<>();
        }
        this.levels.add(lockLevel);
    }

    public void addLockCell(LockLevel lockLevel, LockCell lockCell) {
        if (this.lockLevelMap == null) {
            this.lockLevelMap = new HashMap<>();
        }
        this.lockLevelMap.put(lockLevel, lockCell);
    }

    /**
     * 深拷贝方法
     *
     * @param originAction
     * @return
     */
    public VehicleAction copyVehicleAction(VehicleAction originAction) {
        VehicleAction vehicleAction = new VehicleAction();
        vehicleAction.setTargetId(originAction.getTargetId());
        vehicleAction.setTargetMethodType(originAction.getTargetMethodType());
        vehicleAction.setActionType(originAction.getActionType());
        vehicleAction.setActionId(originAction.getActionId());
        vehicleAction.setActionDescription(originAction.getActionDescription());
        vehicleAction.setSequenceId(originAction.getSequenceId());
        if (originAction.getLevels() != null) {
            vehicleAction.setLevels(new LinkedList<>(originAction.getLevels()));
        }
        if (originAction.getLevelAngle() != null) {
            Map<LockLevel, LockAngle> levelAngle = new HashMap<>();
            for (Map.Entry<LockLevel, LockAngle> entry : originAction.getLevelAngle().entrySet()) {
                LockAngle value = entry.getValue();
                if (value != null) {
                    Dimension dimension = null;
                    if (value.getDimension() != null) {
                        dimension = new Dimension(value.getDimension().getFront(), value.getDimension().getRear(),
                                value.getDimension().getLeft(), value.getDimension().getRight(),
                                value.getDimension().getRadius(), value.getDimension().getHeight());
                    }
                    LockAngle lockAngle = new LockAngle(value.getUniqueId(), value.getType(),
                            value.getAngle(), dimension, value.getTargetAngle(), value.getArriveBoxType());
                    levelAngle.put(entry.getKey(), lockAngle);
                }
            }
            vehicleAction.setLevelAngle(levelAngle);
        }
        if (originAction.getLockLevelMap() != null) {
            Map<LockLevel, LockCell> lockLevelMap = new HashMap<>();
            for (Map.Entry<LockLevel, LockCell> entry : originAction.getLockLevelMap().entrySet()) {
                LockCell value = entry.getValue();
                if (value != null) {
                    LockCell lockCell = value.copyLockCell(value);
                    lockLevelMap.put(entry.getKey(), lockCell);
                }
            }
            vehicleAction.setLockLevelMap(lockLevelMap);
        }
        vehicleAction.setBlockingType(originAction.getBlockingType());
        vehicleAction.setReleased(originAction.released);
        vehicleAction.setReleaseTime(originAction.getReleaseTime());
        vehicleAction.setActionState(originAction.getActionState());
        vehicleAction.setAdapterType(originAction.getAdapterType());
        vehicleAction.setIsReadOnly(originAction.getIsReadOnly());
        vehicleAction.setIsUserVisible(originAction.getIsUserVisible());
        vehicleAction.setDeviceId(originAction.getDeviceId());
        vehicleAction.setDeviceName(originAction.getDeviceName());
        vehicleAction.setDeviceType(originAction.getDeviceType());
        vehicleAction.setTiming(originAction.getTiming());
        if (!CollectionUtils.isEmpty(originAction.getActionParameters())) {
            List<ActionParameter> actionParameterList = new ArrayList<>();
            for (ActionParameter originParam : originAction.getActionParameters()) {
                ActionParameter actionParameter = new ActionParameter();
                actionParameter.setUniqueId(originParam.getUniqueId());
                actionParameter.setKey(originParam.getKey());
                actionParameter.setValue(originParam.getValue());
                actionParameter.setValueDataType(originParam.getValueDataType());
                actionParameter.setDescription(originParam.getDescription());
                actionParameter.setIsOptional(originParam.getIsOptional());
                actionParameter.setIsReadOnly(originParam.getIsReadOnly());
                actionParameter.setIsSupportVariable(originParam.getIsSupportVariable());
                actionParameter.setName(originParam.getName());
                actionParameter.setCode(originParam.getCode());
                if (null != originParam.getOptions()) {
                    actionParameter.setOptions(new HashMap<>(originParam.getOptions()));
                }
                actionParameterList.add(actionParameter);
            }
            vehicleAction.setActionParameters(actionParameterList);

        }
        if (null != originAction.getOtherInfo()) {
            vehicleAction.setOtherInfo(new HashMap<>(originAction.getOtherInfo()));
        }
        if (null != originAction.getExecuteParams()) {
            ExecuteParam executeParam = new ExecuteParam();
            executeParam.setHasLoad(originAction.getExecuteParams().getHasLoad());
            if (!CollectionUtils.isEmpty(originAction.getExecuteParams().getLoadGroups())) {
                List<String> loadGroups = new ArrayList<>(originAction.getExecuteParams().getLoadGroups());
                executeParam.setLoadGroups(loadGroups);
            }
            if (!CollectionUtils.isEmpty(originAction.getExecuteParams().getCustomTaskCodes())) {
                List<String> customTaskCodes = new ArrayList<>(originAction.getExecuteParams().getCustomTaskCodes());
                executeParam.setCustomTaskCodes(customTaskCodes);
            }
            if (!CollectionUtils.isEmpty(originAction.getExecuteParams().getCustomTaskParams())) {
                Map<String, Map<String, List<String>>> customTaskParams = new HashMap<>();
                for (Map.Entry<String, Map<String, List<String>>> originEntry : originAction.getExecuteParams().getCustomTaskParams().entrySet()) {
                    String key = originEntry.getKey();
                    Map<String, List<String>> value = originEntry.getValue();
                    Map<String, List<String>> customTaskParam = new HashMap<>();
                    if (null != value) {
                        for (Map.Entry<String, List<String>> valueEntry : value.entrySet()) {
                            String valueEntryKey = valueEntry.getKey();
                            List<String> valueList = valueEntry.getValue();

                            List<String> copyList;
                            if (null == valueList) {
                                copyList = null;
                            } else {
                                copyList = new ArrayList<>(valueList);
                            }
                            customTaskParam.put(valueEntryKey, copyList);
                        }

                    } else {
                        customTaskParam = null;
                    }
                    customTaskParams.put(key, customTaskParam);
                }
                executeParam.setCustomTaskParams(customTaskParams);
            }
            executeParam.setIsEndLocation(executeParam.getIsEndLocation());
            executeParam.setLocationId(executeParam.getLocationId());
            vehicleAction.setExecuteParams(executeParam);
            vehicleAction.setExecuteParams(executeParams);
        }
        vehicleAction.setVehicleType(originAction.getVehicleType());
//        vehicleAction.setVehicleAdapter(originAction.getVehicleAdapter());
        vehicleAction.setOperateType(originAction.getOperateType());
        vehicleAction.setLoadAngle(originAction.getLoadAngle());
        vehicleAction.setUpdateActionId(originAction.getUpdateActionId());
        vehicleAction.setFinishTime(originAction.getFinishTime());
        vehicleAction.setStartTime(originAction.getStartTime());
        vehicleAction.setResponseTime(originAction.getResponseTime());
        vehicleAction.setExecuteTime(originAction.getExecuteTime());
        vehicleAction.setPriority(originAction.getPriority());
        vehicleAction.setVehicleUniqueId(originAction.getVehicleUniqueId());
        vehicleAction.setIsCommon(originAction.getIsCommon());
        vehicleAction.setSendInfo(originAction.getSendInfo());
        vehicleAction.setAdditional(originAction.getAdditional());
        return vehicleAction;
    }

    public void setOtherInfo(Map<String,String> otherInfos){
        if(otherInfos != null){
            if(this.otherInfo != null){
                this.otherInfo.putAll(otherInfos);
            }else{
                this.otherInfo = otherInfos;
            }
        }
    }

    public void setLevelAngleByLockCells(Map<LockLevel,LockCell> lockCells){
        this.levelAngle = new HashMap<>();
        if(!CollectionUtils.isEmpty(lockCells)){
            for(Map.Entry<LockLevel,LockCell> lockCellEntry : lockCells.entrySet()){
                LockCell lockCell = lockCellEntry.getValue();
                LockAngle lockAngle = new LockAngle();
                lockAngle.setUniqueId(lockCell.getUniqueId());
                lockAngle.setArriveBoxType(lockCell.getBoxType());
                this.levelAngle.put(lockCellEntry.getKey(),lockAngle);
            }
        }
    }
}
