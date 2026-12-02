package com.dao.entity.simulator.model;

import lombok.Data;

import java.util.List;

/**
 * 车辆模型列表
 *
 * @author wallen
 * @date 2023/4/26 11:48
 */
@Data
public class VehicleModel extends ParameterBase {
    private List<VehicleModelValue> value;
}
