package com.dao.matrixMap.entity;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/07/21
 */
public enum StoreCellType {
    /**
     * 深层货架
     */
    DEEP("DEEP"),

    /**
     * 正常存储区
     */
    NORMAL("NORMAL"),

    /**
     * 深层货架出口
     */
    DEEP_OUT("DEEP_OUT"),

    /**
     * 对列
     */
    LINE("LINE"),

    /**
     * 对列出口
     */
    LINE_OUT("LINE_OUT"),

    /**
     * 区域
     */
    AREA("AREA");

    private String code;

    /**
     * 构造函数，枚举类型只能为私有
     * @param code
     */
    StoreCellType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String toString() {
        return String.valueOf(this.code);
    }

}
