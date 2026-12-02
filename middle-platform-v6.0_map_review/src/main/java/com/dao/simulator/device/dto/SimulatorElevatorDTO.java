package com.dao.simulator.device.dto;

import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.sysaction.dto.DeviceStatus;
import lombok.Data;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模拟电梯
 *
 * @author Wallen
 * @date 2024/11/28 17:03
 */
@Data
public class SimulatorElevatorDTO extends SimulatorDeviceDTO {
    /**
     * 电梯当前楼层
     */
    private Integer currentFloor = 1;

    /**
     * 运行时间
     */
    private long actionTime = -1;

    /**
     * 目标楼层@Transactional
     */
    private Integer targetFloor;

    /**
     * 电梯形势状态
     */
    private DeviceStatus status = DeviceStatus.STOP;

    /**
     * 电梯高度 z
     */
    private Double height = 0.0;


    private Double targetHeight = 0.0;

    /**
     * 当前正在执行的动作
     */
    private String currentVehicleActionId;

    private String containerId;


    private Map<String, VehicleAction> elevatorActionMap = new ConcurrentHashMap<>();


    public void actionFinished(){
        currentVehicleActionId = null;
        actionTime = -1;
        targetFloor = null;
        targetHeight = null;
    }


}
