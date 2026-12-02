package com.dao.task.dto;

import lombok.Data;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-04-10 17:36
 */
@Data
public class VehicleTaskDTO {

    private List<String> taskIdList;
    private Integer siteId;
    private Integer value;
    private Boolean isForce = false;
    private Boolean taskIsNew = false;

    private String loadLocationId;

    private String storageType;

    private Boolean switchingVehicle;
    /**
     * 换车任务释放资源方式
     * removeLock //只清除小车锁
     * vehicleLogout //注销小车
     */
    private String releaseResourceMode;
}
