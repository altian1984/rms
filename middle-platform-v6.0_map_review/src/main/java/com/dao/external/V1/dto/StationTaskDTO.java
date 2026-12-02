package com.dao.external.V1.dto;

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
     * 任务状态
     */
    private TaskStatus taskStatus;
}
