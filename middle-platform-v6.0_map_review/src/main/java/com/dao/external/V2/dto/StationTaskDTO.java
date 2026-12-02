package com.dao.external.V2.dto;

import com.dao.entity.path.TaskStatus;
import lombok.Data;

import java.util.List;

@Data
public class StationTaskDTO {
    /**
     * 载具编码
     */
    private List<String> loadCodes;

    /**
     * 小车编码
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

    /**
     * 任务状态
     */
    private TaskStatus taskStatus;
}
