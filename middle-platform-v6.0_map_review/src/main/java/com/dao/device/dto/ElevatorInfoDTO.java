package com.dao.device.dto;

import lombok.Data;

@Data
public class ElevatorInfoDTO {
    private String deviceId;//设备id
    private String deviceCode;//设备id
    private String deviceTypeCode;//设备id
    private String locationCode;//当前电梯code
    private Integer currentFloor;//当前楼层
    private boolean doorStatus;//门状态 0关，1开
    private boolean isMalfunction;//是否故障
    private boolean isArrive;//是否达到楼层
    private boolean isAuto;//是否自动模式
    private boolean isRun;//是否运行中
    private boolean isLeisure;//是否休闲模式
    private boolean isVehicleIn;//是否有小车
}
