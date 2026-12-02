package com.dao.dto.simulator.general.factsheet;

import com.dao.dto.simulator.general.common.GeneralPosition2d;
import lombok.Data;

import java.util.List;

/**
 * List of AGV-envelope curves in 2D (german:„Hüllkurven“),
 * e.g., the mechanical envelopes for unloaded and loaded state, the safety fields for different speed cases.
 *
 * @author wallen
 * @date 2022/11/23 16:53
 */
@Data
public class GeneralEnvelopes2d {
    /**
     * Name of the envelope curve set.
     * required
     */
    private String set;
    /**
     * Envelope curve as a x/y-polygon polygon is assumed as closed and must be non-self-intersecting.
     * required
     */
    private List<GeneralPosition2d> polygonPoints;
    private String description;
}
