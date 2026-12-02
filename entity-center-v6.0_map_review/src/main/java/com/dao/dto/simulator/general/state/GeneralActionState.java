package com.dao.dto.simulator.general.state;

import com.dao.common.general.GeneralActionStatusEnum;
import com.dao.dto.simulator.general.common.GeneralActionBase;
import lombok.Data;

/**
 * Contains a list of the current actions and the actions which are yet to be finished.
 * This may include actions from previous nodes that are still in progress When an action is completed,
 * an updated state message is published with actionStatus set to finished and if applicable with the corresponding resultDescription.
 * The actionStates are kept until a new order is received.
 *
 * @author wallen
 * @date 2022/11/24 15:17
 */
@Data
public class GeneralActionState extends GeneralActionBase {
    /**
     * required
     * {@link GeneralActionStatusEnum}
     */
    private String actionStatus;
    private String resultDescription;
}
