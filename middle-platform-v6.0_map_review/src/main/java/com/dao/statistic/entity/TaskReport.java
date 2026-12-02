package com.dao.statistic.entity;

import com.dao.task.entity.VehicleTaskReport;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "DaoTaskReport")
@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "reportIndex", def = "{siteId : 1, startTime : 1 }"),
                @CompoundIndex(name = "reportIndex1", def = "{siteId : 1, startTime : 1, targetLocationIds : 1 }")
        })
public class TaskReport implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    private String id;

    private Integer siteId;

    //任务code
    private String customTaskCode;

    //任务名称
    private String customTaskName;

    private String period;

    //目标点
    private List<String> targetLocationIds;

    //任务总数
    private Integer taskCount = 0;

    //行走距离
    private Long distanceCount = 0L;

    //任务耗时
    private Double timeConsumer = 0.0;

    //任务行走耗时
    private Double runTime = 0.0;

    //池等待耗时
    private Double waitPrepareConsumer;

    //动作次数
    private Map<String,Integer> actionCount;

    //动作耗时
    private Map<String,Double> actionConsumer;

    Map<String, VehicleTaskReport> taskVehicleReportMap;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;

    public void addTargetLocations(String locationId){
        if(targetLocationIds == null){
            targetLocationIds = new ArrayList<>();
        }
        if(!targetLocationIds.contains(locationId)){
            targetLocationIds.add(locationId);
        }
    }

    public void addTimeConsumer(double time){
        timeConsumer += time;
    }


    public void addDistanceCount(long count){
        distanceCount += count;
    }

    public void addRunTime(double time){
        runTime += time;
    }

    public void addActionCount(Map<String,Integer> count){
        if(actionCount == null){
            actionCount = new HashMap<>();
        }
        for(String actionType : count.keySet()){
            Integer aCount = count.get(actionType);
            Integer allCount = actionCount.get(actionType);
            if(allCount == null){
                allCount = 0;
            }
            actionCount.put(actionType,allCount+aCount);
        }
    }

    public void addActionConsumer(Map<String,Double> time){
        if(actionConsumer == null){
            actionConsumer = new HashMap<>();
        }
        for(String actionType : time.keySet()){
            Double aCount = time.get(actionType);
            Double allCount = actionConsumer.get(actionType);
            if(allCount == null){
                allCount = 0.0;
            }
            actionConsumer.put(actionType,allCount+aCount);
        }
    }
}
