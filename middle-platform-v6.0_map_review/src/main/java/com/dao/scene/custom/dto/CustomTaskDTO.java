package com.dao.scene.custom.dto;


import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
public class CustomTaskDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * 区域id
     */
    private Integer siteId;

    /**
     * 自定义任务code
     */
    @NotBlank
    private String code;

    /**
     * 运单号
     */
    private String orderId;

    /**
     * 创建用户
     */
    private String createCode;

    /**
     * 任务链路
     */
    private List<String> createLink;

    /**
     * 外部订单号
     */
    private String customOrderCode;

    private String item;

    /**
     * 参数
     */
    @NotBlank
    private Map<String,Object> params;

    private String triggerId;

    private String taskId;

    private Integer currentStep;

    private Map<String, Object> actualTarget;

    /**
     * 任务切换小车的上一个任务id
     */
    private String lastTaskId;

    /**
     *
     */
    private boolean isNeedCatch = true;

    private boolean isFullCharger = false;

    private String chargingStrategyId;

    private String relationTaskId;

    private String relationFinishTaskId;

    private Integer relationTaskStep;

    private Integer priority;
}
