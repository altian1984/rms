package com.dao.dto.simulator.general.state;

import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/24 15:24
 */
@Data
public class GeneralBatteryState {
    /**
     * State of Charge:
     * if AGV only provides values for good or bad battery levels, these will be indicated as 20% (bad) and 80% (good).
     * required
     */
    private Float batteryCharge;
    /**
     * V
     */
    private Float batteryVoltage;
    /**
     * Range: [0 .. 100]
     * State of Health.
     * %
     */
    private Integer batteryHealth;
    /**
     * “true”: charging in progress.
     * “false”: AGV is currently not charging.
     * required
     */
    private Boolean charging;
    /**
     * Range: [0 ... infinity)
     * Estimated reach with current State of Charge.
     * m
     */
    private Integer reach;
}
