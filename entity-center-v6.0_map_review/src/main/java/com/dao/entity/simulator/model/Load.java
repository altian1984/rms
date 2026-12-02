package com.dao.entity.simulator.model;

import lombok.Data;

import java.util.List;

/**
 * 载具
 *
 * @author wallen
 * @date 2023/4/26 14:01
 */
@Data
public class Load extends ParameterBase {
    private List<LoadValue> value;
}
