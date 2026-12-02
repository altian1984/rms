package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 型号规格
 *
 * @author wallen
 * @date 2023/4/26 13:38
 */
@Data
public class TypeSpecificationValue{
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
     * 长轴距
     */
    private ParameterFloat longWheelbase;
    /**
     * 旋转半径
     */
    private ParameterFloat rotationRadius;
    /**
     * 操作模式
     */
    private OperatingMode operatingMode;
    /**
     * 运动方式
     */
    private AgvKinematic agvKinematic;
    /**
     * 电池电压/V
     */
    private ParameterFloat batteryVoltage;
    /**
     * 最大载重
     */
    private ParameterFloat maxLoadMass;
    /**
     * 定位方式
     */
    private LocalizationType localizationType;
    /**
     * 导航类型
     */
    private NavigationType navigationType;
    /**
     * 耗电速度（min/%）
     */
    private ParameterFloat consumePowerSpeed;
    /**
     * 充满电耗时（min）
     */
    private ParameterFloat chargePowerTime;
}
