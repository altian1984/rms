package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

/**
 * 速度参数
 *
 * @author wallen
 * @date 2023/5/9 09:38
 */
@Data
public class GeneralSpeedParameter {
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
