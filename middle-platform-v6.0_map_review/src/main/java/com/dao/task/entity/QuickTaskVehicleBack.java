package com.dao.task.entity;

import com.dao.resource.entity.AppointResource;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class QuickTaskVehicleBack {

    private Map<String,Boolean> config;

    private List<AppointResource> value;
}
