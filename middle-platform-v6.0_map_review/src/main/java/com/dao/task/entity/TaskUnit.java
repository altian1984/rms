package com.dao.task.entity;

import lombok.Data;

import java.util.List;

@Data
public class TaskUnit {

    //限制条件
    private List<String> limit;

    //限制变量
    private List<String> limitParams;

    //自定义任务code
    private String customCode;

}
