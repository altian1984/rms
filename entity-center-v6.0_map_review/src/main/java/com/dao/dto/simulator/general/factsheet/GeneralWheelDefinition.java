package com.dao.dto.simulator.general.factsheet;

import com.dao.common.general.GeneralWheelTypeEnum;
import com.dao.dto.simulator.general.common.GeneralThetaPosition2D;
import lombok.Data;

/**
 * List of wheels, containing wheel arrangement and geometry.
 *
 * @author wallen
 * @date 2022/11/23 16:53
 */
@Data
public class GeneralWheelDefinition {
    /**
     * Wheel type
     * {@link GeneralWheelTypeEnum}
     * required
     */
    private String type;
    /**
     * "true": wheel is actively driven (de:angetrieben).
     * required
     */
    private Boolean isActiveDriven;
    /**
     * "true": wheel is actively steered (de: aktiv gelenkt)
     * required
     */
    private Boolean isActiveSteered;
    /**
     * required
     */
    private GeneralThetaPosition2D position;
    /**
     * [m], nominal diameter of wheel.
     * required
     */
    private Float diameter;
    /**
     * [m], nominal width of wheel.
     * required
     */
    private Float width;
    /**
     * [m], nominal displacement of the wheel’s center to the rotation point (necessary for caster wheels).
     * If the parameter is not defined, it is assumed to be 0.
     */
    private Float centerDisplacement;
    /**
     * Free-form text: can be used by the manufacturer to define constraints.
     */
    private String constraints;
}
