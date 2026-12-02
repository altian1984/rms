package com.dao.entity.resource;

public enum ResourceType {
    VEHICLE,
    VEHICLE_GROUP,
    STATION,
    STATION_GROUP,
    LOAD,
    LOAD_GROUP,
    STORE,
    STORE_GROUP,
    CELL,
    CELL_GROUP,
    CHARGER,
    /**
     * 充电桩组
     */
    CHARGER_GROUP,
    ROTATION,
    /**
     * 旋转区组
     */
    ROTATION_GROUP,

    REST,
    /**
     * 休息区组
     */
    REST_GROUP,
    WAITING,
    /**
     * 待命区组
     */
    WAITING_GROUP,
    TEMPORARY_STORE,
    /**
     * 暂存区组
     */
    TEMPORARY_STORE_GROUP,
    QUEUE,
    /**
     * 排队区组
     */
    QUEUE_GROUP,

    /**
     * 抛货点
     */
    DROPBOX,

    /**
     * 抛货点组
     */
    DROPBOX_GROUP,
    /**
     * 角度
     */
    ANGLE;
}
