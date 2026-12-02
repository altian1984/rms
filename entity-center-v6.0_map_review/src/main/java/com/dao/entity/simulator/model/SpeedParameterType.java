package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 速度参数
 *
 * @author wallen
 * @date 2023/4/26 13:48
 */
@Data
public class SpeedParameterType{
    /**
     * 充电速度
     */
    private ParameterFloatFormula chargingSpeed;
    private SpeedParameterTypeValue empty;
    private SpeedParameterTypeValue heavy;
}
