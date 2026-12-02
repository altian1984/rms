package com.dao.dto.simulator.general.common;

import com.dao.dto.simulator.general.order.GeneralTrajectory;
import lombok.Data;

/**
 * edge objects to be traversed for fulfilling the order.
 *
 * @author wallen
 * @date 2022/11/24 12:01
 */
@Data
public class GeneralEdgeState {
    /**
     * required
     */
    private String edgeId;
    /**
     * Number to track the sequence of nodes and edges in an order and to simplify order updates.
     * The variable sequenceId runs across all nodes and edges of the same order and is reset when a new orderId is issued.
     * required
     */
    private Integer sequenceId;
    private String edgeDescription;
    /**
     * "true" indicates that the edge is part of the base.
     * "false" indicates that the edge is part of the horizon.
     * required
     */
    private Boolean released;
    /**
     * Trajectory JSON-object for this edge as a NURBS.
     * Defines the curve, on which the AGV should move between startNode and endNode.
     * Optional: Can be omitted, if AGV cannot process trajectories or if AGV plans its own trajectory
     */
    private GeneralTrajectory trajectory;
}
