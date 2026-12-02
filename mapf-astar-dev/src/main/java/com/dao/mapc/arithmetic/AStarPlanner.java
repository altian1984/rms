package com.dao.mapc.arithmetic;

import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;

import com.dao.matrixMap.entity.Relation;
import lombok.Data;
import org.springframework.util.CollectionUtils;

import java.util.*;


/**
 * @author Jie.Tan
 * @date 2025/3/11 13:38
 */
public class AStarPlanner {

    // AGV不能走的点
    private final Map<String, List<String>> heavyVehicleBlockLocationsMap;

    // 空车系数
    private final Double coefficientOfEmptyVehicleInStorage;

    // 重车系数
    private final Double coefficientOfHeavyVehicleInStorage;

    // 地图的存储点
    private final Set<String> mapStorageLocationIds;

    // 单次搜寻次数上限
    private final Integer singleSearchCountLimit;

    public AStarPlanner() {
        this.heavyVehicleBlockLocationsMap = new HashMap<>();
        this.mapStorageLocationIds = new HashSet<>();
        this.coefficientOfEmptyVehicleInStorage = 1.0;
        this.coefficientOfHeavyVehicleInStorage = 1.0;
        this.singleSearchCountLimit = 50000;
    }

    public AStarPlanner(Map<String, List<String>> heavyVehicleBlockLocationsMap, Set<String> mapStorageLocationIds,
                        Double coefficientOfEmptyVehicleInStorage, Double coefficientOfHeavyVehicleInStorage, Integer singleSearchCountLimit) {
        this.heavyVehicleBlockLocationsMap = heavyVehicleBlockLocationsMap;
        this.mapStorageLocationIds = mapStorageLocationIds;
        this.coefficientOfEmptyVehicleInStorage = coefficientOfEmptyVehicleInStorage;
        this.coefficientOfHeavyVehicleInStorage = coefficientOfHeavyVehicleInStorage;
        this.singleSearchCountLimit = 50000;
    }

    /**
     * 规划路径（考虑障碍物和约束）
     * @param agent   目标智能体
     * @param map     地图信息
     * @param constraints 约束集合（可能为空）
     * @return 路径列表（从起点到终点），若无法规划返回null
     */
    public List<NodePoint> findPath(Agent agent, GraphMap map, Set<Constraint> constraints) {
        // 初始化开放列表（按总成本排序）和封闭列表
        PriorityQueue<AStarNode> openList = new PriorityQueue<>();
        Map<String, AStarNode> closedList = new HashMap<>();

        // 起点和终点
        Point start = agent.getStart();
        Point goal = agent.getGoal();

        // 初始节点：时间步 从0开始
        AStarNode startNode = new AStarNode( agent.getStartNodeId(),start, 0, 0, heuristic(start, goal), null, null);
        openList.add(startNode);
        closedList.put(getNodeKey(agent.getStartNodeId(), 0), startNode);

        int calcCount = 0;
        while (!openList.isEmpty()) {
            AStarNode currentNode = openList.poll();

            // 到达目标点：生成完整路径
            if (currentNode.getNodeId().equals(agent.getGoalNodeId())) {
                return reconstructPath(currentNode);
            }

            String currentNodeNodeId = currentNode.getNodeId();
            com.dao.mapf.pojo.map.Point point = map.getPointMap().get(currentNodeNodeId);

            // 生成所有可能的下一步移动（包括静止）
            for (Line line: point.getOutLines()) {
                com.dao.mapf.pojo.map.Point targetPoint = line.getTarget();

                // 计算新位置（允许静止）
                Point newPos = new Point(targetPoint.getX(), targetPoint.getY() );

                // 新时间步 = 当前时间 + 1. TODO. 新时间精确计算
                // int distance = (int) euclideanDistance2D(targetPoint.getX(), targetPoint.getY(), point.getX(), point.getY());
                int distance = Math.abs(targetPoint.getX() - point.getX()) + Math.abs(targetPoint.getY() - point.getY());
                int newTime = currentNode.time + 1;

                // 检查是否违反约束
                if (violatesConstraint(agent.getId(), newPos, currentNode.position, newTime, constraints)) {
                    continue;
                }

                // 计算新节点的g值和h值
                int newG = currentNode.g + distance; // 每步 成本为1
                int newH = heuristic(newPos, goal);
                AStarNode newNode = new AStarNode(targetPoint.getId(), newPos, newTime, newG, newH, currentNode, (Relation) line.getRef());

                // 检查是否已在封闭列表中（相同位置和时间步）
                String nodeKey = getNodeKey(targetPoint.getId(), newTime);
                AStarNode existingNode = closedList.get(nodeKey);

                if (existingNode == null || newNode.f() < existingNode.f()) {
                    openList.add(newNode);
                    closedList.put(nodeKey, newNode);
                }
            }

            calcCount++;
        }

        return null; // 无法找到路径
    }

