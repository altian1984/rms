package com.dao.traffic.cbs.arithmetic;

import com.dao.mapf.pojo.map.GraphMap;
import lombok.Setter;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * @author Jie.Tan
 * @date 2025/3/11 11:32
 */
import java.util.*;

public class CBS {

    @Setter
    private GraphMap map;
    @Setter
    private List<Agent> agents = new ArrayList<>();
    private final AStarPlanner planner;
    private final ConflictDetector detector;
    private PriorityQueue<CBSNode> openList;

    public CBS(GraphMap map, List<Agent> agents) {
        this.map = map;
        this.planner = new AStarPlanner();
        this.detector = new ConflictDetector();
        this.openList = new PriorityQueue<>();
        if (!CollectionUtils.isEmpty(agents)) {
            this.agents = agents;
        }
    }

    /**
     * 主方法：寻找所有智能体的无冲突路径
     */
    public Map<String, List<Point>> findSolution() {
        // 初始化根节点（所有智能体无约束规划路径）
        CBSNode root = createRootNode();
        if (root == null) return null; // 初始路径规划失败
        openList.add(root);

        while (!openList.isEmpty()) {
            CBSNode currentNode = openList.poll();

            // 检测冲突
            Conflict conflict = detector.checkConflicts(currentNode.getPaths());
            if (conflict == null) {
                return currentNode.getPaths(); // 找到无冲突解
            }

            // 生成子节点：为冲突中的每个智能体添加约束
            for (String agentId : conflict.getInvolvedAgents()) {
                CBSNode childNode = createChildNode(currentNode, conflict, agentId);
                if (childNode != null) {
                    openList.add(childNode);
                }
            }
        }

        return null; // 无解
    }

    /**
     * 创建根节点（无约束的初始路径）
     */
    private CBSNode createRootNode() {
        Map<String, List<Point>> rootPaths = new HashMap<>();
        Set<Constraint> rootConstraints = new HashSet<>();

        for (Agent agent : agents) {
            // 为每个智能体规划初始路径（无约束）
            List<Point> path = planner.findPath(agent, map, rootConstraints);
            if (path == null || path.isEmpty()) {
                return null; // 某智能体无法找到路径
            }
            rootPaths.put(agent.getId(), path);
        }

        // 计算根节点总成本（路径长度之和）
        int totalCost = rootPaths.values().stream()
                .mapToInt(List::size)
                .sum();

        return new CBSNode(rootPaths, rootConstraints, totalCost);
    }

    /**
     * 生成子节点：基于冲突为指定智能体添加新约束，并重新规划其路径
     */
    private CBSNode createChildNode(CBSNode parentNode, Conflict conflict, String agentId) {
        // 复制父节点的约束，并添加新约束
        Set<Constraint> newConstraints = new HashSet<>(parentNode.getConstraints());
        Constraint newConstraint = createConstraintFromConflict(conflict, agentId);
        newConstraints.add(newConstraint);

        // 仅重新规划被约束的智能体路径，其他智能体路径保持不变
        Map<String, List<Point>> newPaths = new HashMap<>(parentNode.getPaths());

        Agent constrainedAgent = agents.stream()
                .filter(a -> StringUtils.equals(a.getId(), agentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("无效的智能体ID"));

        // 重新规划被约束智能体的路径
        List<Point> newPath = planner.findPath(constrainedAgent, map, newConstraints);
        if (newPath == null || newPath.isEmpty()) {
            return null; // 路径规划失败，丢弃该子节点
        }
        newPaths.put(agentId, newPath);

        // 计算新节点的总成本
        int newCost = newPaths.values().stream()
                .mapToInt(List::size)
                .sum();

        return new CBSNode(newPaths, newConstraints, newCost);
    }

    /**
     * 根据冲突生成对应的约束
     */
    private Constraint createConstraintFromConflict(Conflict conflict, String agentId) {
        if (conflict.getType() == Conflict.ConflictType.VERTEX) {
            // 顶点约束：禁止agentId在冲突时间占据冲突位置
            return new Constraint(
                    agentId,
                    conflict.getPosition1(),
                    conflict.getTime()
            );
        } else {
            // 边约束：禁止agentId在冲突时间从position1移动到position2
            return new Constraint(
                    agentId,
                    conflict.getPosition1(),
                    conflict.getPosition2(),
                    conflict.getTime()
            );
        }
    }
}