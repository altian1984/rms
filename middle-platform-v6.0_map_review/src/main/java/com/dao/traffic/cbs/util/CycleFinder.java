package com.dao.traffic.cbs.util;

import com.dao.traffic.cbs.model.BlockRelation;

import java.util.*;

/**
 *
 * 想找出所有循环阻挡关系，也就是形成**环（Cycle）的路径，比如 A → B → C → A。这属于有向图中找所有简单环（simple cycles）**的问题。
 *
 * 我们可以建图后，使用Tarjan算法或者Johnson’s algorithm查找所有有向环。下面是一个基于 DFS 的简单版本实现，适合处理不特别大的数据集。
 *
 * @author Mireille
 * @date 2025 07
 */
public class CycleFinder {


    // 构建图 & 查找所有有向环
    public static List<List<String>> findCycles(List<BlockRelation> relations) {
        // 构建邻接图
        Map<String, List<String>> graph = new HashMap<>();
        for (BlockRelation rel : relations) {
            graph.computeIfAbsent(rel.source, k -> new ArrayList<>()).add(rel.target);
        }

        Set<String> visitedGlobal = new HashSet<>();
        List<List<String>> cycles = new ArrayList<>();
        LinkedList<String> path = new LinkedList<>();

        for (String node : graph.keySet()) {
            dfs(node, graph, visitedGlobal, new HashSet<>(), path, cycles);
        }

        List<List<String>> uniqueCycles = removeDuplicateCycles(cycles);
        List<List<String>> mergedCycles = mergeLists(uniqueCycles);

        while (true) {
            // 再看看relations里面有没有指向这个mergedCycles的
            int addCount = 0;
            for (List<String> cycle : mergedCycles) {
                List<String> tmp = new ArrayList<>();
                for (BlockRelation rel : relations) {
                    if (cycle.contains(rel.target) && !cycle.contains(rel.source)) {
                        // 说明这个cycle是被指向的，需要合并
                        tmp.add(rel.source);
                        addCount++;
                    }
                }
                if (!tmp.isEmpty()) {
                    cycle.addAll(tmp);
                }
            }
            mergedCycles = mergeLists(uniqueCycles);
            if (addCount == 0) {
                break;
            }
        }
        return mergedCycles;
    }

    // 深度优先搜索，查找闭合路径
    private static void dfs(String node,
                            Map<String, List<String>> graph,
                            Set<String> visitedGlobal,
                            Set<String> currentStack,
                            LinkedList<String> path,
                            List<List<String>> cycles) {

        if (currentStack.contains(node)) {
            // 构成环：回到了之前在当前路径中的点
            List<String> cycle = new ArrayList<>();
            Iterator<String> iter = path.descendingIterator();
            while (iter.hasNext()) {
                String cur = iter.next();
                cycle.add(0, cur);
                if (cur.equals(node)) break;
            }
            cycle.add(node); // 闭环补尾
            if (cycle.size() >= 3) { // 至少两个边：A->B->A 也算
                cycles.add(cycle);
            }
            return;
        }

        if (visitedGlobal.contains(node)) return;

        visitedGlobal.add(node);
        currentStack.add(node);
        path.addLast(node);

        for (String neighbor : graph.getOrDefault(node, Collections.emptyList())) {
            dfs(neighbor, graph, visitedGlobal, currentStack, path, cycles);
        }

        currentStack.remove(node);
        path.removeLast();
    }

    // 查找互相阻挡对：A→B 且 B→A
    public static List<List<String>> findMutualBlocks(List<BlockRelation> relations) {
        Set<String> relationSet = new HashSet<>();
        Set<String> visitedPairs = new HashSet<>();
        List<List<String>> mutualBlocks = new ArrayList<>();

        for (BlockRelation rel : relations) {
            relationSet.add(rel.source + "->" + rel.target);
        }

        for (BlockRelation rel : relations) {
            String rev = rel.target + "->" + rel.source;
            String key = rel.source.compareTo(rel.target) < 0
                    ? rel.source + "|" + rel.target
                    : rel.target + "|" + rel.source;

            if (relationSet.contains(rev) && !visitedPairs.contains(key)) {
                mutualBlocks.add(Arrays.asList(rel.source, rel.target));
                visitedPairs.add(key);
            }
        }

        return mutualBlocks;
    }

    // 去除重复环（如 A→B→C→A 与 B→C→A→B）
    public static List<List<String>> removeDuplicateCycles(List<List<String>> rawCycles) {
        Set<String> unique = new HashSet<>();
        List<List<String>> result = new ArrayList<>();

        for (List<String> cycle : rawCycles) {
            // 归一化（最小字典序旋转）
            List<String> normalized = normalizeCycle(cycle);
            String key = String.join("->", normalized);
            if (unique.add(key)) {
                result.add(normalized);
            }
        }

        return result;
    }

