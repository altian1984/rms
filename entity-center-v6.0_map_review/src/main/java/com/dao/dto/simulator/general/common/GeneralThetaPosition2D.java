package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/23 16:57
 */
@Data
public class GeneralThetaPosition2D extends GeneralPosition2d {
    /**
     * [rad], orientation of wheel in AGV-coordinate system Necessary for fixed wheels.
     * Range: [-Pi ... Pi]
     * required
     */
    private Float theta;
}
