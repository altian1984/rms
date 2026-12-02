package com.dao.dto.simulator.general.common;

import com.dao.dto.simulator.general.order.GeneralNodePosition;
import lombok.Data;

/**
 * nodes objects to be traversed for fulfilling the order.
 *
 * @author wallen
 * @date 2022/11/24 12:01
 */
@Data
public class GeneralNodeState {
    /**
     * required
     */
    private String nodeId;
    /**
     * Number to track the sequence of nodes and edges in an order and to simplify order updates.
     * The purpose is to distinguish between a node, which is passed more than once within one orderId.
     * The variable sequenceId runs across all nodes and edges of the same order and is reset when a new orderId is issued.
     * required
     */
    private Integer sequenceId;
    private String nodeDescription;
    /**
     * "true" indicates that the node is part of the base.
     * "false" indicates that the node is part of the horizon.
     * required
     */
    private Boolean released;
    /**
     * Optional for vehicle-types that do not require the node position (e.g., line-guided vehicles).
     */
    private GeneralNodePosition nodePosition;
}
