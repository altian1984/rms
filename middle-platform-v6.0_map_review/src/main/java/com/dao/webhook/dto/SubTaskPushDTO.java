package com.dao.webhook.dto;

import com.dao.entity.path.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubTaskPushDTO {
    /**
     * 子任务名称
     */
    private String subTaskName;

    /**
     * 子任务状态
     */
    private TaskStatus subTaskStatus;

    /**
     * 目标点
     */
    private String targetCell;

    /**
     * 载具code
     */
    private List<String> load;

    /**
     * 储位code
     */
    private List<String> storage;

    /**
     * 子任务更新时间
     */
    private LocalDateTime subTaskUpdateTime;
}
