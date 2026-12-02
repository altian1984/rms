package com.dao.util;

/**
 * @author wangrifeng
 * @date 2019/07/11
 */
public enum DatePatternEnum {
    /**
     * 按年划分
     */
    YEAR("year"),
    /**
     * 按月划分
     */
    MONTH("month"),
    /**
     * 按日划分
     */
    DAY("day"),

    /**
     * 按小时划分
     */
    HOUR("hour");
    private String code;

     DatePatternEnum(String code){
         this.code = code;
    }

    public String getCode(){
        return this.code;
    }
}
