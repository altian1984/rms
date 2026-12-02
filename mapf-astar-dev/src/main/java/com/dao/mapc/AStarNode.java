package com.dao.mapc;


import com.dao.mapc.arithmetic.Point;
import com.dao.matrixMap.entity.Relation;
import com.dao.mapf.pojo.map.Line;
import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/3/13 17:14
 */
@Data
public class AStarNode implements Comparable<AStarNode> {

    final String nodeId; // 节点唯一标识
    Point position; // 当前位置
    double angle; // 角度

    final double g;          // 实际成本（已走步数）
    final double h;          // 启发式成本（到终点的估计）
    final AStarNode parent;
    final Relation preRelation;
    final Line preLine;
    final int time;       // 时间步长


    AStarNode(String nodeId, Point position, int time, double g, double h, AStarNode parent, Relation preRelation, Line preLine) {
        this.nodeId = nodeId;
        this.position = position;
        this.time = time;
        this.g = g;
        this.h = h;
        this.parent = parent;
        this.preRelation = preRelation;
        this.preLine = preLine;
    }

    private double f;

    // 总成本（用于优先队列排序）
    public double f() {
        double fd = g + h;
        this.f = (int) Math.round(fd);
        return this.f;
    }

    @Override
    public int compareTo(AStarNode other) {
        return Double.compare(this.f(), other.f());
    }

}
