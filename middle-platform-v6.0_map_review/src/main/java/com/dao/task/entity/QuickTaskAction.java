package com.dao.task.entity;

import lombok.Data;

@Data
public class QuickTaskAction {

    private QuickTaskParam params;

    private QuickTaskParam preParams;

    private QuickTaskVehicleParam loadAngle;

    private QuickTaskVehicleParam operateAngle;

    private QuickTaskVehicleParam speed;
}
