package com.dao.dto.base.vda5050;

/**
 * @author Jie.Tan
 * @date 2022/4/28 10:37 AM
 */
public enum ActionState {
    //适配器已下发
    SENT,

    WAITING,
    /**
     * 适配器开始处理任务
     */
    INITIALIZING,
    /**
     * 已经发给小车
     */
    RUNNING,
    PAUSING,
    PAUSED,
    FINISHED,
    FAILED
}
