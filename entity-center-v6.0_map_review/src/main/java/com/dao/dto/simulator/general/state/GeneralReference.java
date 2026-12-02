package com.dao.dto.simulator.general.state;

import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/24 15:41
 */
@Data
public class GeneralReference {
    /**
     * References the type of reference (e.g., headerId, orderId, actionId, etc.)
     * required
     */
    private String referenceKey;
    /**
     * References the value, which belongs to the reference key.
     * required
     */
    private String referenceValue;
}
