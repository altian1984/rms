package com.dao.task.entity;

import com.dao.scene.custom.entity.CustomLimit;
import lombok.Data;

import java.util.Map;

@Data
public class QuickTaskVehicleLimit {
    
    private Map<String,Boolean> config;

    private CustomLimit value;
}
