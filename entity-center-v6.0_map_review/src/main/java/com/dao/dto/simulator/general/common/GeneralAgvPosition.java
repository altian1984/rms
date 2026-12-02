package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * Defines the position on a map in world coordinates. Each floor has its own map
 *
 * @author wallen
 * @date 2022/11/24 14:59
 */
@Data
public class GeneralAgvPosition extends GeneralThetaPosition2D {
    /**
     * required
     */
    private String mapId;
    private String mapDescription;
    /**
     * True: position is initialized. False: position is not initialized
     * required
     */
    private Boolean positionInitialized;
    /**
     * Range: [0.0 ... 1.0]
     * Describes the quality of the localization and therefore, can be used, e.g. by SLAM-AGV to describe, how accurate the current position information is.
     * 0.0: position unknown
     * 1.0: position known
     * Optional for vehicles, that cannot estimate their localization score.
     * Only for logging and visualization purposes.
     */
    private Float localizationScore;
    /**
     * Value for the deviation range of the position in meters.
     * Optional for vehicles that cannot estimate their deviation e.g. grid based localization.
     * Only for logging and visualization purposes
     * m
     */
    private Float deviationRange;

    private String currentNaviId;

}
