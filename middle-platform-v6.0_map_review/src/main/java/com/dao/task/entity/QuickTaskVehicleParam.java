package com.dao.task.entity;

import lombok.Data;

import java.util.Map;

@Data
public class QuickTaskVehicleParam {

    private Map<String,Boolean> config;

    private Integer value;
}
