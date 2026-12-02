package com.dao.entity.simulator.model;

import lombok.Data;

import java.util.List;

/**
 * 动作范围
 *
 * @author wallen
 * @date 2023/4/26 13:55
 */
@Data
public class ActionScope extends ParameterBase {
    private List<ParameterString> value;
}
