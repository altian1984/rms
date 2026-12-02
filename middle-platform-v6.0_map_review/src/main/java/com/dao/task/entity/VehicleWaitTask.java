package com.dao.task.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleWaitTask implements Serializable {

    private static final long serialVersionUID = 1L;

    //等待的内容
    private List<TaskCriterion> taskCriteria;

    //小车是否可以自动充电
    private Boolean vehicleCanCharge = true;

    //小车最多可以等待多久 -1-永久等待
    private Double waitTime;

    //是否使用默认的等待策略，默认等待策略-未配置等待条件时，以小车自身及其绑定的资源和任务为条件，非默认-小车可以接任何任务
    private Boolean isUseWaitDefault;

    private Long currentTime = System.currentTimeMillis();
}
