package com.dao.traffic.cbs.model;

import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/5/8 17:15
 */
@Data
public class HeatData {
    int heat;
    long time;

    public HeatData(int heat, long time) {
        this.heat = heat;
        this.time = time;
    }
}
