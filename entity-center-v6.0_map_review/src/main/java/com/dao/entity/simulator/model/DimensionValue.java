package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 载具尺寸
 *
 * @author wallen
 * @date 2023/4/26 14:04
 */
@Data
public class DimensionValue extends ParameterBase {
    private ParameterFloat height;
    private ParameterFloat width;
    private ParameterFloat length;
}
