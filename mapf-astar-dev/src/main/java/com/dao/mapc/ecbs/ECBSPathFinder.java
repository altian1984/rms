package com.dao.mapc.ecbs;

/**
 * @author Mireille
 * @date 2025 09
 */
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Point;

import java.util.*;

public class ECBSPathFinder {

    private final double epsilon;

    private final PathCache cache = new PathCache();

    public ECBSPathFinder(double epsilon) { this.epsilon = epsilon; }

    public Map<String, List<Point>> findPaths(List<Agent> agents, GraphMap map) {

        PriorityQueue<CBSNode> open = new PriorityQueue<>(Comparator.comparingDouble(CBSNode::getPriority));

        CBSNode root = new CBSNode();
        for (Agent agent : agents) {
            List<Point> path = cache.getOrCompute(agent, map, new ArrayList<>());
            root.paths.put(agent.getId(), path);
        }
        root.updateCost();
        open.add(root);

        while (!open.isEmpty()) {
            CBSNode node = open.poll();
            Conflict conflict = node.selectConflict();
            if (conflict == null) return node.paths;

            for (String agentId : Arrays.asList(conflict.getAgent1(), conflict.getAgent2())) {
                List<Constraint> newConstraints = new ArrayList<>(node.constraints);
                newConstraints.add(new Constraint(agentId, conflict.getLocation(), conflict.getTime()));

                Map<String, List<Point>> newPaths = new HashMap<>(node.paths);
                Agent agent = agents.stream().filter(a -> a.getId().equals(agentId)).findFirst().orElse(null);
                if (agent == null) continue;

                List<Point> newPath = cache.getOrCompute(agent, map, newConstraints);
                if (newPath == null) continue;

                newPaths.put(agentId, newPath);
                CBSNode child = new CBSNode(newPaths, newConstraints);
                open.add(child);
            }
        }

        return null;
    }
}
