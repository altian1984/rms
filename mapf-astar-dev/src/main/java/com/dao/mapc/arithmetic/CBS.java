package com.dao.mapc.arithmetic;

/**
 * @author Mireille
 * @date 2025 09
 */
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import lombok.Data;

import java.util.*;

public class CBS {

    @Data
    static class Agent {
        int id;
        com.dao.mapf.pojo.map.Point start, goal;
        Agent(int id, com.dao.mapf.pojo.map.Point s, com.dao.mapf.pojo.map.Point g) {
            this.id = id; this.start = s; this.goal = g;
        }
    }

    static class Constraint {
        int agentId;
        int x, y, t;
        int x2, y2; // for edge conflict
        boolean isEdge;

        // 顶点约束
        Constraint(int agentId, int x, int y, int t) {
            this.agentId = agentId; this.x = x; this.y = y; this.t = t;
            this.isEdge = false;
        }

        // 边约束
        Constraint(int agentId, int x1, int y1, int x2, int y2, int t) {
            this.agentId = agentId; this.x = x1; this.y = y1;
            this.x2 = x2; this.y2 = y2; this.t = t;
            this.isEdge = true;
        }
    }

    static class Node {
        List<List<com.dao.mapf.pojo.map.Point>> paths;
        List<Constraint> constraints;
        int cost;

        Node(List<List<com.dao.mapf.pojo.map.Point>> paths, List<Constraint> constraints) {
            this.paths = paths;
            this.constraints = constraints;
            this.cost = paths.stream().mapToInt(List::size).sum();
        }
    }

    private final GraphMap graph;
    private final List<Agent> agents;

    public CBS(GraphMap graph, List<Agent> agents) {
        this.graph = graph;
        this.agents = agents;
    }

    public List<List<com.dao.mapf.pojo.map.Point>> search() {
        List<List<com.dao.mapf.pojo.map.Point>> initPaths = new ArrayList<>();
        for (Agent a : agents) {
            List<com.dao.mapf.pojo.map.Point> path = lowLevelAStar(graph, a, new ArrayList<>());
            if (path == null) return null;
            initPaths.add(path);
        }

        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingInt(n -> n.cost));
        open.add(new Node(initPaths, new ArrayList<>()));

