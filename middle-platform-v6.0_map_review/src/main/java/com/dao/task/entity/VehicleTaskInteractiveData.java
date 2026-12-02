package com.dao.task.entity;

import com.dao.util.Constant;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 任务-小车交互数据
 *
 * @author wallen
 * @date 2023/11/2 15:24
 */
@Data
public class VehicleTaskInteractiveData {
    /**
     * 小车id
     */
    private String vehicleCode;
    private Integer siteId;
    /**
     * 小车类型
     */
    private String vehicleType;
    /**
     * 任务id
     */
    private String taskId;

    /**
     * 交互步骤数据(key:step)
     */
    private Map<Integer, VehicleTaskInteractiveStepData> interactiveStepDataMap = new HashMap<>();

    /**
     * 拼接内存中map的key
     *
     * @return
     */
    public String getMapKey() {
        return this.getSiteId() + Constant.HYPHEN + this.getVehicleType() + Constant.HYPHEN + this.getVehicleCode();
    }
}
