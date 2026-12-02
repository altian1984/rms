package com.dao.task.dto;

import lombok.Data;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/1/1
 */

@Data
public class TaskStatusChangeDTO {
    /**
     * 区域id
     */
    private Integer siteId;

    /**
     * 小车id
     */
    private String vehicleCode;

    /**
     * 小车类型
     */
    private String vehicleType;

    /**
     * 小车类型
     */
    private String vehicleModel;

    /**
     * 当前agv所在点位
     */
    private String currentLocationId;

    /**
     * 电量
     */
    private Float battery;

    /**
     * 任务目标点位
     */
    private String targetLocationId;

    /**
     * 当前子任务步数
     */
    private Integer currentStepId;

    /**
     * 任务类型
     */
    private String taskType;

    /**
     * 是否释放
     */
    private Boolean isReleased;

    /**
     * 任务id
     */
    private String taskId;

    /**
     * 任务状态
     */
    private String taskStatus;

    /**
     * 货架id
     */
    private List<String> loads;

    /**
     * 货架方向
     */
    private Integer loadAngle;
}
