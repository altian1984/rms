package com.dao.dto.simulator.general.common;

import com.dao.common.general.GeneralActionTypeConstant;
import lombok.Data;

/**
 * @author Wallen
 * @date 2023/2/3 11:14
 */
@Data
public class GeneralActionBase {
    /**
     * Name of action as described in the first column of “Actions and Parameters”.
     * Identifies the function of the action.
     * {@link GeneralActionTypeConstant}
     * required
     */
    private String actionType;
    /**
     * Unique ID to identify the action and map them to the actionState in the state.
     * Suggestion: Use UUIDs.
     * required
     */
    private String actionId;
    private String actionDescription;
}
