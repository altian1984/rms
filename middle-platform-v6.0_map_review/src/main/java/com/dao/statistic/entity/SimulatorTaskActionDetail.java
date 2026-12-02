package com.dao.statistic.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SimulatorTaskActionDetail {
    /**
     * 动作
     */
    private String action;

    /**
     * 动作名称
     */
    private String actionName;

    /**
     * 平均动作次数
     */
    private Double actionCount;

    /**
     * 平均动作时间
     */
    private Double totalActionTime;

    /**
     * 单次动作时间
     */
    private Double averageActionTime;
}
