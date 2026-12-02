package com.dao.dto.base.vda5050;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author Jie.Tan
 * @date 2022/4/1 5:15 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Trajectory implements Serializable {

    private static final long serialVersionUID = 1L;
    Float degree;
    // Range: [ 0.0 ... 1.0]
    //Sequence of parameter values that determines where and how the control points affect the NURBS curve.
    //knotVector has size of number of control points + degree + 1.
    Float[] knotVector;
    // List of JSON controlPoint objects defining the control points of the NURBS, which includes the beginning and end point.
    List<ControlPoint> controlPoints;
}
