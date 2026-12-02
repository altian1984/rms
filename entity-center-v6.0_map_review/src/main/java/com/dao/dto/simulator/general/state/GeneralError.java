package com.dao.dto.simulator.general.state;

import com.dao.common.general.GeneralErrorLevelEnum;
import lombok.Data;

import java.util.List;

/**
 * @author wallen
 * @date 2022/11/24 15:32
 */
@Data
public class GeneralError {
    /**
     * Type/name of error
     * required
     */
    private String errorType;
    /**
     * Array of references to identify the source of the error (e.g., headerId, orderId, actionId, etc.).
     */
    private List<GeneralReference> errorReferences;
    private String errorDescription;
    /**
     * required
     * {@link GeneralErrorLevelEnum}
     */
    private String errorLevel;
}
