package com.dao.entity.model;

import lombok.Data;

/**
 * 车辆模型中速度参数
 *
 * @author Wallen
 * @date 2025/4/24 15:27
 */
@Data
public class VehicleModelSpeedParameter {
    /**
     * 加速度（m/s2）
     */
    private Float accelerateSpeed;
    /**
     * 减速度（m/s2）
     */
    private Float decelerateSpeed;
    /**
     * 最大车速（m/s）-空车-直线-前进
     */
    private Double emptyStraightForwardMaxSpeed;
    /**
     * 最大车速（m/s）-空车-直线-倒退
     */
    private Double emptyStraightBackwardMaxSpeed;
    /**
     * 最大车速（m/s）-空车-曲线-前进
     */
    private Double emptyCurveForwardMaxSpeed;
    /**
     * 最大车速（m/s）-空车-曲线-倒退
     */
    private Double emptyCurveBackwardMaxSpeed;
    /**
     * 最大车速（m/s）-重车-直线-前进
     */
    private Double heavyStraightForwardMaxSpeed;
    /**
     * 最大车速（m/s）-重车-直线-倒退
     */
    private Double heavyStraightBackwardMaxSpeed;
    /**
     * 最大车速（m/s）-重车-曲线-前进
     */
    private Double heavyCurveForwardMaxSpeed;
    /**
     * 最大车速（m/s）-重车-曲线-倒退
     */
    private Double heavyCurveBackwardMaxSpeed;
}
