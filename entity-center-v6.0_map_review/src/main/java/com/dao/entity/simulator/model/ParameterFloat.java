package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * @author wallen
 * @date 2023/4/26 11:43
 */
@Data
public class ParameterFloat extends ParameterBase {
    private Float value;
    /**
     * 参数单位
     */
    private String unit;
}
