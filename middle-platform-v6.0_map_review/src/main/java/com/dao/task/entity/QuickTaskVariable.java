package com.dao.task.entity;


import lombok.Data;

import java.util.Map;

@Data
public class QuickTaskVariable {

    private Integer siteId;

    private String code;

    private String createCode;

    private QuickTaskStart customStart;

    private Map<String, QuickTaskAction> customAction;

    private QuickTaskEnd customEnd;
}
