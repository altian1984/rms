package com.dao.dto.msg;


import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.Data;

import java.util.Map;

@Data
public class VehicleNoChangeDTO extends VehicleBaseDTO {
    @Program(code = "taskId",name = "taskId",desc = "任务id")
    private String taskId;
    @Program(code = "vehicleUniqueId",name = "vehicleUniqueId",desc = "小车唯一id")
    private String vehicleUniqueId;

    @Program(code = "specifyRecalculationLocationId",name = "specifyRecalculationLocationId",desc = "指定的重算点位")
    private String specifyRecalculationLocationId;
    @Program(code = "specifyRecalculationDirection",name = "specifyRecalculationDirection",desc = "指定的重算点位角度",type = ProgramConstant.INTEGER)
    private Integer specifyRecalculationDirection;

    @Program(code = "currentLocationId",name = "currentLocationId",desc = "触发重算点位")
    private String currentLocationId;
    @Program(code = "nextLocationId",name = "nextLocationId",desc = "触发重算下一个点位")
    private String nextLocationId;
    @Program(code = "nextCellLockedFlag",name = "nextCellLockedFlag",desc = "下一个点位是否锁中",type = ProgramConstant.BOOLEAN)
    private Boolean nextCellLockedFlag = false;//下个点是否锁格成功 true成功
    @Program(code = "isBlockNextCell",name = "isBlockNextCell",desc = "下一个点位是否需要block",type = ProgramConstant.BOOLEAN)
    private Boolean isBlockNextCell = false;
    @Program(code = "currentDirection",name = "currentDirection",desc = "触发重算小车角度",type = ProgramConstant.INTEGER)
    private Integer currentDirection;
    @Program(code = "currentNDirection",name = "currentNDirection",desc = "触发重算小车导航角度",type = ProgramConstant.INTEGER)
    private Integer currentNDirection;
    private Boolean needReloadPath = false;
    private Boolean isAck;
    @Program(code = "avoidLocationId",name = "avoidLocationId",desc = "计算路径时必经点位",type = ProgramConstant.INTEGER)
    private String avoidLocationId = null;
    private Integer nodeSequenceId;
    private Map<String, Integer> emptyRunVehicles = null;

    /**
     * 下发次数
     */
    private Integer orderUpdateId;

    public String getCurrentLocationId() {
        return currentLocationId;
    }

    public void setCurrentLocationId(String currentLocationId) {
        this.currentLocationId = currentLocationId;
    }

    public VehicleNoChangeDTO() {
    }

    public VehicleNoChangeDTO(String taskId) {
        this.taskId = taskId;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public Boolean getNextCellLockedFlag() {
        return nextCellLockedFlag;
    }

    public void setNextCellLockedFlag(Boolean nextCellLockedFlag) {
        this.nextCellLockedFlag = nextCellLockedFlag;
    }

    public String getNextLocationId() {
        return nextLocationId;
    }

    public void setNextLocationId(String nextLocationId) {
        this.nextLocationId = nextLocationId;
    }
}
