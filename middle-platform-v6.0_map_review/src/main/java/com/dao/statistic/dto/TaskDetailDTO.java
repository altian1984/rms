package com.dao.statistic.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.path.TaskStatus;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskDetailDTO {
    /**
     * 任务名称
     */
    private String customName;

    /**
     * 任务状态
     */
    private TaskStatus taskStatus;

    /**
     * 任务剩余时间
     */
    private long taskTime;

    /**
     * 剩余距离
     */
    private Integer surplusDistance;

    /**
     * 是否堵车
     */
    private Boolean isBlocking;

    /**
     * 子任务目标点
     */
    private List<Integer> targetCells;

    /**
     * 载具id
     */
    private List<String> loads;

    /**
     * 载具类型,一个任务只可以做一个载具类型的任务
     */
    private String loadType;

    /**
     * 载具名称
     */
    private String loadTypeName;

    /**
     * 当前执行任务的vehicleCode
     */
    private String currentVehicleCode;

    /**
     * 小车类型
     */
    private String vehicleType;

    /**
     * 小车类型
     */
    private String vehicleModel;

    /**
     * 小车名称
     */
    private String vehicleTypeName;

    /**
     * 任务id
     */
    private String taskId;

    /**
     * 最终目标点
     */
    private String targetLocationId;

    /**
     * 运单号
     */
    private String customTaskCode;

    /**
     * 任务已执行时间
     */
    private int executionTime;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "vehicleTaskCreateTime", direction = IndexDirection.DESCENDING)
    private LocalDateTime createTime;

    /**
     * 创建用户名
     */
    private String createdByUser;
}
