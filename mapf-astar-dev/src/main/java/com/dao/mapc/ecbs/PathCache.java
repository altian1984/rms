package com.dao.mapc.ecbs;

/**
 * @author Mireille
 * @date 2025 09
 */
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Point;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PathCache {
//    private final Map<String, List<Point>> cache = new HashMap<>();
//
//    public List<Point> getOrCompute(Agent agent, GraphMap map, List<Constraint> constraints) {
//        String key = agent.getId() + "-" + constraints.hashCode();
//        if (cache.containsKey(key)) return cache.get(key);
//
//        List<Point> path = AStar.findPath(agent.getStart(), agent.getGoal(), map, constraints);
//        cache.put(key, path);
//        return path;
//    }

    // --- 增强版 ---
    /**
     * 缓存路径
     */
    private final Map<String,List<Point>> cache = new ConcurrentHashMap<>();

    /**
     * 从缓存中获取路径
     */
    public List<Point> getOrCompute(Agent agent, GraphMap map, List<Constraint> constraints) {
        String key = agent.getId() + "-" + constraints.hashCode();
        return cache.computeIfAbsent(key, k -> AStar.findPath(agent.getStart(), agent.getGoal(), map, constraints));
    }
}