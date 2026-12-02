package com.dao.dto.task.vda5050;

import com.dao.dto.base.vda5050.ActionState;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/4/28 10:36 AM
 */
@Data
@NoArgsConstructor
public class ActionInfo {

    String actionId;
    Integer sequenceId;
    ActionState actionState;
}
