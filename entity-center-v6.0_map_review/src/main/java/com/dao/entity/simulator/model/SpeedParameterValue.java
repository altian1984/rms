package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 小车行走参数
 *
 * @author wallen
 * @date 2023/4/26 13:48
 */
@Data
public class SpeedParameterValue {
    /**
     * 耗电速度（min/%）
     */
    private ParameterFloatFormula consumePowerSpeed;

    /**
     * 前进速度
     */
    private ParameterFloat forwardSpeed;
    /**
     * 前进加速度
     */
    private ParameterFloat forwardAcceleration;
    /**
     * 前进减速度
     */
    private ParameterFloat forwardDeceleration;

    /**
     * 前进曲线行走速度
     */
    private ParameterFloat forwardCurveSpeed;
    /**
     * 前进曲线行走加速度
     */
    private ParameterFloat forwardCurveAcceleration;
    /**
     * 前进曲线行走减速度
     */
    private ParameterFloat forwardCurveDeceleration;


    /**
     * 倒退速度
     */
    private ParameterFloat backwardSpeed;
    /**
     * 倒退加速度
     */
    private ParameterFloat backwardAcceleration;
    /**
     * 倒退减速度
     */
    private ParameterFloat backwardDeceleration;
    /**
     * 倒退曲线行走速度
     */
    private ParameterFloat backwardCurveSpeed;
    /**
     * 倒退曲线行走加速度
     */
    private ParameterFloat backwardCurveAcceleration;
    /**
     * 倒退曲线行走减速度
     */
    private ParameterFloat backwardCurveDeceleration;

    /**
     * 原地旋转速度
     */
    private ParameterFloat turningAngleSpeed;
    /**
     * 原地旋转加速度
     */
    private ParameterFloat turningAngleAcceleration;
    /**
     * 原地旋转减速度
     */
    private ParameterFloat turningAngleDeceleration;
}
