package com.dao.charger.dto;

import com.dao.charger.entity.ChargingStrategyType;
import lombok.Data;

import java.util.List;

@Data
public class ChargerStatusDTO {
    /**
     * 充电策略绑定的类型
     */
    private String type;

    /**
     * 绑定类型的值
     */
    private List<String> values;

    /**
     * 当前的充电策略类型
     */
    private ChargingStrategyType chargingStrategyType;
}
