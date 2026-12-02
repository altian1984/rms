package com.dao.external.V2.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskSendDTO {
    /**
     * 任务id
     */
    private String taskId;
    /**
     * 自定义任务编码
     */
    private String customCode;
    /**
     * 运单号
     */
    private String customOrderCode;
    /**
     * 创建用户
     */
    private String createUser;
}
