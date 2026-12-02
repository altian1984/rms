package com.dao.entity.simulator.model;

import lombok.Data;

import java.util.List;

/**
 * @author wallen
 * @date 2023/4/26 14:06
 */
@Data
public class LoadPosition extends ParameterBase {

    private List<ParameterString> value;
}
