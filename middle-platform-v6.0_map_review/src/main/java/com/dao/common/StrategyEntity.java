package com.dao.common;

import com.dao.charger.dto.IdleHoursQuantumDTO;
import com.dao.entity.common.BaseEntity;
import lombok.Data;

import java.util.List;

@Data
public class StrategyEntity extends BaseEntity {

    private Integer siteId;

    private String name;

    private String desc;

    /**
     * 时间段
     */
    private List<IdleHoursQuantumDTO> idleHoursQuantumDTOS;

    /**
     * vehicle空闲的百分比
     */
    private Integer vehicleStandbyPercent;

    /**
     * 使用空闲时间段闲时规则
     */
    private Boolean useIdleHours;

    /**
     * 使用vehicle空闲百分比规则
     */
    private Boolean useVehicleStandByPercent;

    /**
     * 是否可用false可用，true不可用
     */
    private boolean disabled = false;
}
