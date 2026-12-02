package com.dao.statistic.entity;

import com.dao.task.entity.VehicleStepTaskReport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskVehicleReport{

    //小车id
    private String vehicleCode;

    //小车类型
    private String vehicleType;

    //小车类型名称
    private String vehicleTypeName;

    //小车规格
    private String vehicleMode;

    //目标点
    private List<String> targetLocationIds;

    //行走码数
    private Long yardCount = 0L;

    //任务总数
    private Integer taskCount = 0;

    //任务耗时
    private Double timeConsumer = 0.0;

    //池等待耗时
    private Double waitPrepareConsumer = 0.0;

    //行走距离
    private Long distanceCount = 0L;

    //任务行走耗时
    private Double runTime = 0.0;



    //动作次数
    private Map<String,Integer> actionCount;

    //动作耗时
    private Map<String,Double> actionConsumer;

    //子任务节点统计
    Map<Integer, Map<String, VehicleStepTaskReport>> stepTaskReport;
}
