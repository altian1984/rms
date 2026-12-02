package com.dao.traffic.dto;

import com.dao.entity.geometry.Dimension;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LockArea {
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
    private Integer logicId;

    /**
     * 位置ID
     */
    private String locationId;

    /**
     * 物理x坐标单位mm
     */
    private Integer x;

    /**
     * 物理y坐标单位mm
     */
    private Integer y;

    /**
     * 物理模型
     */
    private Dimension dimension;

    /**
     * 在点位的起始角度
     */
    private Integer sourceAngle;

    /**
     * 在点位的目标角度
     */
    private Integer targetAngle;

}
