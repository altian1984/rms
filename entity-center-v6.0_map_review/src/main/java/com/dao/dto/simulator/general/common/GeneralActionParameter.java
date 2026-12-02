package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/30 10:39
 */
@Data
public class GeneralActionParameter {
    /**
     * required
     */
    private String key;
    /**
     * required
     */
    private Object value;
}
