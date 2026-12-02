package com.dao.dto.simulator.general.common;

import com.dao.common.general.GeneralBlockingTypeEnum;
import lombok.Data;

import java.util.List;

/**
 * @author wallen
 * @date 2022/11/24 13:53
 */
@Data
public class GeneralAction extends GeneralActionBase {
    /**
     * required
     * {@link GeneralBlockingTypeEnum}
     */
    private String blockingType;
    /**
     * Array of actionParameter-objects for the indicated action, e.g., deviceId, loadId, external Triggers.
     */
    private List<GeneralActionParameter> actionParameters;

    /**
     * 是否完成
     */
    private boolean isFinished = false;

    /**
     * 开始执行时间
     */
    private long startTime = -1;
}
