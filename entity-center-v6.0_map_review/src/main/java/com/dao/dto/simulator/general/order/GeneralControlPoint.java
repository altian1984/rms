package com.dao.dto.simulator.general.order;

import com.dao.dto.simulator.general.common.GeneralPosition2d;
import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/24 14:12
 */
@Data
public class GeneralControlPoint extends GeneralPosition2d {
    /**
     * Range: (0 ... infinity)
     * The weight, with which this control point pulls on the curve.
     * When not defined, the default will be 1.0.
     */
    private Float weight;
}
