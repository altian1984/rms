package com.dao.external.V2.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.path.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubTaskDTO {
    /**
     *目标点编码
     */
    private String locationCode;

    /**
     * 载具
     */
    private List<String> loadCodes;

    /**
     * 储位
     */
    private List<String> storageCodes;

    /**
     * 任务状态
     * @see TaskStatus
     */
    private String taskStatus;

    /**
     * 开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    protected LocalDateTime createTime;

    /**
     * 结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    protected LocalDateTime updateTime;
}
