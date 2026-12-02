package com.dao.mapc.util;

import com.dao.mapc.TimeInfo;
import org.springframework.data.mongodb.core.aggregation.ArrayOperators;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2025/1/3 11:34
 */
public class TimeUtil {

    public static boolean isInRange(long n, long b, long c) {
        return n >= Math.min(b, c) && n <= Math.max(b, c);
    }

    public static int countInTimeRange(long n, Map<String, TimeInfo> timeInfoMap) {
        int count = 0;
        for (TimeInfo timeInfo: timeInfoMap.values()) {
            if (TimeUtil.isInRange(n, timeInfo.getAtTime(), timeInfo.getLeaveTime())) {
                count++;
            }
        }
        return count;
    }

    public static int isOverlap(long start, long end, Map<String, TimeInfo> timeInfoMap) {
        int count = 0;
        Interval interval = new Interval(start, end);
        for (TimeInfo timeInfo: timeInfoMap.values()) {
            Interval interval1 = new Interval(timeInfo.getAtTime(), timeInfo.getLeaveTime());
            if (interval.hasOverlap(interval1)) {
                count++;
            }
        }
        return count;
    }

}
