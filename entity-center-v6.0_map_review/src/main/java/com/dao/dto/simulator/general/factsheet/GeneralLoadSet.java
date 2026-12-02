package com.dao.dto.simulator.general.factsheet;

import com.dao.dto.simulator.general.common.GeneralDimension;
import com.dao.dto.simulator.general.common.GeneralThetaPosition3D;
import lombok.Data;

import java.util.List;

/**
 * list of load-sets that can be handled by the AGV
 *
 * @author wallen
 * @date 2022/11/23 17:26
 */
@Data
public class GeneralLoadSet {
    /**
     * Unique name of the load set, e.g., DEFAULT, SET1, etc.
     */
    private String setName;
    /**
     * Type of load, e.g., EPAL, XLT1200, etc.
     */
    private String loadType;
    /**
     * List of load positions btw. load handling devices, this load-set is valid for.
     * If this parameter does not exist or is empty, this load-set is valid for all load handling devices on this AGV.
     */
    private List<String> loadPositions;
    /**
     * Bounding box reference as defined in parameter loads[] in state-message.
     */
    private GeneralThetaPosition3D boundingBoxReference;
    /**
     * Load dimensions as defined in parameter loads[] in state-message.
     */
    private GeneralDimension loadDimensions;
    /**
     * [kg], maximum weight of loadtype
     */
    private Float maxWeight;
    /**
     * [m], minimum allowed height for handling of this load-type and –weight
     * references to boundingBoxReference.
     */
    private Float minLoadhandlingHeight;
    /**
     * [m], maximum allowed height for handling of this load-type and –weight
     * references to boundingBoxReference.
     */
    private Float maxLoadhandlingHeight;
    /**
     * [m], minimum allowed depth for this loadtype and –weight
     * references to boundingBoxReference.
     */
    private Float minLoadhandlingDepth;
    /**
     * [m], maximum allowed depth for this loadtype and –weight
     * references to boundingBoxReference.
     */
    private Float maxLoadhandlingDepth;
    /**
     * [rad], minimum allowed tilt for this load-type and –weight.
     */
    private Float minLoadhandlingTilt;
    /**
     * [rad], maximum allowed tilt for this load-type and –weight.
     */
    private Float maxLoadhandlingTilt;
    /**
     * [m/s], maximum allowed speed for this loadtype and –weight.
     */
    private Float agvSpeedLimit;
    /**
     * [m/s²], maximum allowed acceleration for this load-type and –weight.
     */
    private Float agvAccelerationLimit;
    /**
     * [m/s²], maximum allowed deceleration for this load-type and –weight.
     */
    private Float agvDecelerationLimit;
    /**
     * [s], approx. time for picking up the load
     */
    private Float pickTime;
    /**
     * [s], approx. time for dropping the load.
     */
    private Float dropTime;
    private String description;
}
