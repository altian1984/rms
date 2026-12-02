package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 参数公式类型
 *
 * @author wallen
 * @date 2023/4/26 11:43
 */
@Data
public class ParameterFloatFormula extends ParameterFloat {
    /**
     * 参数类型
     */
    private String type;
    /**
     * 公式
     */
    private Object formula;
}
