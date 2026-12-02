package com.dao.webhook.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.path.TaskStatus;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskDetailPushDTO {
    /**
     * 任务id
     */
    private String taskId;

    /**
     * 任务名称
     */
    private String customName;

    /**
     * 自定义任任务Code
     */
    private String customCode;

    /**
     * 运单号
     */
    private String customOrderCode;

    /**
     * 任务状态
     */
    private TaskStatus taskStatus;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTime;

    /**
     * 创建用户
     */
    private String createdByUser;

    /**
     * 更新用户
     */
    private String updatedByUser;

    /**
     * 小车类型
     */
    private String vehicleType;

    /**
     * 小车规格
     */
    private String vehicleModel;

    /**
     * 小车id
     */
    private String currentVehicleCode;

    /**
     * 载具类型
     */
    private String loadType;

    /**
     * 载具code
     */
    private List<String> loads;

    /**
     * 子任务
     */
    private List<SubTaskPushDTO> subTaskList;
}
