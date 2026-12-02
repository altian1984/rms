package com.dao.sso.entity;

/**
 * @author wangrifeng
 * @description: 模块名称
 * @date 2020/10/19
 */
public enum LogModuleEnum {

    /**
     * COORDINATOR
     */
    COORDINATOR("COORDINATOR"),
    LATENTLIFTWCS("LATENTLIFTWCS"),
    RCS("RCS"),
    I18N("I18N"),
    TOTEWCS("TOTEWCS"),
    FORKLIFTWCS("FORKLIFTWCS"),
    SORTERWCS("SORTERWCS");

    private String code;

    LogModuleEnum(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
