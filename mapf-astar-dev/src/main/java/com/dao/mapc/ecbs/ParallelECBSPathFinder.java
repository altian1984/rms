package com.dao.mapc.ecbs;

import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Point;

import java.util.*;
import java.util.concurrent.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * @author Mireille
 * @date 2025 09
 */
public class ParallelECBSPathFinder {

    private final double epsilon;
    private final PathCache cache = new PathCache();
    private final ExecutorService executor;

    public ParallelECBSPathFinder(double epsilon, int threadNum) {
        this.epsilon = epsilon;
        this.executor = Executors.newFixedThreadPool(threadNum);
    }

    public Map<String,List<Point>> findPaths(List<Agent> agents, GraphMap map) {
        PriorityQueue<CBSNode> open = new PriorityQueue<>(Comparator.comparingDouble(CBSNode::getPriority));

        // 根节点
        CBSNode root = new CBSNode();
        List<Future<?>> futures = new ArrayList<>();
        for (Agent agent : agents) {
            futures.add(executor.submit(() -> {
                List<Point> path = cache.getOrCompute(agent, map, new ArrayList<>());
                synchronized(root.paths) {
                    root.paths.put(agent.getId(), path);
                }
            }));
        }
        waitFutures(futures);
        root.updateCost();
        open.add(root);

        while (!open.isEmpty()) {
            CBSNode node = open.poll();
            Conflict conflict = node.selectConflict();
            if (conflict == null) return node.paths;

            for (String agentId : Arrays.asList(conflict.getAgent1(), conflict.getAgent2())) {
                List<Constraint> newConstraints = new ArrayList<>(node.constraints);
                newConstraints.add(new Constraint(agentId, conflict.getLocation(), conflict.getTime()));

                Map<String,List<Point>> newPaths = new HashMap<>(node.paths);

                Agent agent = agents.stream().filter(a -> a.getId().equals(agentId)).findFirst().orElse(null);
                if(agent == null) continue;

                // 并行计算受约束 agent 的路径
                Future<List<Point>> f = executor.submit(() -> cache.getOrCompute(agent, map, newConstraints));
                List<Point> newPath;
                try { newPath = f.get(); } catch (Exception e) { continue; }

                if (newPath == null) continue;
                newPaths.put(agentId, newPath);
                CBSNode child = new CBSNode(newPaths, newConstraints);
                open.add(child);
            }
        }
        return null;
    }

    private void waitFutures(List<Future<?>> futures) {
        for (Future<?> f : futures) {
            try { f.get(); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    public void shutdown() { executor.shutdown(); }
}
