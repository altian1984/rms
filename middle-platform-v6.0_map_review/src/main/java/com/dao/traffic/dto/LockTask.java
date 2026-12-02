package com.dao.traffic.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LockTask {
    /**
     * 锁格任务ID
     */
    private String lockTaskId;
    
    /**
     * 区域ID
     */
    private Integer siteId;

    /**
     * 逻辑区ID
     */
    private String areaCode;

    /**
     * 车辆ID
     */
    private String vehicleUniqueId;

    /**
     * 锁格点位列表
     */
    private List<LockArea> lockAreaList;

    /**
     * 是否成功锁格
     */
    private Boolean isLocked;
}
