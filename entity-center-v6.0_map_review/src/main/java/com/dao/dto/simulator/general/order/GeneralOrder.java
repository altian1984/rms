package com.dao.dto.simulator.general.order;

import com.dao.dto.simulator.general.common.GeneralBase;
import lombok.Data;

import java.util.List;

/**
 * @author wallen
 * @date 2022/11/24 11:58
 */
@Data
public class GeneralOrder extends GeneralBase {
    /**
     * required
     */
    private String orderId;
    /**
     * required
     */
    private Integer orderUpdateId;
    /**
     * Unique identifier of the zone set, that the AGV has to use for navigation or that was used by master control for planning.
     * Optional: Some master control systems do not use zones.
     * Some AGV do not understand zones. Do not add to message, if no zones are used.
     */
    private String zoneSetId;
    /**
     * Array of nodes objects to be traversed for fulfilling the order.
     * One node is enough for a valid order.
     * Leave edge list empty for that case.
     * required
     */
    private List<GeneralOrderNode> nodes;
    /**
     * Array of edge objects to be traversed for fulfilling the order.
     * One node is enough for a valid order.
     * Leave edge list empty for that case.
     * required
     */
    private List<GeneralOrderEdge> edges;
}
