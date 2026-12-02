package com.dao.traffic.cbs.arithmetic;

import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import lombok.Data;
import org.apache.commons.codec.binary.StringUtils;

import java.util.*;

/**
 * @author Jie.Tan
 * @date 2025/3/11 13:38
 */
public class AStarPlanner {


    /**
     * 规划路径（考虑障碍物和约束）
     * @param agent   目标智能体
     * @param map     地图信息
     * @param constraints 约束集合（可能为空）
     * @return 路径列表（从起点到终点），若无法规划返回null
     */
    public List<Point> findPath(Agent agent, GraphMap map, Set<Constraint> constraints) {
        // 初始化开放列表（按总成本排序）和封闭列表
        PriorityQueue<AStarNode> openList = new PriorityQueue<>();
        Map<String, AStarNode> closedList = new HashMap<>();

        // 起点和终点
        Point start = agent.getStart();
        Point goal = agent.getGoal();

        // 初始节点：时间步 从0开始
        AStarNode startNode = new AStarNode( agent.getStartNodeId(),start, 0, 0, heuristic(start, goal), null);
        openList.add(startNode);
        closedList.put(getNodeKey(start, 0), startNode);

        while (!openList.isEmpty()) {
            AStarNode currentNode = openList.poll();

            // 到达目标点：生成完整路径
            if (currentNode.position.equals(goal)) {
                return reconstructPath(currentNode);
            }

            String currentNodeNodeId = currentNode.getNodeId();
            com.dao.mapf.pojo.map.Point point = map.getPointMap().get(currentNodeNodeId);

            // 生成所有可能的下一步移动（包括静止）
            for (Line line: point.getOutLines()) {
                com.dao.mapf.pojo.map.Point targetPoint = line.getTarget();

                // 计算新位置（允许静止）
                Point newPos = new Point(
                        targetPoint.getX(),
                        targetPoint.getY()
                );

                // TODO: 跳过非法位置（超出地图或障碍物）
//                if (!map.isValid(newPos)) continue;

                // 新时间步 = 当前时间 + 1. TODO. 新时间精确计算
                int distance = (int) euclideanDistance2D(targetPoint.getX(), targetPoint.getY(), point.getX(), point.getY());
                int newTime = currentNode.time + distance;

                // 检查是否违反约束
                if (violatesConstraint(agent.getId(), newPos, currentNode.position, newTime, constraints)) {
                    continue;
                }

                // 计算新节点的g值和h值
                int newG = currentNode.g + distance; // 每步 成本为1
                int newH = heuristic(newPos, goal);
                AStarNode newNode = new AStarNode(targetPoint.getId(), newPos, newTime, newG, newH, currentNode);

                // 检查是否已在封闭列表中（相同位置和时间步）
                String nodeKey = getNodeKey(newPos, newTime);
                AStarNode existingNode = closedList.get(nodeKey);

                if (existingNode == null || newNode.f() < existingNode.f()) {
                    openList.add(newNode);
                    closedList.put(nodeKey, newNode);
                }
            }
        }

        return null; // 无法找到路径
    }

    /**
     * 检查移动是否违反约束
     */
    private boolean violatesConstraint(String agentId, Point newPos, Point prevPos, int time, Set<Constraint> constraints) {
        for (Constraint c : constraints) {
            // 约束仅针对当前智能体
            if (StringUtils.equals(c.getAgentId(), agentId)) continue;

            // 时间匹配检查
            if (c.getTime() != time) continue;

            // 顶点约束检查
            if (!c.isEdgeConstraint() && newPos.equals(c.getPosition())) {
                return true;
            }

            // 边约束检查（从prevPos→newPos是否被禁止）
            if (c.isEdgeConstraint() && prevPos.equals(c.getPosition()) && newPos.equals(c.getPositionTo())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从终点节点回溯生成路径
     */
    private List<Point> reconstructPath(AStarNode node) {
        LinkedList<Point> path = new LinkedList<>();
        while (node != null) {
            path.addFirst(node.position);
            node = node.parent;
        }
        return path;
    }

    /**
     * 曼哈顿距离启发式
     */
    private int heuristic(Point a, Point b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
    }

    /**
     * 生成节点唯一标识（位置+时间）
     */
    private String getNodeKey(Point pos, int time) {
        return pos.getX() + "," + pos.getY() + "," + time;
    }

    // ----------------- 内部A*节点类 -----------------
    @Data
    private static class AStarNode implements Comparable<AStarNode> {
        final String nodeId; // 节点唯一标识
        final Point position; // 当前位置
        final int time;       // 时间步
        final int g;          // 实际成本（已走步数）
        final int h;          // 启发式成本（到终点的估计）
        final AStarNode parent;

        AStarNode(String nodeId, Point position, int time, int g, int h, AStarNode parent) {
            this.nodeId = nodeId;
            this.position = position;
            this.time = time;
            this.g = g;
            this.h = h;
            this.parent = parent;
        }

        // 总成本（用于优先队列排序）
        public int f() {
            return g + h;
        }

        @Override
        public int compareTo(AStarNode other) {
            return Integer.compare(this.f(), other.f());
        }
    }

    public static long euclideanDistance2D(int x1, int y1, int x2, int y2) {
        return Math.round(Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2)));
    }
}