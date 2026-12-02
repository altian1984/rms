package com.dao.scene.charger;

import com.dao.charger.entity.ChargingStrategy;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChargerMessage {

    private Boolean isFullCharger;

    private Boolean isManualCharge;

    private ChargingStrategy chargingStrategy;

    private String failedReason;
}
