package com.dao.mapc.pymap;

/**
 * @author Jie.Tan
 * @date 2025/3/11 17:18
 */
import java.util.*;

/**
 * @author Jie.Tan
 * @date 2025/3/11 17:18
 */;


// 分配器类，包含两种分配算法：最小成本分配和贪心分配
public class Assigner {

    // 计算两点之间的平方距离
    private static int sqdist(Point x, Point y) {
        return (x.x - y.x) * (x.x - y.x) + (x.y - y.y) * (x.y - y.y);
    }

    // 匈牙利算法，用于全局最小成本分配
    public static List<Agent> minCost(List<Point> starts, List<Point> goals) {
        // 确保起始位置和目标位置的数量相等
        if (starts.size() != goals.size()) {
            throw new IllegalArgumentException("The number of start positions must be equal to the number of goal positions");
        }

        List<Integer> costVec = new ArrayList<>();
        for (Point start : starts) {
            for (Point goal : goals) {
                costVec.add(sqdist(start, goal));
            }
        }
        int n = starts.size();
        double[][] costMtx = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                costMtx[i][j] = costVec.get(i * n + j);
            }
        }

        // 使用commons-math3中的匈牙利算法
        HungarianAlgorithm ha = new HungarianAlgorithm(costMtx);
        int[] colInd = ha.execute();

        // 使用修改后的匈牙利算法求解最小成本分配问题
//        int[] colInd = HungarianAlgorithm3.solve(costMtx);

        List<Agent> agents = new ArrayList<>();
        for (int i = 0; i < starts.size(); i++) {
            Agent agent = new Agent(starts.get(i), goals.get(colInd[i]));
            agents.add(agent);
        }

        return agents;
    }

    // 贪心分配算法，选择最近的距离进行分配
    public static List<Agent> greedyAssign(List<Point> starts, List<Point> goals) {
        // 确保起始位置和目标位置的数量相等
        if (starts.size() != goals.size()) {
            throw new IllegalArgumentException("The number of start positions must be equal to the number of goal positions");
        }

        Set<Point> goalSet = new HashSet<>(goals);
        List<Agent> agents = new ArrayList<>();
        for (Point start : starts) {
            int closest = Integer.MAX_VALUE;
            Point closestGoal = null;
            for (Point goal : goalSet) {
                int d = sqdist(start, goal);
                if (d < closest) {
                    closest = d;
                    closestGoal = goal;
                }
            }
            goalSet.remove(closestGoal);
            agents.add(new Agent(start, closestGoal));
        }
        return agents;
    }

}


