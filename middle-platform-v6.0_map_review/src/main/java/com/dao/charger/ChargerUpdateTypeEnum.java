package com.dao.charger;

import lombok.Getter;
import lombok.Setter;

/**
 * 充电桩更新类型
 *
 * @author: Wallen
 * @date: 2022/5/12 17:33
 */
public enum ChargerUpdateTypeEnum {
    /**
     * 注册
     */
    REGISTER("REGISTER"),
    /**
     * 注销
     */
    LOGOUT("LOGOUT"),
    /**
     * 启用
     */
    ENABLE("ENABLE"),
    /**
     * 禁用
     */
    DISABLE("DISABLE"),
    /**
     * 清除故障
     */
    CLEAR_ERROR("CLEAR_ERROR"),
    /**
     * 解除占用
     */
    RELEASE_OCCUPATION("RELEASE_OCCUPATION");

    @Getter
    @Setter
    private String name;

    ChargerUpdateTypeEnum(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
