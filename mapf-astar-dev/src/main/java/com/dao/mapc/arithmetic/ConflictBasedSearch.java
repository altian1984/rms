package com.dao.mapc.arithmetic;

import com.dao.mapc.util.PermutationUtil;
import com.dao.mapf.pojo.map.GraphMap;

import lombok.Setter;
import org.springframework.util.CollectionUtils;


import java.util.*;
import java.util.stream.Collectors;

public class ConflictBasedSearch {

    @Setter
    private GraphMap map;
    @Setter
    private List<Agent> agents = new ArrayList<>();
    private final AStarPlanner planner;
    private final ConflictDetector detector;

    private PriorityQueue<CBSNode> openList;

    // 载具点位
    private final List<String> loadLocations = new ArrayList<>();

    // 搜寻时间上限
    @Setter
    private long searchTimeLimit = 60000;

    public ConflictBasedSearch(GraphMap map, List<Agent> agents) {
        this.map = map;
        this.planner = new AStarPlanner();
        this.detector = new ConflictDetector();
        this.openList = new PriorityQueue<>();

        if (!CollectionUtils.isEmpty(agents)) {
            this.agents = agents;
        }
    }

    public ConflictBasedSearch(GraphMap map, List<Agent> agents, Map<String, List<String>> heavyVehicleBlockLocationsMap, Set<String> mapStorageLocationIds,
                               Double coefficientOfEmptyVehicleInStorage, Double coefficientOfHeavyVehicleInStorage, Integer singleSearchCountLimit) {
        this.map = map;
        this.planner = new AStarPlanner(heavyVehicleBlockLocationsMap, mapStorageLocationIds, coefficientOfEmptyVehicleInStorage, coefficientOfHeavyVehicleInStorage, singleSearchCountLimit);
        this.detector = new ConflictDetector();
        this.openList = new PriorityQueue<>();

        if (!CollectionUtils.isEmpty(agents)) {
            this.agents = agents;
        }
    }

    /**
     * 主方法：寻找所有智能体的无冲突路径
     */
    public Map<String, List<NodePoint>> findSolution() {
        // 初始化根节点（所有智能体无约束规划路径）
        CBSNode root = createRootNode();
        if (root == null) return null; // 初始路径规划失败

        return root.getPaths();

//        openList.add(root);
//
//        while (!openList.isEmpty()) {
//            CBSNode currentNode = openList.poll();
//
//            // 检测冲突
//            Conflict conflict = detector.checkConflicts(currentNode.getPaths());
//            if (conflict == null) {
//                return currentNode.getPaths(); // 找到无冲突解
//            }
//
//            // 生成子节点：为冲突中的每个智能体添加约束
//            for (String agentId : conflict.getInvolvedAgents()) {
//                CBSNode childNode = createChildNode(currentNode, conflict, agentId);
//                if (childNode != null) {
//                    openList.add(childNode);
//                }
//            }
//        }
//
//        return null; // 无解
    }

    /**
     * 创建根节点（无约束的初始路径）
     */
    private CBSNode createRootNode() {
        long startTime = System.currentTimeMillis();
        
        // 优化：限制尝试次数，使用启发式排序
        int maxAttempts = Math.min(200, factorial(agents.size())); // 最大尝试次数限制
      //  List<Agent> sortedAgents = getHeuristicAgentOrder(agents); // 启发式排序

        List<List<Agent>> agentGroups = getAgentGroups(agents);
        
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            // 超时判断
            if (System.currentTimeMillis() - startTime > searchTimeLimit) {
                return null;
            }
            
            Map<String, List<NodePoint>> rootPaths = new HashMap<>();
            Set<Constraint> rootConstraints = new HashSet<>();
            boolean isAllAgentFindPath = true;
            
            // 使用当前排序或随机排序
            List<Agent> currentOrder = agentGroups.get(attempt);
            
            for (Agent agent : currentOrder) {
                List<NodePoint> path = planner.findPath(agent, map, rootConstraints, rootPaths);
                if (path == null || path.isEmpty()) {
                    isAllAgentFindPath = false;
                    break;
                }
                rootPaths.put(agent.getId(), path);
            }
            
            if (isAllAgentFindPath) {
                int totalCost = rootPaths.values().stream()
                        .mapToInt(List::size)
                        .sum();
                return new CBSNode(rootPaths, rootConstraints, totalCost);
            }
        }
        
        return null;
    }

    /**
     * 计算阶乘的辅助方法
     */
    private int factorial(int n) {
        if (n <= 1) {
            return 1;
        }
        int result = 1;
        for (int i = 2; i <= n; i++) {
            result *= i;
        }
        return result;
    }
    
    // 新增辅助方法：启发式智能体排序
    private List<Agent> getHeuristicAgentOrder(List<Agent> agents) {
        // 将isEmpty属性为true排到后面
        List<Agent> emptyAgents = new ArrayList<>();
        List<Agent> nonEmptyAgents = new ArrayList<>();
        List<Agent> result = new ArrayList<>();
        for (Agent agent : agents) {
            if (agent.isEmpty()) {
                emptyAgents.add(agent);
            } else {
                nonEmptyAgents.add(agent);
            }
        }
        result.addAll(nonEmptyAgents);
        result.addAll(emptyAgents);
        return result;
    }

    private List<List<Agent>> getAgentGroups(List<Agent> agents) {
        List<List<Agent>> groups = new ArrayList<>();

        List<Agent> emptyAgents = new ArrayList<>();
        List<Agent> nonEmptyAgents = new ArrayList<>();
        for (Agent agent : agents) {
            if (agent.isEmpty()) {
                emptyAgents.add(agent);
            } else {
                nonEmptyAgents.add(agent);
            }
        }

        List<List<Agent>> nonEmptyCombinations = PermutationUtil.permute(nonEmptyAgents);
        Collections.shuffle(nonEmptyCombinations);

        List<List<Agent>> emptyCombinations = PermutationUtil.permute(emptyAgents);
        Collections.shuffle(emptyCombinations);

        // 合并非空智能体组合和空智能体组合
        for (List<Agent> nonEmptyGroup : nonEmptyCombinations) {
            for (List<Agent> emptyGroup : emptyCombinations) {
                List<Agent> group = new ArrayList<>(nonEmptyGroup);
                group.addAll(emptyGroup);
                groups.add(group);
            }
        }
        return groups;
    }
    
    // 新增辅助方法：随机智能体排序
    private List<Agent> getRandomAgentOrder(List<Agent> agents) {

        List<Agent> emptyAgents = new ArrayList<>();
        List<Agent> nonEmptyAgents = new ArrayList<>();
        for (Agent agent : agents) {
            if (agent.isEmpty()) {
                emptyAgents.add(agent);
            } else {
                nonEmptyAgents.add(agent);
            }
        }

        List<Agent> shuffled = new ArrayList<>(nonEmptyAgents);
        Collections.shuffle(shuffled);
        List<Agent> result = new ArrayList<>(shuffled);

        shuffled = new ArrayList<>(emptyAgents);
        Collections.shuffle(shuffled);
        result.addAll(shuffled);

        return result;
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
        Map<String, List<NodePoint>> newPaths = new HashMap<>(parentNode.getPaths());

        Agent constrainedAgent = agents.stream()
                .filter(a -> agentId.equals(a.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("无效的智能体ID"));

        // 重新规划被约束智能体的路径
        List<NodePoint> newPath = planner.findPath(constrainedAgent, map, newConstraints, new HashMap<>());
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