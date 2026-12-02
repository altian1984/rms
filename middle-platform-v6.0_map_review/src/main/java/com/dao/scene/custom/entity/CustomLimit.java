package com.dao.scene.custom.entity;


import lombok.Data;

import java.util.List;

@Data
public class CustomLimit {

    /**
     * 可接小车电量约束
     */
    private Integer vehicleBatteryLimit;

    /**
     * 可接小车容器约束
     */
    private Integer canUseContainerCountLimit;

    /**
     * 可接小车容器规格约束
     */
    private List<String> canUseContainerTypeLimit;

    /**
     * 可用载具规格约束
     */
    private List<String> canUseLoadTypeLimit;


    /**
     * 是否要求的载具ID必须有待命车辆持有 默认不需要
     */
    private Boolean isLimitStandBy = false;

    /**
     * 是否可以使用工作中的载具
     */
    private Boolean canUseWorkLimit = false;

    /**
     * 是否可以使用维护中的指定小车
     */
    private Boolean canUseMaintainVehicle = true;

    /**
     * 不限制-null/none，满-full，空-empty
     */
    private String useLoadFull;

    /**
     * 使用多逻辑区
     */
    private Boolean useMultipleLogic = false;

}
