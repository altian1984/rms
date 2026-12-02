package com.dao.common;


/**
 * @author wangrifeng
 * @description: 响应结果枚举值
 * @date 2019-03-21 19:54
 */
public enum ResultCode {

    // 成功
    SUCCESS("0", "ok"),

    // 失败
    FAILED("-1", "FAILED"),

    SiteId_IS_NOT_VALID("-1", "Parameter error, siteId is not valid"),

    SiteId_IS_NOT_SUPPORT_SCENE("-1", "Parameter error, current site not support scene"),

    TYPE_IS_NOT_VALID("-1", "Parameter error, type is not valid"),

    POD_NOT_EXIST("-1", "Pod doesn't exist"),

    WORKSTATION_NOT_EXIST("-1", "WorkStation is not exist"),

    PARAMETER_ERROR("-1", "Parameter error");


    /**
     * 描述
     */
    private String desc;

    /**
     * 枚举值
     */
    private String code;


    private ResultCode(String code, String desc) {
        this.desc = desc;
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

}
