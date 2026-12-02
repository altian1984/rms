package com.dao.webhook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoadChangePushDTO {
    /**
     * 任务Id
     */
    private String taskId;

    /**
     * 运单号
     */
    private String orderNumber;

    /**
     * 载具code
     */
    private String loadCode;

    /**
     * 载具类型
     */
    private String loadType;

    /**
     * 载具来源code
     */
    private String sourceCode;

    /**
     * 载具来源类型
     */
    private String sourceType;

    /**
     * 载具目标code
     */
    private String targetCode;

    /**
     * 载具目标类型
     */
    private String targetType;

    /**
     * 小车code
     */
    private String vehicleCode;

    /**
     * 小车类型
     */
    private String vehicleType;

    /**
     * 小车模版
     */
    private String vehicleModel;
}
