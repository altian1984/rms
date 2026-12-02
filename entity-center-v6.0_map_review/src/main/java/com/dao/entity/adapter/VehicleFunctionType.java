package com.dao.entity.adapter;


/**
 * @author Jie.Tan
 * @date 2022/7/4 6:13 PM
 */
public enum VehicleFunctionType {
    None, // 无
    Start, // 开机
    Stop, // 关机
    Restart, // 重启
    Active, // 激活
    ReLoc, // 重定位
    ConfirmLoc, // 确认定位
    CancelReLoc, // 取消重定位
    Motion, // 开环运动
    LoadMap, // 载入地图
    GoTarget, // 路径导航
    QueryMap, // 查询机器人载入的地图以及储存的地图
}
