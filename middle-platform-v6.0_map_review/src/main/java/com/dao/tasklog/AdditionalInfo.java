package com.dao.tasklog;

import lombok.Data;

@Data
public class AdditionalInfo {

    /**
     * 错误属性key
     */
    private String key;

    /**
     * 错误属性值
     */
    private String value;
}
