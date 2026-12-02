package com.dao.task.dto;


import lombok.Data;

import java.util.List;

@Data
public class VehicleTaskParamDTO {

    Integer siteId;

    String scene;

    /**
     * 指定的Vehicle
     */
    String vehicleCode;

    String vehicleModel;

    String loadCode;

    String loadType;

    String toLocationId;

    String storageId;

    String storageType;

    Boolean vehicleWait;

    Boolean putLoad;

    /**
     * 任务类型
     */
    String vehicleTaskType;

    String taskId;


    /**
     * 放回区域
     */
    List<String> backZone;

    /**
     * 小车ids
     */
    List<String> backVehicles;


    /**
     * 备注
     */
    String desc;


    /**
     * 是否满充
     */
    private Boolean isFullCharger = false;

    private Integer jobPriority = 5;
}
