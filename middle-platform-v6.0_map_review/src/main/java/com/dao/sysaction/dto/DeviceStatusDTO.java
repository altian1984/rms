package com.dao.sysaction.dto;

import lombok.Data;

@Data
public class DeviceStatusDTO {
    /**
     * 任务id
     */
    private String taskId;

    /**
     * 设备编号
     */
    private String deviceCode;

    /**
     * 设备点位
     */
    private Integer deviceCellId;
    /**
     * 设备状态
     */
    private DeviceStatus deviceStatus;

    /**
     * 电梯-楼层
     */
    private Integer floor;

    /**
     * 设备类型
     */
    private DeviceType deviceType;

}
