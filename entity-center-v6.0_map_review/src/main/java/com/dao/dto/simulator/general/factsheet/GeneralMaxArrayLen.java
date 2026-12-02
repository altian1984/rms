package com.dao.dto.simulator.general.factsheet;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * Maximum lengths of arrays.
 *
 * @author wallen
 * @date 2022/11/23 09:57
 */
@Data
public class GeneralMaxArrayLen {
    @JsonProperty("order.nodes")
    private Integer orderNodes;
    @JsonProperty("order.edges")
    private Integer orderEdges;
    @JsonProperty("node.actions")
    private Integer nodeActions;
    @JsonProperty("edge.actions")
    private Integer edgeActions;
    @JsonProperty("actions.actionsParameters")
    private Integer actionsActionsParameters;
    @JsonProperty("instantActions")
    private Integer instantActions;
    @JsonProperty("trajectory.knotVector")
    private Integer trajectoryKnotVector;
    @JsonProperty("trajectory.controlPoints")
    private Integer trajectoryControlPoints;
    /**
     * Maximum number of nodeStates sent by the AGV, maximum number of nodes in base of AGV.
     */
    @JsonProperty("state.nodeStates")
    private Integer stateNodeStates;
    /**
     * Maximum number of edgeStates sent by the AGV, maximum number of edges in base of AGV.
     */
    @JsonProperty("state.edgeStates")
    private Integer stateEdgeStates;
    @JsonProperty("state.loads")
    private Integer stateLoads;
    @JsonProperty("state.actionStates ")
    private Integer stateActionStates ;
    @JsonProperty("state.errors ")
    private Integer stateErrors ;
    @JsonProperty("state.information")
    private Integer stateInformation;
    @JsonProperty("error.errorReferences")
    private Integer errorErrorReferences;
    @JsonProperty("information.infoReferences")
    private Integer informationInfoReferences;
}
