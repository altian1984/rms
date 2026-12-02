package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 小车行走参数
 *
 * @author wallen
 * @date 2023/4/26 13:48
 */
@Data
public class PhysicalParameter extends ParameterBase {
    private PhysicalParameterValue value;
}
