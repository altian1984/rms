package com.dao.external.V1.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CancelTaskResponseDTO {
    /**
     * 任务Id
     */
    private String taskId;

    /**
     * 任务是否取消成功
     */
    private Boolean isSuccess;
}
