package com.dao.dto.simulator.general.order;

import com.dao.dto.simulator.general.common.GeneralAction;
import com.dao.dto.simulator.general.common.GeneralNodeState;
import lombok.Data;

import java.util.List;

/**
 * nodes objects to be traversed for fulfilling the order.
 *
 * @author wallen
 * @date 2022/11/24 12:01
 */
@Data
public class GeneralOrderNode extends GeneralNodeState {
    /**
     * Array of actions to be executed on a node.
     * Empty array, if no actions required.
     */
    private List<GeneralAction> actions;
}
