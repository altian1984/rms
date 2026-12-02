package com.dao.entity.simulator.model;

import lombok.Data;

import java.util.List;

/**
 * 导航类型
 *
 * @author wallen
 * @date 2023/4/26 13:44
 */
@Data
public class NavigationType extends ParameterBase {
    private List<ParameterString> value;
}
