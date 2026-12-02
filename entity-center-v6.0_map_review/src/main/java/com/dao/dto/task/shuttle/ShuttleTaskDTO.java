package com.dao.dto.task.shuttle;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.dto.base.vda5050.ActionState;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author Jie.Tan
 * @date 2023/3/30 3:47 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShuttleTaskDTO extends VehicleBaseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    ShuttleTaskType shuttleTaskType;

    private String taskId;

    private ActionState actionState;

    int row;
    int column;
    int layer;

}
