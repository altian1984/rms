package com.dao.task.dto;

import lombok.Data;

@Data
public class QuickTaskQuantityDTO {
    /**
     * 等待的任务数量
     */
    private Integer pipelineTasks;

    /**
     * 执行中的任务数量
     */
    private Integer executeTasks;
}
