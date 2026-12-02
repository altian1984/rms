package com.dao.mapc.pymap;

/**
 * @author Jie.Tan
 * @date 2025/3/11 17:47
 */
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Relation;

import java.util.*;
import java.util.concurrent.*;

// 定义 Planner 类，用于多智能体路径规划
public class Planner {

    private GraphMap graphMap;
    private int robotRadius;
    private STPlanner stPlanner;

    // 构造函数，初始化机器人半径和时空 A* 规划器
    public Planner(GraphMap graphMap, int robotRadius, List<Point> staticObstacles) {
        this.graphMap = graphMap;
        this.robotRadius = robotRadius;
        this.stPlanner = new STPlanner(graphMap, robotRadius, staticObstacles);
    }

    // 规划方法，计算多智能体路径
    public int[][][] plan(List<Agent> agents,
                          int maxIter, int lowLevelMaxIter, int maxProcess, boolean debug) {
        // 设置低层级规划器的最大迭代次数和调试标志
        this.stPlanner.setMaxIter(lowLevelMaxIter);
        this.stPlanner.setDebug(debug);

        // 执行目标分配
//        List<Agent> agents = assign.assign(starts, goals);

        // 初始化约束条件
        Constraints constraints = new Constraints();

        // 为每个智能体计算路径
        Map<Agent, List<Point>> solution = new HashMap<>();
        for (Agent agent : agents) {
            solution.put(agent, calculatePath(agent, constraints, null));
        }

        // 优先队列用于存储待扩展的节点
        PriorityQueue<CTNode> open = new PriorityQueue<>();
        // 检查所有路径是否非空，若满足则创建根节点并加入队列
        if (allPathsNonEmpty(solution)) {
            CTNode node = new CTNode(constraints, solution);
            open.add(node);
        }

        int iter = 0;
        // 迭代搜索，直到队列为空或达到最大迭代次数
        while (!open.isEmpty() && iter < maxIter) {
            iter++;

            // 存储异步任务的 Future 列表
            List<Future<List<CTNode>>> futures = new ArrayList<>();
            // 创建固定大小的线程池
            ExecutorService executor = Executors.newFixedThreadPool(maxProcess);
            // 从队列中取出节点并提交搜索任务
            for (int i = 0; i < Math.min(maxProcess, open.size()); i++) {
                CTNode best = open.poll();
                futures.add(executor.submit(() -> searchNode(best)));
            }
            // 关闭线程池
            executor.shutdown();
            try {
                // 等待所有任务完成
                executor.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            // 处理搜索结果
            for (Future<List<CTNode>> future : futures) {
                try {
                    List<CTNode> results = future.get();
                    // 若结果只有一个节点，说明找到路径
                    if (results.size() == 1) {
                        if (debug) {
                            System.out.println("CBS_MAPF: Paths found after about " + (4 * iter) + " iterations");
                        }
                        return reformat(agents, results.get(0).getSolution());
                    }
                    // 将新节点加入队列
                    if (results.get(0) != null) {
                        open.add(results.get(0));
                    }
                    if (results.get(1) != null) {
                        open.add(results.get(1));
                    }
                } catch (InterruptedException | ExecutionException e) {
                    e.printStackTrace();
                }
            }
        }

        if (debug) {
            System.out.println("CBS-MAPF: Open set is empty, no paths found.");
        }
        return new int[0][][];
    }

    // 规划方法，计算多智能体路径
    public Map<Agent, AStarPathDTO> planPathDTO(List<Agent> agents,
                          int maxIter, int lowLevelMaxIter, int maxProcess, boolean debug) {
        // 设置低层级规划器的最大迭代次数和调试标志
        this.stPlanner.setMaxIter(lowLevelMaxIter);
        this.stPlanner.setDebug(debug);

        // 执行目标分配
//        List<Agent> agents = assign.assign(starts, goals);

        // 初始化约束条件
        Constraints constraints = new Constraints();

        // 为每个智能体计算路径
        Map<Agent, List<Point>> solution = new HashMap<>();
        for (Agent agent : agents) {
            solution.put(agent, calculatePath(agent, constraints, null));
        }

        // 优先队列用于存储待扩展的节点
        PriorityQueue<CTNode> open = new PriorityQueue<>();
        // 检查所有路径是否非空，若满足则创建根节点并加入队列
        if (allPathsNonEmpty(solution)) {
            CTNode node = new CTNode(constraints, solution);
            open.add(node);
        }

        int iter = 0;
        // 迭代搜索，直到队列为空或达到最大迭代次数
        while (!open.isEmpty() && iter < maxIter) {
            iter++;

            // 存储异步任务的 Future 列表
            List<Future<List<CTNode>>> futures = new ArrayList<>();
            // 创建固定大小的线程池
            ExecutorService executor = Executors.newFixedThreadPool(maxProcess);
            // 从队列中取出节点并提交搜索任务
            for (int i = 0; i < Math.min(maxProcess, open.size()); i++) {
                CTNode best = open.poll();
                futures.add(executor.submit(() -> searchNode(best)));
            }
            // 关闭线程池
            executor.shutdown();
            try {
                // 等待所有任务完成
                executor.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            // 处理搜索结果
            for (Future<List<CTNode>> future : futures) {
                try {
                    List<CTNode> results = future.get();
                    // 若结果只有一个节点，说明找到路径
                    if (results.size() == 1) {
                        if (debug) {
                            System.out.println("CBS_MAPF: Paths found after about " + (4 * iter) + " iterations");
                        }
                        return reformatPath(agents, results.get(0).getSolution());
                    }
                    // 将新节点加入队列
                    if (results.get(0) != null) {
                        open.add(results.get(0));
                    }
                    if (results.get(1) != null) {
                        open.add(results.get(1));
                    }
                } catch (InterruptedException | ExecutionException e) {
                    e.printStackTrace();
                }
            }
        }

        if (debug) {
            System.out.println("CBS-MAPF: Open set is empty, no paths found.");
        }
        return null;
    }



    // 搜索节点方法，用于并行搜索
    private List<CTNode> searchNode(CTNode best) {
        Agent agentI = null, agentJ = null;
        int timeOfConflict = -1;
        // 验证路径是否有冲突
        for (int i = 0; i < best.getSolution().size(); i++) {
            for (int j = i + 1; j < best.getSolution().size(); j++) {
                Agent agent1 = (Agent) best.getSolution().keySet().toArray()[i];
                Agent agent2 = (Agent) best.getSolution().keySet().toArray()[j];
                timeOfConflict = safeDistance(best.getSolution(), agent1, agent2);
                if (timeOfConflict != -1) {
                    agentI = agent1;
                    agentJ = agent2;
                    break;
                }
            }
            if (agentI != null) {
                break;
            }
        }

        // 若没有冲突，返回解决方案
        if (agentI == null) {
            return Collections.singletonList(new CTNode(null, reformatSolution(best.getSolution())));
        }

        // 计算新的约束
        Constraints agentIConstraint = calculateConstraints(best, agentI, agentJ, timeOfConflict);
        Constraints agentJConstraint = calculateConstraints(best, agentJ, agentI, timeOfConflict);

        // 计算新的路径
        List<Point> agentIPath = calculatePath(agentI, agentIConstraint, calculateGoalTimes(best, agentI));
        List<Point> agentJPath = calculatePath(agentJ, agentJConstraint, calculateGoalTimes(best, agentJ));

        // 替换旧路径
        Map<Agent, List<Point>> solutionI = new HashMap<>(best.getSolution());
        Map<Agent, List<Point>> solutionJ = new HashMap<>(best.getSolution());
        solutionI.put(agentI, agentIPath);
        solutionJ.put(agentJ, agentJPath);

        CTNode nodeI = null;
        if (allPathsNonEmpty(solutionI)) {
            nodeI = new CTNode(agentIConstraint, solutionI);
        }

        CTNode nodeJ = null;
        if (allPathsNonEmpty(solutionJ)) {
            nodeJ = new CTNode(agentJConstraint, solutionJ);
        }

        return Arrays.asList(nodeI, nodeJ);
    }

    // 验证路径是否有冲突
    private int safeDistance(Map<Agent, List<Point>> solution, Agent agentI, Agent agentJ) {
        List<Point> pathI = solution.get(agentI);
        List<Point> pathJ = solution.get(agentJ);
        for (int idx = 0; idx < Math.min(pathI.size(), pathJ.size()); idx++) {
            if (dist(pathI.get(idx), pathJ.get(idx)) > 2 * robotRadius) {
                continue;
            }
            return idx;
        }
        return -1;
    }

    // 计算两点之间的距离
    private int dist(Point point1, Point point2) {
        return (int) Math.sqrt(Math.pow(point1.x - point2.x, 2) + Math.pow(point1.y - point2.y, 2));
    }

    // 计算约束
    private Constraints calculateConstraints(CTNode node, Agent constrainedAgent, Agent unchangedAgent, int timeOfConflict) {
        List<Point> contrainedPath = node.getSolution().get(constrainedAgent);
        List<Point> unchangedPath = node.getSolution().get(unchangedAgent);

        Point pivot = unchangedPath.get(timeOfConflict);
        int conflictEndTime = timeOfConflict;
        while (conflictEndTime < contrainedPath.size() && dist(contrainedPath.get(conflictEndTime), pivot) < 2 * robotRadius) {
            conflictEndTime++;
        }
        return node.getConstraints().fork(constrainedAgent, pivot, timeOfConflict, conflictEndTime);
    }

    // 计算目标时间
    private Map<Integer, Set<Point>> calculateGoalTimes(CTNode node, Agent agent) {
        Map<Agent, List<Point>> solution = node.getSolution();
        Map<Integer, Set<Point>> goalTimes = new HashMap<>();
        for (Map.Entry<Agent, List<Point>> entry : solution.entrySet()) {
            if (entry.getKey() == agent) {
                continue;
            }
            int time = entry.getValue().size() - 1;
            goalTimes.computeIfAbsent(time, k -> new HashSet<>()).add(entry.getValue().get(time));
        }
        return goalTimes;
    }

    // 计算路径
    private List<Point> calculatePath(Agent agent, Constraints constraints, Map<Integer, Set<Point>> goalTimes) {
        return stPlanner.plan(agent.getStart(), agent.getGoal(), constraints.get(agent), goalTimes);
    }

    // 重新格式化解决方案
    private int[][][] reformat(List<Agent> agents, Map<Agent, List<Point>> solution) {
        solution = pad(solution);
        int[][][] reformattedSolution = new int[agents.size()][][];
        for (int i = 0; i < agents.size(); i++) {
            List<Point> path = solution.get(agents.get(i));
            reformattedSolution[i] = new int[path.size()][2];
            for (int j = 0; j < path.size(); j++) {
                Point point = path.get(j);
                reformattedSolution[i][j][0] = point.x;
                reformattedSolution[i][j][1] = point.y;
            }
        }
        return reformattedSolution;
    }

    private Map<Agent, AStarPathDTO> reformatPath(List<Agent> agents, Map<Agent, List<Point>> solution) {
        Map<Agent, AStarPathDTO> aStarPathDTOMap = new HashMap<>();
        for (Agent agent : agents) {
            List<String> pathLocationIds = new ArrayList<>();
            List<Relation> relations = new ArrayList<>();
            List<Point> path = solution.get(agent);
            for (Point point : path) {
                pathLocationIds.add(point.nodeId);
                if (point.getPreRelation() != null) {
                    relations.add(point.getPreRelation());
                }
            }
            AStarPathDTO aStarPathDTO = new AStarPathDTO(pathLocationIds, relations);
            aStarPathDTOMap.put(agent, aStarPathDTO);
        }
        return aStarPathDTOMap;
    }


    // 填充路径到相同长度
    private Map<Agent, List<Point>> pad(Map<Agent, List<Point>> solution) {
        int maxLength = 0;
        for (List<Point> path : solution.values()) {
            maxLength = Math.max(maxLength, path.size());
        }
        Map<Agent, List<Point>> paddedSolution = new HashMap<>();
        for (Map.Entry<Agent, List<Point>> entry : solution.entrySet()) {
            List<Point> path = entry.getValue();
            if (path.size() == maxLength) {
                paddedSolution.put(entry.getKey(), path);
            } else {
                List<Point> paddedPath = new ArrayList<>(path);
                Point lastPoint = path.get(path.size() - 1);
                for (int i = path.size(); i < maxLength; i++) {
                    paddedPath.add(lastPoint);
                }
                paddedSolution.put(entry.getKey(), paddedPath);
            }
        }
        return paddedSolution;
    }

    // 检查所有路径是否非空
    private boolean allPathsNonEmpty(Map<Agent, List<Point>> solution) {
        for (List<Point> path : solution.values()) {
            if (path.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // 重新格式化解决方案，返回新的映射
    private Map<Agent, List<Point>> reformatSolution(Map<Agent, List<Point>> solution) {
        return new HashMap<>(solution);
    }

    // 定义分配函数接口
    public interface AssignmentFunction {
        List<Agent> assign(List<Point> starts, List<Point> goals);
    }

}
