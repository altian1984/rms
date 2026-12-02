package com.dao.webhook.dto;

import com.dao.alert.entity.AlertType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertMessagePushDTO {
    private Integer siteId;

    /**
     * 告警类型
     */
    private AlertType alertType;

    /**
     * 告警错误码
     */
    private String errorCode;

    /**
     * 告警名称
     */
    private String errorName;

    /**
     * 告警内容
     */
    private String errorContent;

    /**
     * 小车Code
     */
    private String vehicleCode;

    /**
     * 任务id
     */
    private String taskId;

    /**
     * 上报时间
     */
    private long reportTime;//最近上报时间
}
