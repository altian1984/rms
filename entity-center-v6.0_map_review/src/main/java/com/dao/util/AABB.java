package com.dao.util;

import com.dao.entity.lock.Point;

/**
 * @author Jie.Tan
 * @date 2024/11/25 18:01
 */
public class AABB {

    public double minX, minY, maxX, maxY;

    public AABB(Point[] points) {
        // 初始化
        minX = Float.MAX_VALUE;
        minY = Float.MAX_VALUE;
        maxX = Float.MIN_VALUE;
        maxY = Float.MIN_VALUE;

        // 遍历所有点
        for (Point point : points) {
            double x = point.x;
            double y = point.y;
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
        }
    }

    // 构造函数
    public AABB(double minX, double minY, double maxX, double maxY) {
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
    }

    // 判断两个AABB是否碰撞
    public boolean isColliding(AABB other) {
        return !(this.maxX < other.minX ||
                this.minX > other.maxX ||
                this.maxY < other.minY ||
                this.minY > other.maxY);
    }

    public static boolean isColliding(AABB aabb1, AABB aabb2) {
        return aabb1.isColliding(aabb2);
    }

}
