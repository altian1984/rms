package com.dao.traffic.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author：altian
 * @date: 2023/11/30
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockLogRecordInfo {
    private String taskId;
    private String lockNodeId;
    private Integer lockNodeIndex;
    private long logTime = -1;
    Integer lockActionSequenceId;
    Integer lockSequenceId;
}
