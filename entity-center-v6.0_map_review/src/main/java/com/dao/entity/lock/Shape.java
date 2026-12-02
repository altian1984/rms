package com.dao.entity.lock;

/**
 * @author Jie.Tan
 * @date 2020/8/31 9:27 AM
 */
public abstract class Shape {
    public abstract Point getNode(int i, Point Axis);
    public abstract Point[] getAxes();
    public abstract int getNumOfNodes();
}
