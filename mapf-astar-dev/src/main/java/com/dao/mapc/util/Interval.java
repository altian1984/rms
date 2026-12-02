package com.dao.mapc.util;

/**
 * @author Jie.Tan
 * @date 2025/1/6 16:22
 */
public class Interval {

    public long start;
    public long end;

    public Interval(long start, long end) {
        this.start = start;
        this.end = end;
    }

    // 判断两个区间是否有交集
    public boolean hasOverlap(Interval other) {
        return !(this.end < other.start || other.end < this.start);
    }

}
