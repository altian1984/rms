package com.dao.resource.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StationData {
    /**
     * 下发模式，batch-批量，random-随机
     */
    private String sendType;

    private String stationCode;

    /**
     * 需要下发次数
     */
    private Long needSendTimes;

    /**
     * 已经下发次数
     */
    private Long finishSendTimes = 0l;

    /**
     * 下发时间间隔
     */
    private Long sendInterval;

    /**
     * 上次下发时间
     */
    private Long lastTaskSendTime;

    /**
     * 每轮的结束时间
     */
    private long endTime;
}
