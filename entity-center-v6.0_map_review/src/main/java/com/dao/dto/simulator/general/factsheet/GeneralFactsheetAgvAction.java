package com.dao.dto.simulator.general.factsheet;

import com.dao.common.general.GeneralActionScopeEnum;
import com.dao.common.general.GeneralActionTypeConstant;
import com.dao.common.general.GeneralBlockingTypeEnum;
import lombok.Data;

import java.util.List;

/**
 * List of all actions with parameters supported by this AGV. This includes standard actions specified in VDA5050 and manufacturer-specific actions.
 *
 * @author wallen
 * @date 2022/11/23 16:34
 */
@Data
public class GeneralFactsheetAgvAction {
    /**
     * Unique actionType corresponding to action.actionType.
     * {@link GeneralActionTypeConstant}
     * required
     */
    private String actionType;
    /**
     * Free-form text: description of the action.
     */
    private String actionDescription;
    /**
     * 阻塞类型
     * additional
     * {@link GeneralBlockingTypeEnum}
     */
    private String blockingType;
    /**
     * List of allowed scopes for using this action-type.
     * {@link GeneralActionScopeEnum}
     * required
     */
    private List<String> actionScopes;
    /**
     * List of parameters If not defined, the action has no parameters
     */
    private List<GeneralFactsheetActionParameter> actionParameters;
    /**
     * Free-form text: description of the resultDescription
     */
    private String resultDescription;
}
