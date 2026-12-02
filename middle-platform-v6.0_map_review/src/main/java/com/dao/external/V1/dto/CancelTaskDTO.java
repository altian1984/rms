package com.dao.external.V1.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CancelTaskDTO {
    /**
     * 任务id
     */
    @NotBlank
    private String taskId;

    /**
     * 是否需要等待小车回复，不等待可能有撞车风险
     */
    private Boolean isWaitVehicleReply = true;

    /**
     * 是否只删除新建状态的任务
     */
    private Boolean isDeleteNew = true;
}
