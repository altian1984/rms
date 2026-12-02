package com.dao.scene.custom.entity;

import lombok.Data;

@Data
public class CustomCondition {


    //左边变量
    private String key;

    //右边变量
    private String value;

    //公式 ==/!=
    private String expression;

    private String parser;
}
