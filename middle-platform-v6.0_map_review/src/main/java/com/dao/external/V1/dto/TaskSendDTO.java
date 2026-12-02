package com.dao.external.V1.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskSendDTO {
    private String taskId;
    private String customCode;
    private String orderCode;
    /**
     * 创建用户
     */
    private String createCode;
}
