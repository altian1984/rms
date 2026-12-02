package com.dao.resource.entity;

import lombok.Data;

@Data
public class ParamStruct {
    private String key;
    private String type;
    private String label;
    private String desc;
    private Object value;

}
