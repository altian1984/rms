package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

import java.util.List;

/**
 * Abstract specification of load capabilities.
 *
 * @author wallen
 * @date 2022/11/23 17:10
 */
@Data
public class GeneralLoadSpecification {
    /**
     * List of load positions / load handling devices.
     * This lists contains the valid values for the parameter “state.loads[].loadPosition” and for the action parameter “lhd” of the actions pick and drop.
     * If this list doesn’t exist or is empty, the AGV has no load handling device.
     * required
     */
    private List<String> loadPositions;
    /**
     * list of load-sets that can be handled by the AGV
     * required
     */
    private List<GeneralLoadSet> loadSets;
}
