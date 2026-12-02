package com.dao.charger.entity;

import com.dao.charger.dto.IdleHoursQuantumDTO;
import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/05/19
 */

@Data
@Document(collection = "DaoIdleHoursStrategy")
public class IdleHoursStrategy extends BaseEntity {
    @Id
    private String id;

    /**
     * 充电策略Id
     */
    private String chargeStrategyId;

    private Integer siteId;

    /**
     * 闲时充电的时间段
     */
    private List<IdleHoursQuantumDTO> idleHoursQuantumDTOS;

    /**
     * vehicle空闲的分钟数
     */
    private Integer vehicleStandbyMinute;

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
}
