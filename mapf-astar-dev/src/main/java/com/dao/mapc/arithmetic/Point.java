package com.dao.mapc.arithmetic;

/**
 * @author Jie.Tan
 * @date 2025/3/11 11:28
 */
public class Point {

    private final int x;
    private final int y;

    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public Point() {
        this.x = 0;
        this.y = 0;
    }

    public Point(Float x, Float y) {
        this.x = x.intValue();
        this.y = y.intValue();
    }

    public int getX() { return x; }
    public int getY() { return y; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Point point = (Point) o;
        return x == point.x && y == point.y;
    }

    public boolean equalsNodePoint(NodePoint o) {
        if (o == null) return false;
        return x == o.getX() && y == o.getY();
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
