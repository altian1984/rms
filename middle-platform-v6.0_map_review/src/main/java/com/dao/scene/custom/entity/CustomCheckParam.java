package com.dao.scene.custom.entity;

import lombok.Data;

import java.util.List;

@Data
public class CustomCheckParam {

    //需要执行的code
    private String actionCode;

    //左边变量
    private String leftParam;

    //公式 ==/!=
    private String expression;

    //右边变量
    private String rightParam;

    private List<CustomCondition> conditions;
}
