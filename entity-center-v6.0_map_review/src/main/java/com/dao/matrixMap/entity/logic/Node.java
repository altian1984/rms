package com.dao.matrixMap.entity.logic;

import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2020/8/31 9:37 AM
 */
@Data
public class Node {
    public double x;
    public double y;

    public Node(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public Node(){

    }

    public double dot(Node node) {
        // Dot Product between this vector and the passed one
        return x * node.x + y * node.y;
    }

    public Node normal() {
        // The normal of this vector
        return new Node(-1 * y, x);
    }

    public Node normalize() {
        // The unit vector of this one
        double d = Math.sqrt(x * x + y * y);
        if (d == 0) {
            d = 1;
        }
        return new Node(x / d, y / d);
    }
}