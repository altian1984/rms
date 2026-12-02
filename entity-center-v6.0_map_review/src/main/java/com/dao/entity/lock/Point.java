package com.dao.entity.lock;

/**
 * @author Jie.Tan
 * @date 2020/8/31 9:37 AM
 */
public class Point {
    public double x;
    public double y;

    public Point() {
    }


    public int getX() {
        return Double.valueOf(x).intValue();
    }


    public int getY() {
        return Double.valueOf(y).intValue();
    }


    public Point(double x, double y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public String toString() {
        return "Point{" +
                "x=" + x +
                ", y=" + y +
                '}';
    }

    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public double dot(Point point) {
        return x * point.x + y * point.y;
    }

    public Point normal() {
        return new Point(-1 * y, x);
    }

    public Point normalize() {
        double d = Math.sqrt(x * x + y * y);
        if (d == 0) {
            d = 1;
        }
        return new Point(x / d, y / d);
    }
}