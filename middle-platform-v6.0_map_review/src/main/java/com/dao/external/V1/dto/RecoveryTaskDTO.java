package com.dao.external.V1.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class RecoveryTaskDTO {
    /**
     * 任务id
     */
    @NotBlank
    private String taskId;

    /**
     * 小车id
     */
    private String vehicleCode;

    /**
     * 小车模型
     */
    private String vehicleModel;

    /**
     * 载具code
     */
    private String loadCode;

    /**
     * 载具类型
     */
    private String loadType;

}
