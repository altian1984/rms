package com.dao.task.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResumeTaskDTO {
    /**
     * 任务Id
     */
    private String taskId;
    /**
     * 小车唯一Id
     */
    private String vehicleCode;
    /**
     * 载具Code
     */
    private String loadCode;

    private String loadType;

    private String vehicleModel;
}
