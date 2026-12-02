package com.dao.mapc.pymap;

import com.dao.entity.geometry.Dimension;
import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2025/3/11 11:32
 */
@Data
public class Agent {
    String id; // 智能体ID
    String startNodeId; // 起始节点ID
    String goalNodeId; // 目标节点ID
    Point start; // 起始位置
    Point goal; // 目标位置

    Dimension dimension;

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

    public Agent(Point start, Point goal) {
        this.start = start;
        this.goal = goal;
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
