package com.dao.mapc.arithmetic;

import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/3/11 11:32
 */
@Data
public class Agent {
    public String id; // 智能体ID
    public String startNodeId; // 起始节点ID
    public String goalNodeId; // 目标节点ID
    public Point start; // 起始位置
    public Point goal; // 目标位置
    public boolean isEmpty = true; // 空车

    public Agent() {

    }

    public Agent(String id) {
        this.id = id;
    }

    public Agent(String id, String startNodeId, String goalNodeId, Point start, Point goal) {
        this.id = id;
        this.startNodeId = startNodeId;
        this.goalNodeId = goalNodeId;
        this.start = start;
        this.goal = goal;
    }

    public Agent(String id, String startNodeId, String goalNodeId) {
        this.id = id;
        this.startNodeId = startNodeId;
        this.goalNodeId = goalNodeId;
    }

    @Override
    public String toString() {
        return "Agent{" +
                "id='" + id + '\'' +
                ", startNodeId='" + startNodeId + '\'' +
                ", goalNodeId='" + goalNodeId + '\'' +
                ", start=" + start +
                ", goal=" + goal +
                '}';
    }
}
