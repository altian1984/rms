package com.dao.external.V2.dto;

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
public class TaskDTO {
    /**
     * 任务id
     */
    private String taskId;
    /**
     * 运单号
     */
    private String customTaskCode;

    /**
     * 自定义任务名称
     */
    private String customName;

    /**
     * 任务状态
     * @see TaskStatus
     */
    private String taskStatus;

    /**
     * 任务优先级
     */
    private Integer jobPriority = 5;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "vehicleTaskCreateTime", direction = IndexDirection.DESCENDING)
    private LocalDateTime createTime;

    /**
     * 完成时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "vehicleTaskUpdatetime", direction = IndexDirection.DESCENDING)
    private LocalDateTime updateTime;

    /**
     * 子任务
     */
    private List<SubTaskDTO> subTaskList;

    /**
     * 任务失败原因
     */
    private List<TaskFailedDTO> taskFailedReasonList;

}
