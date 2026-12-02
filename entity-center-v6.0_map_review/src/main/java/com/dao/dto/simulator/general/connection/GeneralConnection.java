package com.dao.dto.simulator.general.connection;

import com.dao.common.general.GeneralConnectionStateConstant;
import com.dao.dto.simulator.general.common.GeneralBase;
import lombok.Data;

/**
 * connection message
 *
 * @author wallen
 * @date 2022/11/22 16:38
 */
@Data
public class GeneralConnection extends GeneralBase {
    /**
     * required
     * {@link GeneralConnectionStateConstant}
     */
    private String connectionState;
}
