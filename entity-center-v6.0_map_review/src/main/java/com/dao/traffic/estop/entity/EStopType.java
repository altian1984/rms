package com.dao.traffic.estop.entity;

public enum EStopType {

    /**
     * 全局（site级别）
     */
    Site("Site"),
    /**
     * 逻辑区
     */
    Logic("Logic"),
    /**
     * 特定区域
     */
    Area("Area"),
    /**
     * Vehicle急停按钮
     */
    StopButton("StopButton"),
    /**
     * 不能停区域
     */
    NoParking("NoParking");


    private String code;

    EStopType(String code) {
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
