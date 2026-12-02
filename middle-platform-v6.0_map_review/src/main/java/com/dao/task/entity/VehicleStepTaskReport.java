package com.dao.task.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleStepTaskReport {

    private String customCode;

    private String customName;

    //目标点
    private String targetLocationId;

    private List<String> targetLocationIds;

    private String stationCode;

    private List<String> stations;

    private List<String> loads;

    //行走码数
    private long yardCount = 0L;

    //行走距离
    private long distanceCount = 0L;

    //行走耗时
    private double runTime = 0.0;

    //任务耗时
    private double timeConsumer = 0.0;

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

    private Integer taskCount = 0;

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

    public void addActionCount(Map<String,Integer> actionCounts){
        if(!CollectionUtils.isEmpty(actionCounts)){
            if(this.actionCount == null){
                this.actionCount = new HashMap<>();
            }
            for(String action : actionCounts.keySet()){
                Integer value = actionCounts.get(action);
                Integer count = this.actionCount.get(action);
                if(count == null){
                    count = 0;
                }
                this.actionCount.put(action,count+value);
            }
        }
    }

    public void addActionConsumer(Map<String,Double> actionConsumers){
        if(!CollectionUtils.isEmpty(actionConsumers)){
            if(this.actionConsumer == null){
                this.actionConsumer = new HashMap<>();
            }
            for(String action : actionConsumers.keySet()){
                Double value = actionConsumers.get(action);
                Double count = this.actionConsumer.get(action);
                if(count == null){
                    count = 0.0;
                }
                this.actionConsumer.put(action,count+value);
            }
        }
    }

    public void addLocationStop(Map<String,Double> locationStops){
        if(!CollectionUtils.isEmpty(locationStops)){
            if(this.locationStop == null){
                this.locationStop = new HashMap<>();
            }
            for(String action : locationStops.keySet()){
                Double value = locationStops.get(action);
                Double count = this.locationStop.get(action);
                if(count == null){
                    count = 0.0;
                }
                this.locationStop.put(action,count+value);
            }
        }
    }

    public void addLocationHot(Map<String,Double> locationHots){
        if(!CollectionUtils.isEmpty(locationHots)){
            if(this.locationHot == null){
                this.locationHot = new HashMap<>();
            }
            for(String action : locationHots.keySet()){
                Double value = locationHots.get(action);
                Double count = this.locationHot.get(action);
                if(count == null){
                    count = 0.0;
                }
                this.locationHot.put(action,count+value);
            }
        }
    }

    public void addLocationWait(Map<String,Double> locationWaits){
        if(!CollectionUtils.isEmpty(locationWaits)){
            if(this.locationWait == null){
                this.locationWait = new HashMap<>();
            }
            for(String action : locationWaits.keySet()){
                Double value = locationWaits.get(action);
                Double count = this.locationWait.get(action);
                if(count == null){
                    count = 0.0;
                }
                this.locationWait.put(action,count+value);
            }
        }
    }
}
