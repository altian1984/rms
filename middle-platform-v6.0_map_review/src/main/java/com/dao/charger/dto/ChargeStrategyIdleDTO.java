package com.dao.charger.dto;

import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.entity.IdleHoursStrategy;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChargeStrategyIdleDTO {
    private ChargingStrategy chargingStrategy;

    private IdleHoursStrategy idleHoursStrategy;
}
