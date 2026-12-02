package com.dao.task.entity;

import com.dao.resource.entity.AppointResource;
import lombok.Data;

import java.util.Map;

@Data
public class QuickTaskParam {

    private Map<String,Boolean> config;

    private AppointResource value;
}
