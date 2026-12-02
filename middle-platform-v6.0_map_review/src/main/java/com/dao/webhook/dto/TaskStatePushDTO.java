package com.dao.webhook.dto;

import com.dao.entity.path.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskStatePushDTO {
    /**
     * 小车id
     */
    private String vehicleCode;

    /**
     * 目标点
     */
    //private List<Integer> targetCell;

    /**
     * 任务id
     */
    private String taskId;

    /**
     * 任务状态
     */
    private TaskStatus taskStatus;

    /**
     * 任务模版code
     */
    private String customCode;

    /**
     * 运单号
     */
    private String customOrderCode;
}
