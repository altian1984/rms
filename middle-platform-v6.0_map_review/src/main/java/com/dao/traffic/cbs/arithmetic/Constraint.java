package com.dao.traffic.cbs.arithmetic;


import lombok.Data;
import lombok.Getter;

/**
 * @author Jie.Tan
 * @date 2025/3/11 11:14
 */
@Getter
@Data
public class Constraint {
    // Getter方法
    private final String agentId;
    private final Point position;
    private final Point positionTo; // 仅边约束有效
    private final int time;

    // 顶点约束构造函数
    public Constraint(String agentId, Point position, int time) {
        this(agentId, position, null, time);
    }

    // 边约束构造函数
    public Constraint(String agentId, Point positionFrom, Point positionTo, int time) {
        this.agentId = agentId;
        this.position = positionFrom;
        this.positionTo = positionTo;
        this.time = time;
    }

    // 判断是否为边约束
    public boolean isEdgeConstraint() {
        return positionTo != null;
    }
}
