package com.dao.entity.simulator.model;

import lombok.Data;

import java.util.List;

/**
 * 动作参数
 *
 * @author wallen
 * @date 2023/4/26 13:56
 */
@Data
public class ActionParameter extends ParameterBase {
    private List<ActionParameterValue> value;
}
