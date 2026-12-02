package com.dao.entity.adapter;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/5/23 8:30 PM
 */
@Data
@NoArgsConstructor
public class TimeRecord {

    /**
     * 最新一次完成消息时间
     */
    public long lastFinishMsgTime = -1;

    /**
     * 最后一次状态同步时间
     */
    public long lastStatusSyncTimeStamp = -1;

    /**
     * 最新一次位置更改时间
     */
    public long lastVehiclePositionChangeTime = -1;

    /**
     * 最新一次路径发送时间
     */
    public long lastSendPathTimestamp = -1;

    public long firstHeartBeatTimestamp = -1;
    /**
     * 最新收到消息时间
     */
    public long lastVehicleMsgTime = -1;
    /**
     * 更新最新一次tcp建立的时间
     */
    public long lastResetSocketTime = -1;

    public long lastBaseInfoTime = -1;
    /**
     * 小车离线时间
     */
    public long lastVehicleOfflineTime = -1;
    /**
     * 小车在线时间
     */
    public long lastSyncOnlineStatusTime = -1;
    /**
     * 发心跳给小车的时间
     */
    public long lastAdapterToVehicleHeartbeatTime = -1;
    /**
     * 尝试关闭socket连接时间
     */
    public long lastCloseSocketTime = -1;
    /**
     * socket关闭成功的时间
     */
    public long lastSocketClosedTime = -1;

}
