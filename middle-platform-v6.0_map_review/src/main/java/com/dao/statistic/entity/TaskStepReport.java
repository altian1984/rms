package com.dao.statistic.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskStepReport {

    //目标点
    private String targetLocationId;

    //行走码数
    private Long yardCount = 0L;

    //行走距离
    private Long distanceCount = 0L;

    //任务总数
    private Integer taskCount = 0;

    //行走耗时
    private Double runTime = 0.0;

    //任务耗时
    private Double timeConsumer = 0.0;

    //动作次数
    private Map<String,Integer> actionCount;

    //动作耗时
    private Map<String,Double> actionConsumer;
}
