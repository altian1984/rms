package com.dao.simulator.device.dto;

import com.dao.common.DeviceTypeEnum;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.sysaction.dto.DeviceStatus;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模拟设备
 *
 * @author Wallen
 * @date 2024/11/28 17:03
 */
@Data
public class SimulatorDeviceDTO {
    private Integer                          siteId;
    /**
     * 地图元素code
     */
    private String                           mapElementCode;
    /**
     * 类型：自动门AUTOMATIC_DOOR，电梯ELEVATOR
     */
    private DeviceTypeEnum                   type;
    /**
     * key:taskId
     */
    private Map<String, List<VehicleAction>> deviceActionMap             = new ConcurrentHashMap<>();
    /**
     * 设备状态
     */
    private DeviceStatus                     deviceStatus                = DeviceStatus.CLOSE;
    /**
     * 进入当前状态时间戳(重新收到开门命令、到达新楼层都会更新)
     */
    private long                             currentStatusStartTimestamp = -1;
    /**
     * 进行中点状态变化最终时间
     */
    private long                             targetFinishTimestamp       = -1;

    private Double actionPercent = 0.0;

    /**
     * 变更设备状态
     *
     * @param newStatus
     */
    public void changeStatus(DeviceStatus newStatus) {
        this.setDeviceStatus(newStatus);
        this.setCurrentStatusStartTimestamp(System.currentTimeMillis());
    }

    /**
     * 更新目标完成时间
     *
     * @param costTime/s
     */
    public void updateTargetFinishTimestamp(double costTime) {
        this.setTargetFinishTimestamp(System.currentTimeMillis() + (long) (costTime * 1000L));
    }
}
