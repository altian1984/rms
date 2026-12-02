package com.dao.charger.dto;

import com.dao.entity.common.BaseEntity;
import com.dao.entity.resource.ResourceGroup;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.util.List;

@Data
public class ChargeStrategyDTO extends BaseEntity {
    /**
     * 充电策略Id
     */
    private String id;

    /**
     * 充电策略资源组code
     */
    private String code;

    /**
     * 策略名称
     */
    private String name;

    /**
     * 策略描述
     */
    private String desc;

    /**
     * 是否全局策略
     */
    private Boolean isGlobal;

    //显示当前充电策略所在的 资源组
    @Transient
    private List<ResourceGroup> resourceGroups;

}
