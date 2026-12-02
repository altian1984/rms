package com.dao.task.entity;

/**
 * @author：wangrifeng
 * @date: 2020/8/25
 */
public enum VehicleTaskType {

    //自定义
    CUSTOM,

    //空跑
    EMPTY_RUN,

    // 异常车去安全区
    RUN_TO_SAFETY_AREA,

    //空车去充电  （只需计算到充电桩点位的路径，不用考虑充电接口）
    CHARGE_RUN,

    //搬运
    CARRY_LOAD,

    //空车回休息区 （钻货架）
    RUN_TO_REST;


}
