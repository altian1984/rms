package com.dao.vehicle.dto;

public enum VehicleInfoType {

    /**
     * 锁格
     */
    LockPath,

    /**
     * 任务资源准备
     */
    TaskResourcePrepare,

    /**
     * 路径计算
     */
    PathCalculation,

    /**
     * 任务下发到小车
     */
    PathSending,

    /**
     * 小车上报等等级4-5的
     */
    VehicleError,

    /**
     * 小车外部调用暂停
     */
    Suspend,

    /**
     * 小车重算
     */
    ReExecute;

}
