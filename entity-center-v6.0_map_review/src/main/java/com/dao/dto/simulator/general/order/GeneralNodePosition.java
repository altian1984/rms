package com.dao.dto.simulator.general.order;

import com.dao.dto.simulator.general.common.GeneralThetaPosition2D;
import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/24 13:46
 */
@Data
public class GeneralNodePosition extends GeneralThetaPosition2D {
    /**
     * Indicates how exact an AGV has to drive over a node in order for it to count as traversed.
     * If = 0: no deviation is allowed (no deviation means within the normal tolerance of the AGV manufacturer).
     * If > 0: allowed deviation-radius in meters.
     * If the AGV passes a node within the deviation-radius, the node is considered to have been traversed.
     */
    private Float allowedDeviationXY;
    /**
     * Range: [0 ... Pi]
     * Indicates how big the deviation of theta angle can be.
     * The lowest acceptable angle is theta - allowedDeviationTheta and the highest acceptable angle is theta + allowedDeviationTheta.
     */
    private Float allowedDeviationTheta;
    /**
     * Unique identification of the map in which the position is referenced.
     * Each map has the same project specific global origin of coordinates.
     * When an AGV uses an elevator, e.g., leading from a departure floor to a target floor,
     * it will disappear off the map of the departure floor and spawn in the related lift node on the map of the target floor.
     * required
     */
    private String mapId;
    private String mapDescription;
}
