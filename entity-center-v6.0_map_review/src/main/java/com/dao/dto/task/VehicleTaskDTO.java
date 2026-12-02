package com.dao.dto.task;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.status.VehicleStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

/**
 * @author：rifeng.wang
 * @date: 2022/3/16
 * RCS小车和任务的状态
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleTaskDTO extends VehicleBaseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;


    private String taskId;

    private VehicleStatus status;

    private TaskStatus taskStatus;

    private Integer logicId;

    private String taskStepId;

    private Integer step;

    private boolean sendFlag;

    private Integer pathIndex;

    private Integer actionIndex;

    private String action;

    private boolean isEmpty;

    private Integer currentCellId;

    private Integer direction;

    private Map<String,String> vehicle;

    private Short level;

    private String sendDesc;

    /**
     * 创建时间
     */
    private long timeStamp;

    private Integer x;

    private Integer y;

    private Integer palletSensor;

    private Integer functionOption;
}