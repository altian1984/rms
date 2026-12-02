package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 小车行走参数
 *
 * @author wallen
 * @date 2023/4/26 13:48
 */
@Data
public class PhysicalParameterValue{
    /**
     * 最小高度
     */
    private ParameterFloat heightMini;
    /**
     * 宽
     */
    private ParameterFloat width;
    /**
     * 长
     */
    private ParameterFloat length;
    /**
     * 前进速度
     */
    private ParameterFloat forwardSpeed;
    /**
     * 前进曲线行走速度
     */
    private ParameterFloat forwardCurveSpeed;
    /**
     * 前进加速度
     */
    private ParameterFloat forwardAcceleration;
    /**
     * 倒退速度
     */
    private ParameterFloat backwardSpeed;
    /**
     * 倒退曲线行走速度
     */
    private ParameterFloat backwardCurveSpeed;
    /**
     * 倒退加速度
     */
    private ParameterFloat backwardAcceleration;
    /**
     * 原地旋转速度
     */
    private ParameterFloat turningAngleSpeed;
}
