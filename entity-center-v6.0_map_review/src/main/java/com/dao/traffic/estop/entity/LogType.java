package com.dao.traffic.estop.entity;

public enum LogType {

    /**
     * 保存急停配置
     */
    SAVE("SAVE"),
    /**
     * 保存并启用急停
     */
    SAVE_AND_ENABLE("SAVE_AND_ENABLE"),
    /**
     * 启用急停
     */
    ENABLE("ENABLE"),
    /**
     * 禁用急停
     */
    DISABLE("DISABLE"),
    /**
     * 删除急停配置
     */
    REMOVE("REMOVE");


    private String code;

    LogType(String code) {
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
