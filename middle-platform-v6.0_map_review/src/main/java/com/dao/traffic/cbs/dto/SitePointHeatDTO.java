package com.dao.traffic.cbs.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2025/5/28 18:04
 */
@Data
@NoArgsConstructor
public class SitePointHeatDTO {

    boolean isActive; // 是否激活

    Map<String, Integer> heatMap = new HashMap<>(); // 点位热度

    Map<String, Integer> realTimeHeatMap = new HashMap<>(); // 实时热度

    Map<String, Integer> futureHeatMap = new HashMap<>(); // 预测热度

    // Clear数据
    public void clear() {
        heatMap.clear();
        realTimeHeatMap.clear();
        futureHeatMap.clear();
    }

}
