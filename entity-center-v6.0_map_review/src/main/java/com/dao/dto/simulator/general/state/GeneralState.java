package com.dao.dto.simulator.general.state;

import com.dao.common.general.GeneralOperatingModeEnum;
import com.dao.dto.simulator.general.common.*;
import com.dao.dto.simulator.general.factsheet.GeneralLoad;
import lombok.Data;

import java.util.List;

/**
 * all encompassing state of the AGV
 *
 * @author wallen
 * @date 2022/11/24 14:35
 */
@Data
public class GeneralState extends GeneralBase {
    /**
     * Unique order identification of the current order or the previous finished order.
     * The orderId is kept until a new order is received. Empty string ("") if no previous orderId is available.
     * required
     */
    private String orderId;
    /**
     * Order Update Identification to identify that an order update has been accepted by the AGV.
     * "0" if no previous orderUpdateId is available.
     * required
     */
    private Integer orderUpdateId;
    /**
     * Unique ID of the zone set that the AGV currently uses for path planning.
     * Must be the same as the one used in the order, otherwise the AGV is to reject the order.
     * Optional: If the AGV does not use zones, this field can be omitted.
     */
    private String zoneSetId;
    /**
     * nodeID of last reached node or, if AGV is currently on a node, current node (e.g., "node7"). Empty string ("") if no lastNodeId is available.
     * required
     */
    private String lastNodeId;
    /**
     * SequenceId of the last reached node or, if the AGV is currently on a node, sequenceId of current node.
     * "0" if no lastNodeSequenceId is available.
     * required
     */
    private Integer lastNodeSequenceId;
    /**
     * Array of nodeState-Objects, that need to be traversed for fulfilling the order (empty list if idle)
     * required
     */
    private List<GeneralNodeState> nodeStates;
    /**
     * Array of edgeState-Objects, that need to be traversed for fulfilling the order (empty list if idle)
     * required
     */
    private List<GeneralEdgeState> edgeStates;
    /**
     * Defines the position on a map in world coordinates. Each floor has its own map
     */
    private GeneralAgvPosition agvPosition;
    /**
     * The AGV velocity in vehicle coordinates.
     */
    private GeneralVelocity velocity;
    /**
     * Loads, that are currently handled by the AGV.
     * Optional: If AGV cannot determine load state, leave the array out of the state.
     * If the AGV can determine the load state, but the array is empty, the AGV is considered unloaded.
     */
    private List<GeneralLoad> loads;
    /**
     * True: indicates that the AGV is driving and/or rotating. Other movements of the AGV (e.g., lift movements) are not included here.
     * False: indicates that the AGV is neither driving nor rotating
     * required
     */
    private Boolean driving;
    /**
     * True: AGV is currently in a paused state, either because of the push of a physical button on the AGV or because of an instantAction. The AGV can resume the order.
     * False: The AGV is currently not in a paused state.
     */
    private Boolean paused;
    /**
     * True: AGV is almost at the end of the base and will reduce speed if no new base is transmitted. Trigger for master control to send new base
     * False: no base update required.
     */
    private Boolean newBaseRequest;
    /**
     * Used by line guided vehicles to indicate the distance it has been driving past the "lastNodeId".
     * Distance is in meters.
     */
    private Float distanceSinceLastNode;
    /**
     * Contains a list of the current actions and the actions which are yet to be finished.
     * This may include actions from previous nodes that are still in progress When an action is completed,
     * an updated state message is published with actionStatus set to finished and if applicable with the corresponding resultDescription.
     * The actionStates are kept until a new order is received.
     * required
     */
    private List<GeneralActionState> actionStates;
    /**
     * Contains all battery-related information.
     * required
     */
    private GeneralBatteryState batteryState;
    /**
     * required
     * {@link GeneralOperatingModeEnum}
     */
    private String operatingMode;
    /**
     * Array of error-objects.
     * All active errors of the AGV should be in the list.
     * An empty array indicates that the AGV has no active errors.
     * required
     */
    private List<GeneralError> errors;
    /**
     * Array of info-objects.
     * An empty array indicates, that the AGV has no information.
     * This should only be used for visualization or debugging – it must not be used for logic in master control.
     */
    private List<GeneralInformation> information;
    /**
     * Contains all safety-related information.
     * required
     */
    private GeneralSafetyState safetyState;
}
