package com.dao.traffic.cbs.util;

import com.dao.traffic.cbs.model.BlockRelation;

import java.util.*;

/**
 * @author Jie.Tan
 * @date 2025/4/25 17:54
 */
public class BlockRelationAssociationFinder {

    public static Map<String, Integer> findAssociationsCount(List<BlockRelation> relations) {

        Map<String, Integer> result = new HashMap<>();

        findAssociations(relations).forEach(relation -> {
            result.put(relation.source, result.getOrDefault(relation.source, 0) + 1);
        });

        return result;
    }

    public static List<BlockRelation> findAssociations(List<BlockRelation> relations) {
        // 构建图
        Map<String, List<String>> graph = new HashMap<>();
        for (BlockRelation relation : relations) {
            graph.computeIfAbsent(relation.source, k -> new ArrayList<>()).add(relation.target);
        }

        List<BlockRelation> result = new ArrayList<>();
        // 遍历每个节点，进行深度优先搜索
        for (String source : graph.keySet()) {
            Set<String> visited = new HashSet<>();
            dfs(graph, source, source, visited, result);
        }
        return result;
    }

    private static void dfs(Map<String, List<String>> graph, String start, String current, Set<String> visited, List<BlockRelation> result) {
        if (!graph.containsKey(current)) {
            return;
        }
        for (String neighbor : graph.get(current)) {
            if (!visited.contains(neighbor)) {
                visited.add(neighbor);
                result.add(new BlockRelation(start, neighbor));
                dfs(graph, start, neighbor, visited, result);
            }
        }
    }

    public static void main(String[] args) {
        List<BlockRelation> relations = new ArrayList<>();
        relations.add(new BlockRelation("A", "B"));
        relations.add(new BlockRelation("B", "C"));
        relations.add(new BlockRelation("B", "E"));
        relations.add(new BlockRelation("C", "D"));
//        relations.add(new BlockRelation("D", "A"));

        List<BlockRelation> associations = findAssociations(relations);
        for (BlockRelation association : associations) {
            System.out.println(association);
        }

        Map<String, Integer> result = findAssociationsCount(relations);
        for (Map.Entry<String, Integer> entry : result.entrySet()) {
            System.out.println(entry.getKey() + " -> " + entry.getValue());
        }
    }

}
