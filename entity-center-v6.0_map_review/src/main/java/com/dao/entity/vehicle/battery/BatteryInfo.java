package com.dao.entity.vehicle.battery;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/4/13 8:29 PM
 */
@Data
@NoArgsConstructor
public class BatteryInfo {
    Integer soc; // 剩余电量
    Integer voltage; // 电压
    Integer batteryStatus; //电池状态
    Integer batteryTemperature; // 电池温度
    Integer batteryCapacity;// 电池容量 (不确定小车能不能报)
    Integer batteryCurrent; // 电池电流
    Integer batteryType;//电池类型
    Integer maxChargingCurrent;//最大充电电流// 最大充电电流
    Integer chargingCurve; // 充电曲线
    Integer batteryLife;// 电池寿命百分比
}
