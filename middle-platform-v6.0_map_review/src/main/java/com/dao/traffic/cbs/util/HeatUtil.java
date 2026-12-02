package com.dao.traffic.cbs.util;

/**
 * @author Jie.Tan
 * @date 2025/5/6 14:50
 */
public class HeatUtil {

    public static int getHeatValue(int avgWaitTime, int currentQueueLength, int a, int b) {
        return a * avgWaitTime + b * (currentQueueLength);
    }

}
