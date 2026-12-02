package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

/**
 * These parameters specify the basic physical properties of the AGV
 *
 * @author wallen
 * @date 2022/11/22 18:51
 */
@Data
public class GeneralPhysicalParameters {
    /**
     * [m/s]Minimal controlled continuous speed of the AGV
     * required
     */
    private Float speedMin;
    /**
     * [m/s] Maximum speed of the AGV.
     * required
     */
    private Float speedMax;
    /**
     * [m/s²] Maximum acceleration with maximum load.
     * required
     */
    private Float accelerationMax;
    /**
     * [m/s²] Maximum deceleration with maximum load.
     * required
     */
    private Float decelerationMax;
    /**
     * [m]
     */
    private Float heightMin;
    /**
     * [m]
     * required
     */
    private Float heightMax;
    /**
     * [m]
     * required
     */
    private Float width;
    /**
     * [m]
     * required
     */
    private Float length;
    /**
     * 重车速度
     */
    private GeneralSpeedParameter heavySpeed;
    /**
     * 空车速度
     */
    private GeneralSpeedParameter emptySpeed;
    
    
    /**
     * 前进速度
     * additional
     */
    private Float forwardSpeed;
    /**
     * 前进曲线行走速度
     * additional
     */
    private Float forwardCurveSpeed;
    /**
     * 前进加速度
     * additional
     */
    private Float forwardAcceleration;
    /**
     * 倒退速度
     * additional
     */
    private Float backwardSpeed;
    /**
     * 倒退曲线行走速度
     * additional
     */
    private Float backwardCurveSpeed;
    /**
     * 倒退加速度
     * additional
     */
    private Float backwardAcceleration;
    /**
     * 原地旋转速度/度
     * additional
     */
    private Float turningAngleSpeed;
}
