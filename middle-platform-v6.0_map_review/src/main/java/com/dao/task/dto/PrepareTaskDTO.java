package com.dao.task.dto;


import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.task.entity.VehicleTaskPrepare;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/11/
 */

@NoArgsConstructor
@AllArgsConstructor
@Data
public class PrepareTaskDTO implements Comparable<PrepareTaskDTO>, Serializable {
    private static final long serialVersionUID = 1L;
    private String vehicleCode;
    private String vehicleType;
    private String vehicleModel;
    private Boolean vehicleWorking;
    private List<String> loadIds;
    private String vehicleTask;
    private double score = 0;
    private Integer jobPriority;
    private Integer distance;
    private Long waitTime;
    private String currentLocaionId;
    private String vehicleTarget;
    private VehicleStatus vehicleStatus;
    private MemoryNeedLockDTO memoryNeedLockDTO;
    private long createTime;
    private Long distanceCoefficient;
    private String failedReason;
    private long timeStamp;

    @Override
    public int compareTo(PrepareTaskDTO that) {
        //同任务看分数
        //不同任务看优先级
        if(this.jobPriority == null){
            this.jobPriority = 5;
        }
        if(that.jobPriority == null){
            that.jobPriority = 5;
        }
        double value = that.jobPriority-this.jobPriority;
        if(that.getVehicleTask().equals(this.getVehicleTask())){
            value = that.getScore() - this.getScore();
        }
        if (value > 0) {
            return 1;
        }
        if (value < 0) {
            return -1;
        }
        return 0;
    }
}
