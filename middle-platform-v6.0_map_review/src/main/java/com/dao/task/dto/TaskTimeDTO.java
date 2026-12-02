package com.dao.task.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskTimeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String targetLocationId;

    private String vehicleCode;

    private Long taskNeedTime;

    private Long taskAllTime;

    private String taskType;

    /**
     * 子任务的步数
     */
    private Integer step;
}
