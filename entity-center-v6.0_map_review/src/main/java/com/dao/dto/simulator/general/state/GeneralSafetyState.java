package com.dao.dto.simulator.general.state;

import com.dao.common.general.GeneralEStopEnum;
import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/24 15:49
 */
@Data
public class GeneralSafetyState {
    /**
     * required
     * {@link GeneralEStopEnum}
     */
    private String eStop;
    /**
     * Protective field violation.
     * "true": field is violated
     * "false": field is not violated.
     * required
     */
    private Boolean fieldViolation;
}
