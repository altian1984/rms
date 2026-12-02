package com.dao.webhook.dto;

import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.status.VehicleStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleColourPushDTO {
    /**
     * 小车状态
     */
    private VehicleStatus vehicleStatus;

    /**
     * 小车电量
     */
    private float vehicleBattery;

    /**
     * 小车当前点
     */
    private String currentNaviId;

    private Integer nx;

    private Integer ny;

    /**
     * 车角度
     */
    private Integer naviDirection;

    /**
     * 车类型
     */
    private String vehicleType;

    /**
     * 属于哪个分组
     */
    private String groupName;

    /**
     * 容器信息
     */
    private Container container;

    /**
     * 当前任务id
     */
    private String taskId;
}
