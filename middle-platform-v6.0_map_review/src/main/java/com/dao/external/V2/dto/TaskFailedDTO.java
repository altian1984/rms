package com.dao.external.V2.dto;

import lombok.Data;

@Data
public class TaskFailedDTO {
    /**
     * 小车编码
     */
    private String vehicleCode;

    /**
     * 失败原因
     */
    private String taskFailedReason;
}
