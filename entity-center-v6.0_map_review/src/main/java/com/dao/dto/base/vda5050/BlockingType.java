package com.dao.dto.base.vda5050;

/**
 * @author Jie.Tan
 * @date 2022/4/1 4:55 PM
 */
public enum BlockingType {

    /**
     * "NONE"- allows driving and other actions;
     */
    NONE("NONE"),

    /**
     * "SOFT"- allows other actions, but not driving;
     */
    SOFT("SOFT"),

    /**
     * "HARD"- is the only allowed action at that time.
     */
    HARD("HARD");

    private String code;

    private BlockingType(String _code) {
        this.code = _code;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String toString() {
        return this.code;
    }
}
