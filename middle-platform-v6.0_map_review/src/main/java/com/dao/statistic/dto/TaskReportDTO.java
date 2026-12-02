package com.dao.statistic.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskReportDTO {
    private Integer siteId;

    /**
     * 任务类型
     */
    private String taskType;

    /**
     * 自定义任务code
     */
    private String customTaskCode;

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 目标点
     */
    private List<Integer> targetCellId;

    /**
     * 平均码数
     */
    private float averageYards = 0;

    /**
     * 平均耗时
     */
    private float averageTimeConsumer = 0;

    /**
     * 平均释放时间
     */
    private float averageReleaseTime = 0;

    /**
     * 平均距离
     */
    private float averageDistance = 0;

    /**
     * 平均转弯次数
     */
    private float averageTurnSize = 0;

    /**
     * 平均重算次数
     */
    private float averageNoChangeSize = 0;

    /**
     * 平均充电时间
     */
    private float averageChargerTime = 0;

    /**
     * 平均充电电量
     */
    private float averageChargerCapacity = 0;

    /**
     * 平均货架旋转次数
     */
    private float averagePodRotateSize = 0;

    /**
     * 平均等待时间
     */
    private float averageWaitTime = 0;

    /**
     * 平均排队时间
     */
    private float averageQueueTime = 0;

    private Integer count = 0;
}
