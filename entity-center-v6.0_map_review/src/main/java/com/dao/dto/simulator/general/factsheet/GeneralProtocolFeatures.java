package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

import java.util.List;

/**
 * Supported features of VDA5050 protocol.
 *
 * @author wallen
 * @date 2022/11/23 16:26
 */
@Data
public class GeneralProtocolFeatures {
    /**
     * List of supported and/or required optional parameters
     * required
     */
    private List<GeneralOptionalParameters> optionalParameters;
    /**
     * List of all actions with parameters supported by this AGV. This includes standard actions specified in VDA5050 and manufacturer-specific actions.
     * required
     */
    private List<GeneralFactsheetAgvAction> agvActions;
}