    /**
     * 规划路径（考虑障碍物和约束和其他智能体）
     * @param agent   目标智能体
     * @param map     地图信息
     * @param constraints 约束集合（可能为空）
     * @param totalPaths 其他智能体的路径列表（可能为空）
     * @return 路径列表（从起点到终点），若无法规划返回null
     */
    public List<NodePoint> findPath(Agent agent, GraphMap map, Set<Constraint> constraints, Map<String, List<NodePoint>> totalPaths) {
        // 初始化开放列表（按总成本排序）和封闭列表
        PriorityQueue<AStarNode> openList = new PriorityQueue<>();
        Map<String, AStarNode> closedList = new HashMap<>();

        // 起点和终点
        Point start = agent.getStart();
        Point goal = agent.getGoal();

        // 初始节点：时间步 从0开始
        AStarNode startNode = new AStarNode( agent.getStartNodeId(),start, 0, 0, heuristic(start, goal), null, null);
        openList.add(startNode);

        closedList.put(getNodeKey(agent.getStartNodeId(), 0), startNode);

        // 冲突list
        List<AStarNode> visitedNodes = new ArrayList<>();

        int calcCount = 0;
        while (!openList.isEmpty()) {

            AStarNode currentNode = openList.poll();

            // 到达目标点：生成完整路径
            if (currentNode.getNodeId().equals(agent.getGoalNodeId())) {
                return reconstructPath(currentNode);
            }

            String currentNodeNodeId = currentNode.getNodeId();
            Point currentPos = new Point(currentNode.getPosition().getX(), currentNode.getPosition().getY());
            com.dao.mapf.pojo.map.Point point = map.getPointMap().get(currentNodeNodeId);

            // 新时间步 = 当前时间 + 1.
            int newTime = currentNode.time + 1;

            // 生成所有可能的下一步移动（包括静止）
            boolean isMove = false;
            for (Line line: point.getOutLines()) {
                com.dao.mapf.pojo.map.Point targetPoint = line.getTarget();

                // 计算新位置（允许静止）
                Point newPos = new Point(
                        targetPoint.getX(),
                        targetPoint.getY()
                );

                int distance = Math.abs(targetPoint.getX() - point.getX()) + Math.abs(targetPoint.getY() - point.getY());

                // 计算新节点的g值和h值
                int newG = currentNode.g + distance;
                int newH = heuristic(newPos, goal);

                if (mapStorageLocationIds.contains(targetPoint.getId()) || mapStorageLocationIds.contains(currentNodeNodeId)) {
                    // 存储点
                    boolean isEmpty = agent.isEmpty();
                    if (isEmpty) {
                        // 空车
                        newH = (int) Math.round(newH * coefficientOfEmptyVehicleInStorage);
                    } else {
                        newH = (int) Math.round(newH * coefficientOfHeavyVehicleInStorage);
                    }
                }

                AStarNode newNode = new AStarNode(targetPoint.getId(), newPos, newTime, newG, newH, currentNode, (Relation) line.getRef());

                // 检查是否违反约束
                if (violatesConstraint(agent.getId(), newPos, currentNode.position, newTime, constraints)) {
                   // System.out.println("违反约束");
                    isMove = true;
                    continue;
                }

                // 检查是否在时间点的冲突
                if (isConflictByTime(newNode, newTime, totalPaths)) {
                    // System.out.println("在时间t=" + newTime + " 有冲突");
                    isMove = true;
                    continue;
                }

                // 检查是否重车行驶在存储点
                if (!agent.isEmpty()) {
                    List<String> blockLocations = heavyVehicleBlockLocationsMap.get(agent.getId());
                    if (!CollectionUtils.isEmpty(blockLocations)) {
                        if (blockLocations.contains(targetPoint.getId())) {
                            // System.out.println("重车" + agent.getId() + "行驶在存储点" + targetPoint.getId());
                            isMove = true;
                            continue;
                        }
                    }
                }

                // 检查是否已在封闭列表中（相同位置和时间步）
                String nodeKey = getNodeKey(targetPoint.getId(), newTime);
                AStarNode existingNode = closedList.get(nodeKey);

                if (existingNode == null || newNode.f() < existingNode.f()) {
                    openList.add(newNode);
                    closedList.put(nodeKey, newNode);
                }
            }

            // 生成等待动作
            if (!isConflictByTime(currentNode, newTime, totalPaths)) {
//            if (!isMove) {
                int newG = currentNode.g + 100;
                int newH = heuristic(currentPos, goal);

                // 如果在别人路径上等待，额外增加成本
                if (totalPaths.values().stream().anyMatch(path -> path.stream().anyMatch(node -> node.getNodeId().equals(currentNodeNodeId)))) {
                    newG = currentNode.g + 5000;
                    newH = heuristic(currentPos, goal);
                }

                AStarNode waitNode = new AStarNode(currentNodeNodeId, currentPos, newTime, newG, newH, currentNode, null);
                if (!closedList.containsValue(waitNode)) {
                    openList.add(waitNode);
                }
            }
            calcCount++;

            if (calcCount > this.singleSearchCountLimit) {
                return null;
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
            if (agentId.equals(c.getAgentId())) continue;

            // 时间匹配检查
            if (c.getTime() != time) continue;

            // 顶点约束检查
            if (!c.isEdgeConstraint()) {
                // 检查坐标是否一致
                if (newPos.equalsNodePoint(c.getPosition())) {
                    return true;
                }
            }

            // 边约束检查（从prevPos→newPos是否被禁止）
            if (c.isEdgeConstraint() && prevPos.equalsNodePoint(c.getPosition()) && newPos.equalsNodePoint(c.getPositionTo())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查在时间t时刻，路径点位是否和已存在的路径重合
     */
    private boolean isConflictByTime(AStarNode aStarNode, int t, Map<String, List<NodePoint>> paths) {
        int x = aStarNode.getPosition().getX();
        int y = aStarNode.getPosition().getY();

        // 检查点冲突
        for (List<NodePoint> path : paths.values()) {
            int pathLength = path.size();
            NodePoint p = null;
            for (NodePoint nodePoint : path) {
                if (nodePoint.getTime() == t) {
                    p = nodePoint;
                }
            }
            if (p == null) {
                p = path.get(pathLength - 1);
            }

            // TODO：用范围判断
            if (p.getX() == x && p.getY() == y) {
                return true;
            }
        }

        int preT = t - 1;
        AStarNode aStarNodeParent = aStarNode.getParent();
        if (aStarNodeParent == null) {
            return false;
        }
        int preX = aStarNodeParent.getPosition().getX();
        int preY = aStarNodeParent.getPosition().getY();

        // 检查边冲突
        for (List<NodePoint> path : paths.values()) {
            NodePoint prev = null;
            NodePoint curr = null;
            for (NodePoint nodePoint : path) {
                if (nodePoint.getTime() == preT) {
                    prev = nodePoint;
                }
                if (nodePoint.getTime() == t) {
                    curr = nodePoint;
                }
            }
            if (prev == null || curr == null) continue;

            // 检查是否发生位置交换
            if (prev.getX() == x && prev.getY() == y &&
                    curr.getX() == preX && curr.getY() == preY) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从终点节点回溯生成路径
     */
    private List<NodePoint> reconstructPath(AStarNode node) {
        LinkedList<NodePoint> path = new LinkedList<>();
        while (node != null) {
            NodePoint nodePoint = new NodePoint(node.getPosition().getX(), node.getPosition().getY());
            nodePoint.setNodeId(node.getNodeId());
            nodePoint.setTime(node.getTime());
            nodePoint.setPreRelation(node.getPreRelation());
            path.addFirst(nodePoint);
            node = node.parent;
        }
        return path;
    }

    /**
     * 曼哈顿距离启发式
     */
    // 优化启发式函数计算
    private int heuristic(Point a, Point b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
    }
    
    // 优化节点键生成
    private String getNodeKey(String nodeId, int time) {
    // 使用更高效的字符串拼接方式
    return nodeId + "_" + time;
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
        final Relation preRelation;

        AStarNode(String nodeId, Point position, int time, int g, int h, AStarNode parent, Relation preRelation) {
            this.nodeId = nodeId;
            this.position = position;
            this.time = time;
            this.g = g;
            this.h = h;
            this.parent = parent;
            this.preRelation = preRelation;
        }

        // 总成本（用于优先队列排序）
        public int f() {
            return g + h;
        }

        @Override
        public int compareTo(AStarNode other) {
            return Integer.compare(this.f(), other.f());
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            AStarNode aStarNode = (AStarNode) o;
            return time == aStarNode.time && Objects.equals(nodeId, aStarNode.nodeId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(nodeId, time);
        }
    }

    public static long euclideanDistance2D(int x1, int y1, int x2, int y2) {
        return Math.round(Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2)));
    }
}