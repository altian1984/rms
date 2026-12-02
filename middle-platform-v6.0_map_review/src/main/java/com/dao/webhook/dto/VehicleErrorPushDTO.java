package com.dao.webhook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleErrorPushDTO {
    private Integer siteId;
    /**
     * 任务Id
     */
    private String taskId;

    /**
     * 小车Id
     */
    private String vehicleCode;

    /**
     * 错误名称
     */
    private String errorName;

    /**
     * 错误内容
     */
    private String errorContent;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 错误时间
     */
    private long errorTime;

}
