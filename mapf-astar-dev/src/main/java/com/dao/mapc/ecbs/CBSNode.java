package com.dao.mapc.ecbs;

/**
 * @author Mireille
 * @date 2025 09
 */
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Point;

import java.util.*;

public class CBSNode {
    public Map<String, List<Point>> paths = new HashMap<>();
    public List<Constraint> constraints = new ArrayList<>();
    public double cost;

    public CBSNode() {}
    public CBSNode(Map<String, List<Point>> paths, List<Constraint> constraints) {
        this.paths.putAll(paths);
        this.constraints.addAll(constraints);
        updateCost();
    }

    public void updateCost() {
        cost = paths.values().stream().mapToDouble(List::size).sum();
    }

    public double getPriority() {
        return cost + constraints.size() * 0.1; // 权重可调
    }

    public Conflict selectConflict() {
        return ConflictFinder.findCardinalConflict(paths);
    }
}
