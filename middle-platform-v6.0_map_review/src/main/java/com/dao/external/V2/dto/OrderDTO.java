package com.dao.external.V2.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.path.TaskStatus;
import com.dao.util.DateUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDTO {

    /**
     * 订单编号
     */
    private String orderCode;

    /**
     * 订单id
     */
    private String orderId;

    /**
     * 载具编码
     */
    private String loadCode;

    /**
     * 订单状态
     */
    private TaskStatus orderStatus;

    /**
     * 优先级
     */
    private Integer priority = 5;

    /**
     * 批次号
     */
    private Long batchNumber;

    /**
     * 批次内顺序
     */
    private Long batchSortNumber;

    /**
     * 到点顺序
     */
    private Integer targetArrivalSequence;

    /**
     * 依赖批次
     */
    private Long depBatchNumber;

    /**
     * 任务id
     */
    private List<String> taskIds;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTime;

    /**
     * 起点
     */
    private String sourceLocationCode;

    /**
     * 起点类型
     */
    private String sourceLocationType;

    /**
     * 目标
     */
    private String targetLocationCode;

    /**
     * 目标类型
     */
    private String targetLocationType;
}
