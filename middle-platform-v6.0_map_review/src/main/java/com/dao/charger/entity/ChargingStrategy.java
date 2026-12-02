package com.dao.charger.entity;

import com.dao.entity.common.BaseEntity;
import com.dao.entity.resource.ResourceGroup;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-07-25 13:46
 */
@Data
@Document(collection = "DaoChargingStrategy")
public class ChargingStrategy extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    /**
     * 闲时策略Id
     */
    private String idleHoursStrategyId;

    /**
     * 充电策略名称
     */
    private String name;

    /**
     * 充电策略描述
     */
    private String desc;

    /**
     * 策略code（资源绑定用）
     */
    private String code;

    /**
     * 区域id
     */
    private Integer siteId;

    /**
     * 是否是全局策略
     */
    private Boolean isGlobal = true;

    /**
     * 优先级
     */
    private Integer priority = 5;

    /**
     * 当前的充电策略类型
     */
    private ChargingStrategyType chargingStrategyType;

    /**
     * 充电策略是标准还是闲时
     */
    private Map<ChargingStrategyType, ChargingStrategyValue> strategyValue;
}
