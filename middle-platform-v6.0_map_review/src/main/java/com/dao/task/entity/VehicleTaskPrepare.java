package com.dao.task.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleTaskPrepare implements Serializable {

    private static final long serialVersionUID = 1L;

    String vehicleUniqueId;

    String vehicleCode;

    String vehicleType;

    String vehicleModel;

    String vehicleTypeName;

    //String prepareFailedReason;

    /**
     * 等待队列任务不能执行的原因
     */
    //private String prepareFailedReasonKey;

    /**
     * 等待队列任务不能执行的原因
     */
    //private List<String> prepareFailedReasonParam;

    //资源失败详情
    private Map<String,String> failedReasonKeys = new HashMap<>();

    private Map<String,List<String>> failedReasonParams = new HashMap<>();

    private List<String> failedReasons = new ArrayList<>();

    private boolean isReady;

    double score = 0;

    public void setFailedReasons(String key,String failedReasonKey,String... failedParams){
        this.failedReasonKeys.put(key,failedReasonKey);
        this.failedReasonParams.put(key, Arrays.asList(failedParams));
    }

    public VehicleTaskPrepare(String vehicleUniqueId, String vehicleCode, String vehicleType, String vehicleModel){
        this.vehicleUniqueId = vehicleUniqueId;
        this.vehicleCode = vehicleCode;
        this.vehicleType = vehicleType;
        this.vehicleModel = vehicleModel;
    }
}