        while (!open.isEmpty()) {
            Node node = open.poll();

            Conflict conflict = detectConflict(node.paths);
            if (conflict == null) return node.paths; // 找到解

            // 针对冲突，增加约束
            for (int i = 0; i < 2; i++) {
                List<Constraint> newConstraints = new ArrayList<>(node.constraints);

                if (!conflict.isEdge) {
                    if (i == 0)
                        newConstraints.add(new Constraint(conflict.agent1, conflict.x, conflict.y, conflict.t));
                    else
                        newConstraints.add(new Constraint(conflict.agent2, conflict.x, conflict.y, conflict.t));
                } else {
                    if (i == 0)
                        newConstraints.add(new Constraint(conflict.agent1, conflict.x, conflict.y, conflict.x2, conflict.y2, conflict.t));
                    else
                        newConstraints.add(new Constraint(conflict.agent2, conflict.x2, conflict.y2, conflict.x, conflict.y, conflict.t));
                }

                List<List<com.dao.mapf.pojo.map.Point>> newPaths = new ArrayList<>(node.paths);
                Agent a = agents.get(newConstraints.get(newConstraints.size()-1).agentId);

                List<com.dao.mapf.pojo.map.Point> newPath = lowLevelAStar(graph, a, newConstraints);
                if (newPath == null) continue;

                newPaths.set(a.id, newPath);
                open.add(new Node(newPaths, newConstraints));
            }
        }
        return null;
    }

    // ================= 冲突检测 =================
    private static class Conflict {
        int agent1, agent2, x, y, x2, y2, t;
        boolean isEdge;

        // 顶点冲突
        Conflict(int a1, int a2, int x, int y, int t) {
            this.agent1 = a1; this.agent2 = a2;
            this.x = x; this.y = y; this.t = t;
            this.isEdge = false;
        }

        // 边冲突
        Conflict(int a1, int a2, int x, int y, int x2, int y2, int t) {
            this.agent1 = a1; this.agent2 = a2;
            this.x = x; this.y = y; this.x2 = x2; this.y2 = y2; this.t = t;
            this.isEdge = true;
        }
    }

    private Conflict detectConflict(List<List<com.dao.mapf.pojo.map.Point>> paths) {
        int maxT = paths.stream().mapToInt(List::size).max().orElse(0);
        for (int t = 0; t < maxT; t++) {
            // 顶点冲突
            Map<String, Integer> occupied = new HashMap<>();
            for (int i = 0; i < paths.size(); i++) {
                com.dao.mapf.pojo.map.Point p = t < paths.get(i).size() ? paths.get(i).get(t) : paths.get(i).get(paths.get(i).size()-1);
                String key = p.getX() + "," + p.getY() + "," + t;
                if (occupied.containsKey(key)) {
                    return new Conflict(occupied.get(key), i, p.getX(), p.getY(), t);
                }
                occupied.put(key, i);
            }

            // 边冲突
            for (int i = 0; i < paths.size(); i++) {
                com.dao.mapf.pojo.map.Point p1a = t < paths.get(i).size() ? paths.get(i).get(t) : paths.get(i).get(paths.get(i).size()-1);
                com.dao.mapf.pojo.map.Point p1b = (t+1 < paths.get(i).size()) ? paths.get(i).get(t+1) : p1a;

                for (int j = i+1; j < paths.size(); j++) {
                    com.dao.mapf.pojo.map.Point p2a = t < paths.get(j).size() ? paths.get(j).get(t) : paths.get(j).get(paths.get(j).size()-1);
                    com.dao.mapf.pojo.map.Point p2b = (t+1 < paths.get(j).size()) ? paths.get(j).get(t+1) : p2a;

                    if (p1a.getX() == p2b.getX() && p1a.getY() == p2b.getY()
                            && p2a.getX() == p1b.getX() && p2a.getY() == p1b.getY()) {
                        return new Conflict(i, j, p1a.getX(), p1a.getY(), p1b.getX(), p1b.getY(), t+1);
                    }
                }
            }
        }
        return null;
    }

    // ================= A* =================
    private List<com.dao.mapf.pojo.map.Point> lowLevelAStar(GraphMap graph, Agent agent, List<Constraint> constraints) {
        PriorityQueue<com.dao.mapf.pojo.map.Point> open = new PriorityQueue<>(Comparator.comparingInt(com.dao.mapf.pojo.map.Point::f));
        Map<com.dao.mapf.pojo.map.Point, com.dao.mapf.pojo.map.Point> parent = new HashMap<>();
        Map<com.dao.mapf.pojo.map.Point, Integer> gScore = new HashMap<>();
        Set<com.dao.mapf.pojo.map.Point> closed = new HashSet<>();

        com.dao.mapf.pojo.map.Point start = graph.findPoint(agent.start.getId());
        com.dao.mapf.pojo.map.Point goal = graph.findPoint(agent.goal.getId());

        start.setGScore(0);
        start.setHScore(Math.abs(start.getX() - goal.getX()) + Math.abs(start.getY() - goal.getY()));
        open.add(start);
        gScore.put(start, 0);

        while (!open.isEmpty()) {
            com.dao.mapf.pojo.map.Point cur = open.poll();
            if (cur.equals(goal)) {
                List<com.dao.mapf.pojo.map.Point> path = new ArrayList<>();
                while (cur != null) {
                    path.add(cur);
                    cur = parent.get(cur);
                }
                Collections.reverse(path);
                return path;
            }

            closed.add(cur);

            for (Line line : cur.getOutLines()) {
                com.dao.mapf.pojo.map.Point next = line.getTarget();
                int tentativeG = gScore.get(cur) + (int)Math.round(line.getCost());

                if (violatesConstraint(agent.id, cur, next, tentativeG, constraints)) continue;
                if (closed.contains(next)) continue;

                if (tentativeG < gScore.getOrDefault(next, Integer.MAX_VALUE)) {
                    parent.put(next, cur);
                    next.setGScore(tentativeG);
                    next.setHScore(Math.abs(next.getX() - goal.getX()) + Math.abs(next.getY() - goal.getY()));
                    gScore.put(next, tentativeG);
                    open.add(next);
                }
            }
        }
        return null;
    }

    private boolean violatesConstraint(int agentId, com.dao.mapf.pojo.map.Point from, com.dao.mapf.pojo.map.Point to, int t, List<Constraint> constraints) {
        for (Constraint c : constraints) {
            if (c.agentId != agentId) continue;
            // 顶点约束
            if (!c.isEdge && c.x == to.getX() && c.y == to.getY() && c.t == t) return true;
            // 边约束
            if (c.isEdge && c.x == from.getX() && c.y == from.getY()
                    && c.x2 == to.getX() && c.y2 == to.getY()
                    && c.t == t) return true;
        }
        return false;
    }

    // ================= Demo =================
    public static void main(String[] args) {
        GraphMap graph = new GraphMap();

        // 定义点
        com.dao.mapf.pojo.map.Point A = new com.dao.mapf.pojo.map.Point("A", 0, 0);
        com.dao.mapf.pojo.map.Point B = new com.dao.mapf.pojo.map.Point("B", 1, 0);
        com.dao.mapf.pojo.map.Point C = new com.dao.mapf.pojo.map.Point("C", 1, 1);
        com.dao.mapf.pojo.map.Point D = new com.dao.mapf.pojo.map.Point("D", 0, 1);

        // 定义边
        graph.addLine(A, B, 1.0);
        graph.addLine(B, C, 1.0);
        graph.addLine(C, D, 1.0);
        graph.addLine(D, A, 1.0);
        graph.addLine(A, C, 2.0);
        graph.addLine(B, D, 2.0);

        // 定义两个 agent
        Agent ag1 = new Agent(0, A, C);
        Agent ag2 = new Agent(1, C, A);

        CBS cbs = new CBS(graph, Arrays.asList(ag1, ag2));
        List<List<com.dao.mapf.pojo.map.Point>> result = cbs.search();

        if (result != null) {
            for (int i = 0; i < result.size(); i++) {
                System.out.println("Agent " + i + " path:");
                for (com.dao.mapf.pojo.map.Point p : result.get(i)) {
                    System.out.print(p.getId() + " ");
                }
                System.out.println();
            }
        } else {
            System.out.println("No solution found.");
        }
    }
}

