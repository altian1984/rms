package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * @author wallen
 * @date 2023/4/26 11:43
 */
@Data
public class ParameterInteger extends ParameterBase {
    private Integer value;
    /**
     * 参数单位
     */
    private String unit;

}
