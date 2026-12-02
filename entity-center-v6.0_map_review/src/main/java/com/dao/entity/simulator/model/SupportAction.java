package com.dao.entity.simulator.model;

import lombok.Data;

import java.util.List;

/**
 * 支持的动作
 *
 * @author wallen
 * @date 2023/4/26 13:52
 */
@Data
public class SupportAction extends ParameterBase {
    private List<SupportActionValue> value;
}
