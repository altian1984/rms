package com.dao.dto.task.vda5050;

import lombok.Data;

/**
 * 任务步骤
 *
 * @author Jie.Tan
 * @date 2022/4/21 11:28 AM
 */
@Data
public class OrderStep {
    String nodeId;
    Integer sequenceId;
    String actionId;
    Integer actionSequenceId;
}
