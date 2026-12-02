package com.dao.mapc.arithmetic;

import java.util.*;

class ConflictDetector {

    /**
     * 检测给定路径中的首个冲突
     * @param paths 所有智能体的路径（key=agentId，value=路径点列表）
     * @return 首个冲突，若无冲突返回null
     */
    public Conflict checkConflicts(Map<String, List<NodePoint>> paths) {
        // 使用空间哈希来加速顶点冲突检测
        Map<String, Set<String>> positionAgentsAtTime = new HashMap<>();
        
        int maxTime = paths.values().stream()
                .mapToInt(List::size)
                .max().orElse(0);
        
        for (int t = 0; t < maxTime; t++) {
            // 清空当前时间步的位置信息
            positionAgentsAtTime.clear();
            
            for (Map.Entry<String, List<NodePoint>> entry : paths.entrySet()) {
                String agentId = entry.getKey();
                List<NodePoint> path = entry.getValue();
                NodePoint pos = (t < path.size()) ? path.get(t) : path.get(path.size() - 1);
                
                // 生成位置键
                String positionKey = pos.getX() + "_" + pos.getY() + "_" + t;
                
                if (positionAgentsAtTime.containsKey(positionKey)) {
                    // 发现冲突
                    Set<String> involved = new HashSet<>(positionAgentsAtTime.get(positionKey));
                    involved.add(agentId);
                    return new Conflict(Conflict.ConflictType.VERTEX, involved, pos, null, t);
                } else {
                    Set<String> agents = new HashSet<>();
                    agents.add(agentId);
                    positionAgentsAtTime.put(positionKey, agents);
                }
            }
        }
        return null; // 无冲突
    }
}