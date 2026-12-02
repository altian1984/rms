package com.dao.mapc.pymap;

import com.dao.matrixMap.entity.Relation;
import lombok.Getter;
import lombok.Setter;

/**
 * @author Jie.Tan
 * @date 2025/3/11 11:28
 */
public class Point {

    @Setter
    public String nodeId;
    @Getter
    public int x;
    @Getter
    public int y;

    public Relation preRelation;

    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public Point() {
        this.x = 0;
        this.y = 0;
    }

    public Point(String nodeId) {
        this.nodeId = nodeId;
    }

    public Point(String nodeId, int x, int y) {
        this.nodeId = nodeId;
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Point point = (Point) o;
        return x == point.x && y == point.y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }

    public void setPreRelation(Relation preRelation) {
        this.preRelation = preRelation;
    }

    public Relation getPreRelation() {
        return preRelation;
    }
}
