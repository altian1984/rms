package com.dao.dto.task.vda5050;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Jie.Tan
 * @date 2022/4/28 11:00 AM
 */
@Data
@NoArgsConstructor
public class OrderEdgeState {
    String edgeId;
    Integer sequenceId;
    List<ActionInfo> actionInfo;
}
