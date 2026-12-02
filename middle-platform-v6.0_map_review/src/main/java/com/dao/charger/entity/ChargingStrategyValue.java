package com.dao.charger.entity;

import lombok.Data;

@Data
public class ChargingStrategyValue {
    /**
     * Vehicle电量低于这个值时需要充电（单位：%）
     */
    private Integer vehicleChargingBatteryMinValue = 41;

    /**
     * Vehicle电压低于这个值时需要充电（单位：mV）
     * 46400
     */
    private Float vehicleChargingVoltageMinValue = 46.40f;

    /**
     * Vehicle充电时可充到的最高电量（单位：%）
     */
    private Integer vehicleChargingBatteryMaxValue = 80;

    /**
     * Vehicle充电时可充到的最高电压（单位：mV）
     * 53000
     */
    private Float vehicleChargingVoltageMaxValue = 53f;

    /**
     * Vehicle电量低于这个值时报警
     */
    private Integer vehicleChargingBatteryWarningValue = 10;

    /**
     * Vehicle充电时达到这个电量可让出充电桩（单位：%）
     */
    private Integer vehicleChargingBatteryRunnableValue = 50;

    /**
     * Vehicle最短充电时间（至少要充这么久）（单位：s）
     */
    private Integer vehicleMinChargingTime = 300;

    /**
     * Vehicle可接任务的最低电量（单位：%）
     */
    private Integer vehicleTaskAcceptableBatteryMinValue = 30;

    /**
     * Vehicle可接任务的最低电压（单位：mV）
     */
    private Float vehicleTaskAcceptableVoltageMinValue = 46.5f;

    /**
     * Vehicle进行满充时需要达到的电量（单位：%）
     */
    private Integer vehicleFullChargingBatteryMaxValue = 99;

    /**
     * Vehicle进行满充时需要达到的电压（单位：mV）
     */
    private Float vehicleFullChargingVoltageMaxValue = 53.8f;

    /**
     * Vehicle两次满充任务之间的最大间隔时间（单位：天）
     */
    private Integer vehicleFullChargingDuration = 4;

    /**
     * 是否可以打断满充接任务
     */
    private Boolean canInteruptFullCharing = false;

    /**
     * Vehicle最大连续普通充电次数
     */
    private Integer vehicleNormalChargingMaxTimes = 30;

    /**
     * vehicle可结束充电接任务的电量
     */
    private Integer vehicleCancelChargerAndReceiveTaskBattery = 50;
}
