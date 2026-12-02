package com.dao.common;

import lombok.Getter;
import lombok.Setter;

/**
 * 充电桩状态
 *
 * @author wallen
 * @date 2022/05/12
 */
public enum ChargerStatusEnum {
    /**
     * 未登录
     */
    OFFLINE("OFFLINE", 0),
    /**
     * 空闲可用
     */
    AVAILABLE("AVAILABLE", 1),
    /**
     * 对接中
     */
    LINKING("LINKING", 2),
    /**
     * 对接完成
     */
    LINKED("LINKED", 3),
    /**
     * 充电中
     */
    CHARGING("CHARGING", 4),
    /**
     * 已分配（仅业务状态）
     */
    ASSIGNED("ASSIGNED", 5),
    /**
     * 异常
     */
    ERROR("ERROR", 6),
    /**
     * 解绑（仅推送前端用）
     */
    UNBOUND("UNBOUND", 7),
    /**
     * 绑定（仅推送前端用）
     */
    BOUND("BOUND", 8),
    /**
     * 在线（仅推送前端用）
     */
    ONLINE("ONLINE", 9),
    /**
     * 可用（仅推送前端用）
     */
    ENABLE("ENABLE", 10),
    /**
     * 不可用（仅推送前端用）
     */
    DISABLE("DISABLE", 11),
    /**
     * UNREADY
     */
    UNREADY("UNREADY", 12),
    /**
     * 异常
     */
    EXIT_ERROR("EXIT_ERROR", 13);

    @Getter
    @Setter
    private String name;

    @Getter
    private int index;

    ChargerStatusEnum(String name, int index) {
        this.name = name;
        this.index = index;
    }

    @Override
    public String toString() {
        return name;
    }

}
