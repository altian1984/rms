package com.dao.alert.entity;

public enum BroadCastType {
    //播报类型 增量,全量,延时
    //延时播报 消息在内存中存在时间 如果中途处理了 就不发送推送消息了
    Full,Increment
}
