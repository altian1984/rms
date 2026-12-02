package com.dao.mapc.ecbs;

/**
 * @author Mireille
 * @date 2025 09
 */
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;

import java.util.*;

public class AStar {

    public static List<Point> findPath(Point start, Point goal, GraphMap map, List<Constraint> constraints) {
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingInt(n -> n.f));
        Map<Point, Integer> gScore = new HashMap<>();
        Map<Point, Point> cameFrom = new HashMap<>();

        Node startNode = new Node(start, 0, heuristic(start, goal), 0, null);
        open.add(startNode);
        gScore.put(start, 0);

        while (!open.isEmpty()) {
            Node current = open.poll();
            if (current.point.equals(goal)) return reconstructPath(cameFrom, current.point);

            for (Line line : current.point.getOutLines()) {
                Point next = line.getTarget();
                int tentativeG = (int) (current.g + line.getCost());
                if (isConstrained(next, tentativeG, constraints)) continue;

                if (tentativeG < gScore.getOrDefault(next, Integer.MAX_VALUE)) {
                    gScore.put(next, tentativeG);
                    cameFrom.put(next, current.point);
                    int f = tentativeG + heuristic(next, goal);
                    open.add(new Node(next, tentativeG, f, tentativeG, current.point));
                }
            }
        }
        return null;
    }

    private static boolean isConstrained(Point p, int t, List<Constraint> constraints) {
        for (Constraint c : constraints) {
            if (c.time == t && c.location.equals(p)) return true;
        }
        return false;
    }

    private static int heuristic(Point a, Point b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
    }

    private static List<Point> reconstructPath(Map<Point, Point> cameFrom, Point goal) {
        List<Point> path = new ArrayList<>();
        Point cur = goal;
        while (cur != null) {
            path.add(cur);
            cur = cameFrom.get(cur);
        }
        Collections.reverse(path);
        return path;
    }

    static class Node {
        Point point;
        int g, f, time;
        Point parent;
        Node(Point p, int g, int f, int time, Point parent) {
            this.point = p; this.g = g; this.f = f; this.time = time; this.parent = parent;
        }
    }
}