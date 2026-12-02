package com.dao.external.V2.dto;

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
     * 小车编码
     */
    private String vehicleCode;

    /**
     * 小车类型
     */
    private String vehicleModel;

    /**
     * 载具编码
     */
    private String loadCode;

    /**
     * 载具类型
     */
    private String loadType;

}
