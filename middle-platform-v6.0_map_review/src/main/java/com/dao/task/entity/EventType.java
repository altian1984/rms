package com.dao.task.entity;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/04/02
 */

public enum EventType {

    /**
     * 扫描点事件
     */
    SCAN("SCAN"),

    /**
     * 缓存点事件
     */
    BUFFER("BUFFER"),

    /**
     * 结束事件
     */
    END("END"),

    /**
     * 停止点事件
     */
    STOP("STOP-SCAN");

    private String code;

    private EventType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String toString() {
        return this.code;
    }
}
