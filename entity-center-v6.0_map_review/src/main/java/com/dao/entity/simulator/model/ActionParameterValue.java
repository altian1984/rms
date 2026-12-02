package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * @author wallen
 * @date 2023/4/26 13:58
 */
@Data
public class ActionParameterValue  extends ParameterBase {
    private String value;
    private String dataType;
    private Boolean required;
    /**
     * 参数单位
     */
    private String unit;
    /**
     * 时间补偿值
     */
    private Integer timeOffset;
    /**
     * 补偿值单位
     */
    private String offsetUnit;
    /**
     * 参数类型
     */
    private String type;
    /**
     * 公式
     */
    private Object formula;
}
