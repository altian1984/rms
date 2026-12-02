package com.dao.dto.simulator.general.order;

import com.dao.common.general.GeneralOrientationTypeEnum;
import com.dao.dto.simulator.general.common.GeneralAction;
import com.dao.dto.simulator.general.common.GeneralEdgeState;
import lombok.Data;

import java.util.List;

/**
 * edge objects to be traversed for fulfilling the order.
 *
 * @author wallen
 * @date 2022/11/24 12:01
 */
@Data
public class GeneralOrderEdge extends GeneralEdgeState {
    /**
     * required
     */
    private String startNodeId;
    /**
     * required
     */
    private String endNodeId;
    /**
     * Permitted maximum speed on the edge. Speed is defined by the fastest measurement of the vehicle.
     * m/s
     */
    private Float maxSpeed;
    /**
     * Permitted maximum height of the vehicle, including the load, on edge.
     * m
     */
    private Float maxHeight;
    /**
     * Permitted minimal height of the load handling device on the edge.
     * m
     */
    private Float minHeight;
    /**
     * Orientation of the AGV on the edge. The value orientationType defines if it has to be interpreted relative
     * to the global project specific map coordinate system or tangential to the edge.
     * In case of interpreted tangential to the edge 0.0 = forwards and PI = backwards.
     * Example: orientation Pi/2 rad will lead to a rotation of 90 degrees.
     * If AGV starts in different orientation, rotate the vehicle on the edge to the desired orientation if rotationAllowed is set to “true”.
     * If rotationAllowed is “false", rotate before entering the edge.
     * If that is not possible, reject the order.
     * If no trajectory is defined, apply the rotation to the direct path between the two connecting nodes of the edge.
     * If a trajectory is defined for the edge, apply the orientation to the trajectory.
     * rad
     */
    private Float orientation;
    /**
     * If not defined, the default value is "TANGENTIAL".
     * {@link GeneralOrientationTypeEnum}
     */
    private String orientationType;
    /**
     * Sets direction at junctions for line-guided or wire-guided vehicles, to be defined initially (vehicle-individual).
     * Examples: left, right, straight, 433MHz.
     */
    private String direction;
    /**
     * “true”: rotation is allowed on the edge.
     * “false”: rotation is not allowed on the edge.
     * Optional: No limit, if not set.
     */
    private Boolean rotationAllowed;
    /**
     * Maximum rotation speed
     * Optional: No limit, if not set
     */
    private Float maxRotationSpeed;
    /**
     * Length of the path from startNode to endNode
     * Optional: This value is used by line-guided AGVs to decrease their speed before reaching a stop position.
     * m
     */
    private Float length;
    /**
     * Array of action objects with detailed information.
     */
    private List<GeneralAction> actions;
}
