package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

import java.util.List;

/**
 * Detailed definition of AGV geometry
 *
 * @author wallen
 * @date 2022/11/23 16:51
 */
@Data
public class GeneralAgvGeometry {
    /**
     * List of wheels, containing wheel arrangement and geometry.
     */
    private List<GeneralWheelDefinition> wheelDefinitions;
    /**
     * List of AGV-envelope curves in 2D (german:„Hüllkurven“),
     * e.g., the mechanical envelopes for unloaded and loaded state, the safety fields for different speed cases.
     */
    private List<GeneralEnvelopes2d> envelopes2d;
    /**
     * List of AGV-envelope curves in 3D (german: „Hüllkurven“).
     */
    private List<GeneralEnvelopes3d> envelopes3d;
}
