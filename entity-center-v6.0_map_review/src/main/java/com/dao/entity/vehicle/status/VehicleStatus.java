package com.dao.entity.vehicle.status;

public enum VehicleStatus {

    /**
     *空闲
     */
    Idle,

    /**
     *执行任务 具体执行的任务用其他字段标识
     */
    Working,

    /**
     *充电
     */
    Charging,

    /**
     *无任务不可用
     */
    Error,

    /**
     * 待命
     */
    StandBy,

    /**
     *无任务准备中
     */
    Connecting;


}