    /**
     * 合并并去重 List<List<String>> 中包含共同元素的内部列表。
     *
     * @param lists 待处理的列表集合
     * @return 合并去重后的列表集合
     */
    public static List<List<String>> mergeLists(List<List<String>> lists) {
        if (lists == null || lists.isEmpty()) {
            return new ArrayList<>();
        }

        // 构建图：
        // 1. nodeMap: 存储每个元素所属的列表索引
        Map<String, Integer> nodeMap = new HashMap<>();
        // 2. graph: 邻接表，表示列表之间的连接关系
        Map<Integer, List<Integer>> graph = new HashMap<>();

        for (int i = 0; i < lists.size(); i++) {
            List<String> currentList = lists.get(i);
            // 为每个列表初始化图节点
            graph.put(i, new ArrayList<>());

            for (String element : currentList) {
                if (nodeMap.containsKey(element)) {
                    // 如果该元素已存在于其他列表，则表示两者相连
                    int existingIndex = nodeMap.get(element);
                    graph.get(i).add(existingIndex);
                    graph.get(existingIndex).add(i);
                } else {
                    // 否则，记录该元素及其所属的列表索引
                    nodeMap.put(element, i);
                }
            }
        }

        // 遍历图，合并连接的组件
        List<List<String>> mergedLists = new ArrayList<>();
        Set<Integer> visited = new HashSet<>();

        for (int i = 0; i < lists.size(); i++) {
            if (!visited.contains(i)) {
                // 使用 DFS 查找连接的组件
                Set<String> mergedSet = new HashSet<>();
                Stack<Integer> stack = new Stack<>();
                stack.push(i);
                visited.add(i);

                while (!stack.isEmpty()) {
                    int currentIndex = stack.pop();
                    mergedSet.addAll(lists.get(currentIndex));

                    for (int neighbor : graph.getOrDefault(currentIndex, Collections.emptyList())) {
                        if (!visited.contains(neighbor)) {
                            visited.add(neighbor);
                            stack.push(neighbor);
                        }
                    }
                }
                mergedLists.add(new ArrayList<>(mergedSet));
            }
        }

        return mergedLists;
    }

    private static List<String> normalizeCycle(List<String> cycle) {
        int n;
        List<String> base;

        // 检查是否为闭合环（最后一个点与第一个点重复）
        if (cycle.size() > 1 && cycle.get(0).equals(cycle.get(cycle.size() - 1))) {
            n = cycle.size() - 1;
            base = cycle.subList(0, n);
        } else {
            n = cycle.size();
            base = cycle;
        }

        if (n <= 1) {
            return cycle;
        }

        int start = 0;
        for (int i = 1; i < n; i++) {
            for (int j = 0; j < n; j++) {
                String s1 = base.get((i + j) % n);
                String s2 = base.get((start + j) % n);
                int cmp = s1.compareTo(s2);
                if (cmp < 0) {
                    start = i;
                    break;
                } else if (cmp > 0) {
                    break;
                }
            }
        }

        List<String> normalized = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            normalized.add(base.get((start + i) % n));
        }

        // 如果原始输入是闭合环，则在末尾重新闭合
        if (cycle.size() > 1 && cycle.get(0).equals(cycle.get(cycle.size() - 1))) {
            normalized.add(normalized.get(0));
        }

        return normalized;
    }

    // 测试示例
    public static void main(String[] args) {
        List<BlockRelation> input = Arrays.asList(
                new BlockRelation("A", "B", 1),
                new BlockRelation("B", "C", 1),
                new BlockRelation("C", "A", 1), // A→B→C→A
                new BlockRelation("C", "D", 1),
                new BlockRelation("D", "E", 1),
                new BlockRelation("E", "C", 1), // C→D→E→C
                new BlockRelation("F", "G", 1),
                new BlockRelation("G", "F", 1)  // F↔G
        );

        System.out.println("有向图中的环：");
        List<List<String>> cycles = findCycles(input);
        for (List<String> cycle : cycles) {
            System.out.println("Cycle: " + String.join(" -> ", cycle));
        }

        System.out.println("\n互相阻挡的对象对：");
        List<List<String>> mutuals = findMutualBlocks(input);
        for (List<String> pair : mutuals) {
            System.out.println("Mutual Block: " + pair.get(0) + " <-> " + pair.get(1));
        }
    }


}
