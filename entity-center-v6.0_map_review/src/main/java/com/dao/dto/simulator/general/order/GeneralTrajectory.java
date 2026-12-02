package com.dao.dto.simulator.general.order;

import lombok.Data;

import java.util.List;

/**
 * @author wallen
 * @date 2022/11/24 14:13
 */
@Data
public class GeneralTrajectory {
    /**
     * Range: [1 ... infinity]
     * Defines the number of control points that influence any given point on the curve.
     * Increasing the degree increases continuity.
     * If not defined, the default value is 1.
     * required
     */

    private Float degree;
    /**
     * Range: [ 0.0 ... 1.0]
     * Sequence of parameter values that determines where and how the control points affect the NURBS curve.
     * knotVector has size of number of control points + degree + 1.
     * required
     */

    private List<Float> knotVector;
    /**
     * List of JSON controlPoint objects defining the control points of the NURBS, which includes the beginning and end point.
     * required
     */

    private List<GeneralControlPoint> controlPoints;
}
