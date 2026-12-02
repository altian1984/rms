package com.dao.api.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ApiConfig {
    private Boolean visible = false;

    private Boolean isRequired = false;

    private String key;

    private String desc;

    private Object value;

    private String valueType;

    private Map<Object,Object> options;
}
