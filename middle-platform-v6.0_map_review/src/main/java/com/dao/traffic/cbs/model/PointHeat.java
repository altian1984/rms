package com.dao.traffic.cbs.model;

import lombok.Data;
import lombok.NoArgsConstructor;


import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;


/**
 * 点位热度
 * @author Jie.Tan
 * @date 2025/5/6 11:09
 */
@Data
@NoArgsConstructor
public class PointHeat {

    // 存储各点当前热度
    Map<String, HeatData> heatMap = new NullSafeConcurrentMap<>();

    // 存储各点历史热度
    Map<String, Integer> historyHeatMap = new NullSafeConcurrentMap<>();

}
