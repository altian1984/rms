package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

/**
 * Limits for length of identifiers, arrays, strings and similar in MQTT communication.
 *
 * @author wallen
 * @date 2022/11/23 09:46
 */
@Data
public class GeneralProtocolLimit {
    /**
     * Maximum lengths of strings.
     * required
     */
    private GeneralMaxStringLen maxStringLens;
    /**
     * Maximum lengths of arrays.
     * required
     */
    private GeneralMaxArrayLen maxArrayLens;
    /**
     * Timing information
     * required
     */
    private GeneralTiming timing;
}
