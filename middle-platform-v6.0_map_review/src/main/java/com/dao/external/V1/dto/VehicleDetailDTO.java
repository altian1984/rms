package com.dao.external.V1.dto;

import com.dao.dto.adapter.vehicle.AdapterTaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.entity.vehicle.status.VehicleStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleDetailDTO {
    /**
     * 小车模版
     */
    private String vehicleModel;
    /**
     * 小车类型
     */
    private String vehicleType;
    /**
     * 小车编码
     */
    private String vehicleCode;
    /**
     * 小车品牌
     */
    private String brand;

    /**
     * 小车状态
     */
    private VehicleStatus vehicleStatus;
    /**
     * 任务状态
     * @see AdapterTaskStatus
     */
    private AdapterTaskStatus adapterTaskStatus;
    /**
     * 维护状态
     */
    private Boolean isMaintain;
    /**
     * 充电模式（是否自动充电）
     */
    private Boolean autoCharge;
    /**
     * 车内储位
     */
    private List<String> containers;
    /**
     * 当前位置
     */
    private String currentLocationId;
    /**
     * 当前方向
     */
    private Integer direction;
    /**
     * 电量
     */
    private Float battery;
    /**
     * 电压
     */
    private Float batteryVoltage;
    /**
     * 电池温度
     */
    private Float batteryTemperature;
    /**
     * 小车属于哪个分组
     */
    private List<String> resourceGroupNames;
}
