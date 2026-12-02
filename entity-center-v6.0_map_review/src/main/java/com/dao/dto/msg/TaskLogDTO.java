package com.dao.dto.msg;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 小车日志dto
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskLogDTO extends VehicleBaseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 已下发path
     */
    private Integer pathIndex;

    /**
     * 已下发的动作的index
     */
    private Integer actionIndex;

    /**
     * 当前小车已经执行的path
     */
    private Integer currentPathIndex;

    /**
     * 当前点已完成的动作
     */
    private List<String> finishActions;

    /**
     * 当前点未完成的动作
     */
    private List<String> unFinishActions;
}