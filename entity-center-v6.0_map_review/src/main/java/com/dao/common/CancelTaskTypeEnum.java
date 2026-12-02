package com.dao.common;

/**
 * @author Wallen
 * @date 2025/4/22 10:40
 */
public enum CancelTaskTypeEnum {
    /**
     * 立即
     */
    IMMEDIATELY,
    /**
     * 在点位上且不在执行动作
     */
    ON_NODE_NOT_IN_ACTION,
    /**
     * 完成已下发路径
     */
    FINISH_SENT_PATH
}
