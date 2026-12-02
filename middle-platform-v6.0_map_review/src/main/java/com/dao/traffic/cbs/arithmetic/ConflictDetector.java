package com.dao.traffic.cbs.arithmetic;

import java.util.*;
import java.util.Map;

class ConflictDetector {

    /**
     * 检测给定路径中的首个冲突
     * @param paths 所有智能体的路径（key=agentId，value=路径点列表）
     * @return 首个冲突，若无冲突返回null
     */
    public Conflict checkConflicts(Map<String, List<Point>> paths) {
        // 获取所有智能体ID和最大路径长度
        List<String> agentIds = new ArrayList<>(paths.keySet());
        int maxTime = paths.values().stream()
                .mapToInt(List::size)
                .max()
                .orElse(0);

        // 遍历每个时间步
        for (int t = 0; t < maxTime; t++) {
            // 检查顶点冲突（同一时间同一位置）
            Map<Point, String> positionAgents = new HashMap<>();
            for (String agentId : agentIds) {
                List<Point> path = paths.get(agentId);
                // 如果路径长度不足，取最后一个位置（智能体已到达目标）
                Point pos = (t < path.size()) ? path.get(t) : path.get(path.size() - 1);

                // 检查是否已有其他智能体占据该位置
                if (positionAgents.containsKey(pos)) {
                    String otherAgentId = positionAgents.get(pos);
                    Set<String> involved = new HashSet<>(Arrays.asList(agentId, otherAgentId));
                    return new Conflict(Conflict.ConflictType.VERTEX, involved, pos, null, t);
                } else {
                    positionAgents.put(pos, agentId);
                }
            }

            // 检查边冲突（交换位置）
            for (int i = 0; i < agentIds.size(); i++) {
                for (int j = i + 1; j < agentIds.size(); j++) {
                    String a1 = agentIds.get(i);
                    String a2 = agentIds.get(j);
                    List<Point> path1 = paths.get(a1);
                    List<Point> path2 = paths.get(a2);

                    // 跳过已经完成的路径
                    if (t >= path1.size() - 1 || t >= path2.size() - 1) continue;

                    Point a1Prev = path1.get(t);
                    Point a1Curr = path1.get(t + 1);
                    Point a2Prev = path2.get(t);
                    Point a2Curr = path2.get(t + 1);

                    // 检查是否发生位置交换（a1从prev1→curr1，a2从prev2→curr2）
                    if (a1Prev.equals(a2Curr) && a1Curr.equals(a2Prev)) {
                        Set<String> involved = new HashSet<>(Arrays.asList(a1, a2));
                        return new Conflict(
                                Conflict.ConflictType.EDGE,
                                involved,
                                a1Prev,
                                a2Prev,
                                t
                        );
                    }
                }
            }
        }
        return null; // 无冲突
    }
}