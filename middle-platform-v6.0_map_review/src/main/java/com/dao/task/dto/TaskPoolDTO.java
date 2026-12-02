package com.dao.task.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.path.TaskStatus;
import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskPoolDTO {
    @Id
    private String taskId;

    //外部code
    private String customTaskCode;

    private String customName;

    /**
     * 客户运单号
     */
    private String customOrderCode;

    /**
     * 当前执行任务的vehicleCode
     */
    private String currentVehicleCode;

    private List<String> canUseVehicles;

    /**
     * 小车类型
     */
    private String vehicleType;

    private String vehicleModel;

    /**
     * 小车名称
     */
    private String vehicleTypeName;

    /**
     * 可选项，当前任务关联的所需货物或货物地点
     */
    private List<String> loads;

    private String loadType;

    /**
     * 载具类型
     */
    private String loadTypeName;

    /**
     * 任务执行状态
     */
    private TaskStatus taskStatus;

    /**
     * 任务优先级
     */
    private Integer jobPriority = 5;

    /**
     * 最终目标点
     */
    private List<TargetLocation> targetLocation;

    /**
     * 是否有不能执行原因
     */
    private Boolean hasError = false;

    /**
     * 等待队列任务不能执行的原因
     */
    @Transient
    private String prepareFailedReason;

    /**
     * 等待队列任务不能执行的原因
     */
    @Transient
    private String prepareFailedReasonKey;

    /**
     * 等待队列任务不能执行的原因
     */
    @Transient
    private List<String> prepareFailedReasonParam;

    @Transient
    private Map<String, VehicleTaskPrepare> vehicleTaskPrepares;

    /**
     * 创建用户名
     */
    private String createdByUser;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "vehicleTaskCreateTime", direction = IndexDirection.DESCENDING)
    private LocalDateTime createTime;

    /**
     * 修改用户名
     */
    private String updatedByUser;

    /**
     * 修改时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "vehicleTaskUpdatetime", direction = IndexDirection.DESCENDING)
    private LocalDateTime updateTime;

    public void addTargetLocation(String actionCode,String targetLocation,boolean isRunning){
        if(this.targetLocation == null){
            this.targetLocation = new ArrayList<>();
        }
        TargetLocation t = new TargetLocation();
        t.setActionCode(actionCode);
        t.setRunning(isRunning);
        t.setTargetLocation(targetLocation);
        this.targetLocation.add(t);
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public class TargetLocation{
        String actionCode;
        String targetLocation;
        boolean isRunning = false;
    }
}
