package com.dao.traffic.log;

import com.dao.entity.path.TaskStatus;
import com.dao.tasklog.LogLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author：altian
 * @date: 2020/7/30
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrafficLockRunningLogDTO {
    private Integer siteId;
    private String vehicleCode;
    private String vehicleUniqueId;
    private Integer cellId;
    private String taskId;
    private Integer stepId;
    private TaskStatus taskStatus;
    private List<String> loadIds;
    private LogLevel logLevel;
    private String detailFormat;
    private List<String> arguments;
    private String solution;
    /**
     * runningLogType类型翻译
     */
    private String runningLogTypeI18n;
    private Long logCreateTime = System.currentTimeMillis();
    private Long logUpdateTime;
}
