package com.dao.dto.simulator.general.factsheet;

import com.dao.common.general.GeneralSupportEnum;
import lombok.Data;

/**
 * supported and/or required optional parameters.
 * Optional parameters, that are not listed here, are assumed to be not supported by the AGV.
 *
 * @author wallen
 * @date 2022/11/23 16:29
 */
@Data
public class GeneralOptionalParameters {
    /**
     * Full name of optional parameter, e.g. “order.nodes.nodePosition.allowedDeviationTheta”.
     * required
     */
    private String parameter;
    /**
     * Type of support for the optional parameter
     * {@link GeneralSupportEnum}
     * required
     */
    private String support;
    /**
     * Free-form text: description of optional parameter, e.g.:
     * Reason, why the optional parameter direction’ is necessary for this AGV-type and which values it can contain.
     * The parameter ‘nodeMarker’ must contain unsigned interger-numbers only.
     * NURBS-Support is limited to straight lines and circle segments.
     */
    private String description;
}
