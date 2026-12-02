package com.dao.dto.task;


import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.entity.path.PathAction;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author：wangrifeng
 * @date: 2020/3/24
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PathActionTaskDTO extends VehicleBaseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    //private Integer siteId;

    //private String vehicleCode;

    private String taskId;

    private Integer step;

    private String taskStepId;

    private List<PathAction> pathActions;

    private boolean sendFlag;

    private Integer startIndex;

    private Integer startActionIndex;

    private Integer endIndex;

    // 值位Null 改点动作都可以执行， 值>=0表示改点动作可以执行到规定位置，值位-1表示改点动作目前不能执行
    private Integer endActionIndex;

    private long timeStamp;

}
