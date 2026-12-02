package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

/**
 * Timing information
 *
 * @author wallen
 * @date 2022/11/23 16:22
 */
@Data
public class GeneralTiming {
    /**
     * [s], Minimum interval sending order messages to the AGV
     * required
     */
    private Float minOrderInterval;
    /**
     * [s], Minimum interval for sending state messages
     * required
     */
    private Float minStateInterval;
    /**
     * [s], Default interval for sending state messages, if not defined, the default value from the main document is used
     */
    private Float defaultStateInterval;
    /**
     * [s], Default interval for sending messages on visualization topic.
     */
    private Float visualizationInterval;
}
