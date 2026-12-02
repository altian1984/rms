package com.dao.entity.common;

import lombok.Data;

/**
 * 自定义参数
 *
 * @author Wallen
 * @date 2025/4/24 15:51
 */
@Data
public class CustomParameter {
    /**
     * 参数名称
     */
    private String name;
    /**
     * 参数键值
     */
    private String key;
    /**
     * 参数类型
     */
    private String type;
    /**
     * 值
     */
    private Object value;
    /**
     * 参数描述
     */
    private String description;
    /**
     * 是否只读
     */
    private Boolean readonly;
    /**
     * 是否必填
     */
    private Boolean isRequired;
}
