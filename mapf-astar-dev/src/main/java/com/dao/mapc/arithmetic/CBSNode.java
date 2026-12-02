package com.dao.mapc.arithmetic;

import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author Jie.Tan
 * @date 2025/3/11 11:17
 */
@Data
class CBSNode implements Comparable<CBSNode> {
    Map<String, List<NodePoint>> paths; // 各智能体的路径
    Set<Constraint> constraints;
    int cost; // 路径总成本（如时间总和）

    public CBSNode() {

    }

    public CBSNode(Map<String, List<NodePoint>> paths, Set<Constraint> constraints, int cost) {
        this.paths = paths;
        this.constraints = constraints;
        this.cost = cost;
    }

    @Override
    public int compareTo(CBSNode other) {
        return Integer.compare(this.cost, other.cost);
    }
}
