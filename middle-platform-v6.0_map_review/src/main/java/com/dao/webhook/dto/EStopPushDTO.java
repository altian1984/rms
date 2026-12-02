package com.dao.webhook.dto;

import com.dao.traffic.estop.entity.EStopType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EStopPushDTO {
    private Integer siteId;

    /**
     * 唯一code
     */
    private String code;

    /**
     * 名称
     */
    private String name;

    /**
     * 组
     */
    private String group;

    /**
     * 地图id
     */
    private String mapId;

    /**
     * 类型
     */
    private EStopType estopType;

    /**
     * 是否激活
     */
    private boolean activated = false;

    /**
     * 逻辑区id
     */
    private String areaCode;
}
