package com.dao.mapc.pymap;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.matrixMap.entity.Relation;
import lombok.Setter;

import java.util.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;
import java.util.Set;

/**
 * @author Jie.Tan
 * @date 2025/3/11 17:47
 */

// 时空 A* 规划器类
class STPlanner {

    @Setter
    private GraphMap graphMap;

//    private int gridSize;
    private int robotRadius;
    private List<Point> staticObstacles;
    // 设置最大迭代次数
    @Setter
    private int maxIter;
    // 设置调试模式
    @Setter
    private boolean debug;

    // 构造函数，初始化规划器的参数
    public STPlanner(GraphMap graphMap, int robotRadius, List<Point> staticObstacles) {
        this.graphMap = graphMap;
        this.robotRadius = robotRadius;
        this.staticObstacles = staticObstacles;
        this.maxIter = Integer.MAX_VALUE;
        this.debug = false;
    }

    // 规划方法，计算智能体从起始点到目标点的路径
    public List<Point> plan(Point start, Point goal, Map<Integer, Set<Point>> constraints, Map<Integer, Set<Point>> semiDynamicObstacles) {
        PriorityQueue<Node> openSet = new PriorityQueue<>();
        Map<Node, Node> cameFrom = new HashMap<>();

        Map<String, Integer> gScore = new HashMap<>();
        Map<String, Integer> fScore = new HashMap<>();

        com.dao.mapf.pojo.map.Point startPoint = graphMap.getPointMap().get(start.nodeId);

        Node startNode = new Node(new Point(start.nodeId, startPoint.getX(), startPoint.getY()), 0);
        openSet.add(startNode);
        String startNodeKey = getNodeKey(startNode.point, startNode.time);
        gScore.put(startNodeKey, 0);
        fScore.put(startNodeKey, heuristic(start, goal));

        int iter = 0;
        while (!openSet.isEmpty() && iter < maxIter) {
            iter++;
            Node current = openSet.poll();
            String currentNodeKey = getNodeKey(current.point, current.time);
            String currentNodeId = current.point.nodeId;

            if (current.point.nodeId.equals(goal.nodeId)) {
                return reconstructPath(cameFrom, current);
            }

            List<Node> neighbors = getNeighbors(current, constraints, semiDynamicObstacles);
            for (Node neighbor : neighbors) {
                String neighborNodeKey = getNodeKey(neighbor.point, neighbor.time);
                // int distance = Math.abs(current.point.x - neighbor.point.x) + Math.abs(current.point.y -neighbor.point.y);
                try {
                    int tentativeGScore = gScore.get(currentNodeKey) + 1;
                    if (tentativeGScore < gScore.getOrDefault(neighborNodeKey, Integer.MAX_VALUE)) {
                        cameFrom.put(neighbor, current);
                        gScore.put(neighborNodeKey, tentativeGScore);
                        int heuristic = heuristic(neighbor.point, goal);
                        fScore.put(neighborNodeKey, tentativeGScore + heuristic);

                        int neighborDistance = Math.abs(neighbor.point.getX() - current.point.getX()) + Math.abs(neighbor.point.getY() - current.point.getY());
                        // 计算新节点的g值和h值
                        int newG = current.g + neighborDistance; // 每步 成本为1
                        int newH = heuristic(neighbor.point, goal);
                        neighbor.g = newG;
                        neighbor.h = newH;

                        if (!openSet.contains(neighbor)) {
                            openSet.add(neighbor);
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    System.out.println("currentNodeId:" + currentNodeId);
                }
            }
        }

        if (debug) {
            System.out.println("STPlanner: No path found within the maximum iterations.");
        }
        return new ArrayList<>();
    }

    // 获取节点的邻居节点
    private List<Node> getNeighbors(Node node, Map<Integer, Set<Point>> constraints, Map<Integer, Set<Point>> semiDynamicObstacles) {
        List<Node> neighbors = new ArrayList<>();

        String nodeId = node.point.nodeId;

        int time = node.time + 1;
        int x = node.point.x;
        int y = node.point.y;

        com.dao.mapf.pojo.map.Point point = graphMap.getPointMap().get(nodeId);

        // 生成所有可能的下一步移动（包括静止）
        for (Line line: point.getOutLines()) {
            com.dao.mapf.pojo.map.Point targetPoint = line.getTarget();
            Point newPoint = new Point(targetPoint.getX(), targetPoint.getY());
            newPoint.setNodeId(targetPoint.getId());

            int distance = Math.abs(targetPoint.getX() - point.getX()) + Math.abs(targetPoint.getY() - point.getY());
            int newTime = node.time + distance;

            // 检查新位置是否在网格内，是否为静态障碍物，是否违反约束
            if (isValid(newPoint, newTime, constraints, semiDynamicObstacles)) {
                Node newNode = new Node(newPoint, newTime);
                neighbors.add(newNode);
                if (line.getRef() instanceof Relation) {
                    Relation relation = (Relation) line.getRef();
                    newNode.setPreRelation(relation);
                    break;
                }
            }
        }
        return neighbors;
    }

    // 检查位置是否有效
    private boolean isValid(Point point, int time, Map<Integer, Set<Point>> constraints, Map<Integer, Set<Point>> semiDynamicObstacles) {

        // 检查是否为静态障碍物
        if (staticObstacles.contains(point)) {
            return false;
        }
        // 检查是否违反动态约束
        if (constraints != null && constraints.containsKey(time) && constraints.get(time).contains(point)) {
            return false;
        }
        // 检查是否与半动态障碍物冲突
        if (semiDynamicObstacles != null && semiDynamicObstacles.containsKey(time) && semiDynamicObstacles.get(time).contains(point)) {
            return false;
        }
        return true;
    }

    // 启发式函数，计算两点之间的曼哈顿距离
    private int heuristic(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    private String getNodeKey(Point point, int time) {
        return point.nodeId + "," + time;
    }

    // 重构路径
    private List<Point> reconstructPath(Map<Node, Node> cameFrom, Node current) {
        List<Point> path = new ArrayList<>();
        while (cameFrom.containsKey(current)) {
            if (current.getPreRelation() != null) {
                current.point.setPreRelation(current.getPreRelation());
            }
            path.add(0, current.point);
            current = cameFrom.get(current);
        }
        if (current.getPreRelation() != null) {
            current.point.setPreRelation(current.getPreRelation());
        }
        path.add(0, current.point);
        return path;
    }

    // 内部类，表示时空节点
    private static class Node implements Comparable<Node> {
        String nodeKey;
        Point point;
        int time;
        int g;          // 实际成本（已走步数）
        int h;          // 启发式成本（到终点的估计）

        Relation preRelation;

        Node(Point point, int time) {
            this.point = point;
            this.time = time;
        }

        // 总成本（用于优先队列排序）
        public int f() {
            return g + h;
        }

        @Override
        public int compareTo(Node other) {
            return Integer.compare(this.f(), other.f());
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Node node = (Node) o;
            return time == node.time && point.equals(node.point);
        }

        @Override
        public int hashCode() {
            return Objects.hash(point, time);
        }

        public void setPreRelation(Relation preRelation) {
            this.preRelation = preRelation;
        }

        public Relation getPreRelation() {
            return preRelation;
        }
    }
}

