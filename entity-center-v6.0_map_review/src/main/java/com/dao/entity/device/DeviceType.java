package com.dao.entity.device;

import lombok.Getter;

/**
 * 新设备类型
 */
@Getter
public enum DeviceType {

    ELEVATOR("电梯"),
    AUTOMATIC_DOOR("自动门"),
    PLC("PLC"),
    LIGHTING("灯光"),
    BUTTON("按钮"),
    ROBOTIC_ARM("机械臂"),
    CONVEYOR_BELT("传送带");

    private final String description;

    DeviceType(String description) {
        this.description = description;
    }
}
