package com.dao.external.V1.dto;

import lombok.Data;

@Data
public class TaskFailedDTO {
    /**
     * 小车编码
     */
    private String vehicleUniqueId;

    /**
     * 失败原因
     */
    private String taskFailedReason;
}
