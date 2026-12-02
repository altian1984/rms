package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * The AGV velocity in vehicle coordinates.
 *
 * @author wallen
 * @date 2022/11/24 15:05
 */
@Data
public class GeneralVelocity {
    /**
     * The AVGs velocity in its x direction.
     * m/s
     */
    private Float vx;
    /**
     * The AVGs velocity in its y direction.
     * m/s
     */
    private Float vy;
    /**
     * The AVGs turning speed around its z axis.
     * Rad/s
     */
    private Float omega;
}
