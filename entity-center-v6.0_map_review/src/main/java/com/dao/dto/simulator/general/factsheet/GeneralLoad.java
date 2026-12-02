package com.dao.dto.simulator.general.factsheet;

import com.dao.dto.simulator.general.common.GeneralDimension;
import com.dao.dto.simulator.general.common.GeneralThetaPosition3D;
import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/23 17:35
 */
@Data
public class GeneralLoad {
    /**
     * Unique identification number of the load (e.g., barcode or RFID).
     * Empty field, if the AGV can identify the load, but didn’t identify the load yet.
     * Optional, if the AGV cannot identify the load.
     */
    private String loadId;
    private String loadType;
    /**
     * Indicates, which load handling/carrying unit of the AGV is used, e.g., in case the AGV has multiple spots/positions to carry loads.
     * For example: “front”, “back”, “positionC1”, etc.
     * Optional for vehicles with only one loadPosition
     */
    private String loadPosition;
    /**
     * Point of reference for the location of the bounding box.
     * The point of reference is always the center of the bounding box’s bottom surface (at height = 0) and is described in coordinates of the AGV’s coordinate system.
     */
    private GeneralThetaPosition3D boundingBoxReference;
    /**
     * Dimensions of the load´s bounding box in meters.
     */
    private GeneralDimension loadDimensions;
    /**
     * Range: [0.0 ... infinity) Absolute weight of the load measured in kg.
     */
    private Float weight;
}
