package com.dao.traffic.cbs.util;

import com.dao.mapc.arithmetic.NodePoint;
import com.dao.traffic.cbs.model.NodePointDependency;
import com.dao.traffic.cbs.model.NodePointUsedData;

import java.util.*;

/**
 * A utility class to analyze path dependencies and avoidance relationships from CBS solution.
 * @author Mireille
 * @date 2025 08
 */
public class DependencyAnalyzer {

    /**
     * Analyzes the CBS solution to identify avoidance and path dependency relationships.
     *
     * @param solution The CBS planning result, where the key is the agent's ID and the value is their path.
     * @return A Map where the key is the agent ID and the value is a string describing the dependency.
     */
    public static Map<String, List<NodePointDependency>> analyzeDependencies(Map<String, List<NodePoint>> solution) {

        Map<String, List<NodePointUsedData>> nodePointMap = new HashMap<>();

        // Step2: Iterate solution
        for (Map.Entry<String, List<NodePoint>> entry : solution.entrySet()) {
            String agentId = entry.getKey();
            List<NodePoint> path = entry.getValue();

            // 遍历路径
            for (NodePoint nodePoint : path) {
                String nodeId = nodePoint.getNodeId();
                NodePointUsedData nodePointUsedData = new NodePointUsedData(agentId, nodePoint);
                nodePointMap.computeIfAbsent(nodeId, k -> new ArrayList<>()).add(nodePointUsedData);
            }
        }

        // Step3: sort nodePointMap by time, increase
        for (List<NodePointUsedData> nodePointUsedDataList : nodePointMap.values()) {
            nodePointUsedDataList.sort(Comparator.comparingInt(a -> a.getNodePoint().getTime()));
        }

        Map<String, List<NodePointDependency>> nodePointDependencyMap = new HashMap<>();
        // Step4: The latter one depends on the former one.
        for (Map.Entry<String, List<NodePointUsedData>> entry : nodePointMap.entrySet()) {
            String nodeId = entry.getKey();
            List<NodePointUsedData> nodePointUsedDataList = entry.getValue();
            for (int i = 0; i < nodePointUsedDataList.size() - 1; i++) {
                NodePointUsedData nodePointUsedData = nodePointUsedDataList.get(i);
                NodePointUsedData nextNodePointUsedData = nodePointUsedDataList.get(i + 1);

                String agentId = nodePointUsedData.getAgentId();
                String nextAgentId = nextNodePointUsedData.getAgentId();
                NodePoint nodePoint = nextNodePointUsedData.getNodePoint();

                NodePointDependency nodePointDependency = new NodePointDependency(nodePoint, agentId, nodePointUsedData.getNodePoint());
                nodePointDependencyMap.computeIfAbsent(nextAgentId, k -> new ArrayList<>()).add(nodePointDependency);
            }
        }

        return nodePointDependencyMap;
    }

    /**
     * Helper method to get a NodePoint from a path at a specific time step.
     */
    private static NodePoint getNodePointAtTime(List<NodePoint> path, int time) {
        for (NodePoint np : path) {
            if (np.getTime() == time) {
                return np;
            }
        }
        return null;
    }


    public static void main(String[] args) {
        // 模拟 CBS 的规划结果
        Map<String, List<NodePoint>> solution = new HashMap<>();

        // 机器人 "agent-A" 的路径
        List<NodePoint> pathA = new ArrayList<>();
        pathA.add(new NodePoint( 1, 2, "1-2", 0));
        pathA.add(new NodePoint( 2, 2, "2-2", 1));
        pathA.add(new NodePoint( 3, 2, "3-2", 2));
        pathA.add(new NodePoint( 4, 2, "4-2", 3));
        pathA.add(new NodePoint( 5, 2, "5-2", 4));
        solution.put("agent-A", pathA);

        // 机器人 "agent-B" 的路径
        List<NodePoint> pathB = new ArrayList<>();
        pathB.add(new NodePoint( 3, 1, "3-1", 0));
        pathB.add(new NodePoint( 3, 2, "3-2", 1));
        pathB.add(new NodePoint( 3, 3, "3-3", 2));
        pathB.add(new NodePoint( 3, 4, "3-4", 3));
        pathB.add(new NodePoint( 3, 5, "3-5", 4));
        solution.put("agent-B", pathB);

        // 使用工具类分析依赖关系
        Map<String, List<NodePointDependency>> dependencies = DependencyAnalyzer.analyzeDependencies(solution);

        System.out.println("--- 机器人路径依赖分析结果 ---");
        if (dependencies.isEmpty()) {
            System.out.println("未发现明显的路径依赖关系。");
        } else {
            for (Map.Entry<String, List<NodePointDependency>> entry : dependencies.entrySet()) {
                String agentId = entry.getKey();
                List<NodePointDependency> nodePointDependencies = entry.getValue();
                System.out.println(agentId + " 依赖于 " + nodePointDependencies);
            }
        }
    }

}
