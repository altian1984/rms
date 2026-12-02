package com.dao.common.general;

/**
 * 阻塞类型
 *
 * @author wallen
 * @date 2022/11/21 18:13
 */
public enum GeneralBlockingTypeEnum {
    /**
     * Action can be executed in parallel with other actions and while the vehicle is driving.
     * "NONE"- allows driving and other actions
     */
    NONE,
    /**
     * Action can be executed in parallel with other actions. Vehicle must not drive.
     * "SOFT"- allows other actions, but not driving
     */
    SOFT,
    /**
     * Action must not be executed in parallel with other actions. Vehicle must not drive.
     * "HARD"- is the only allowed action at that time
     */
    HARD
}
