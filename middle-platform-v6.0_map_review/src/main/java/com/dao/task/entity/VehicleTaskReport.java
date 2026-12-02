package com.dao.task.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleTaskReport {

    private String customCode;

    private String customName;

    //目标点
    private List<String> targetLocationIds;

    //站点
    private List<String> stations;

    //载具
    private List<String> loads;

    //行走码数
    private Long yardCount = 0L;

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

    //点位停留时间-小车在某个点上停留且前一个点可以行驶
    private Map<String,Double> locationStop;

    //交管热度-小车在某个点上停留且前一个点锁不中
    private Map<String,Double> locationHot;

    //点位等待时间-小车在某个点上停留且不重算
    private Map<String,Double> locationWait;

    private Integer taskCount= 0;

    //子任务节点统计
    Map<Integer, Map<String, VehicleStepTaskReport>> stepTaskReport;

    public void addTargetLocations(String locationId){
        if(targetLocationIds == null){
            targetLocationIds = new ArrayList<>();
        }
        if(!targetLocationIds.contains(locationId)){
            targetLocationIds.add(locationId);
        }
    }

    public void addStations(String stationCode){
        if(stations == null){
            stations = new ArrayList<>();
        }
        if(!stations.contains(stationCode)){
            stations.add(stationCode);
        }
    }

    public void addLoads(String loadId){
        if(loads == null){
            loads = new ArrayList<>();
        }
        if(!loads.contains(loadId)){
            loads.add(loadId);
        }
    }

    public void addTimeConsumer(double time){
        timeConsumer += time;
    }

    public void addYardCount(long count){
        yardCount += count;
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

    public void addLocationHot(Map<String,Double> location){
        if(locationHot == null){
            locationHot = new HashMap<>();
        }
        for(String locationId : location.keySet()){
            Double aCount = location.get(locationId);
            Double allCount = locationHot.get(locationId);
            if(allCount == null){
                allCount = 0.0;
            }
            locationHot.put(locationId,allCount+aCount);
        }
    }

    public void addLocationStop(Map<String,Double> location){
        if(locationStop == null){
            locationStop = new HashMap<>();
        }
        for(String locationId : location.keySet()){
            Double aCount = location.get(locationId);
            Double allCount = locationStop.get(locationId);
            if(allCount == null){
                allCount = 0.0;
            }
            locationStop.put(locationId,allCount+aCount);
        }
    }

    public void addLocationWait(Map<String,Double> location){
        if(locationStop == null){
            locationStop = new HashMap<>();
        }
        for(String locationId : location.keySet()){
            Double aCount = location.get(locationId);
            Double allCount = locationStop.get(locationId);
            if(allCount == null){
                allCount = 0.0;
            }
            locationStop.put(locationId,allCount+aCount);
        }
    }

}
