package com.dao.dag;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * DAG任务
 *
 * @author：AlexTian
 * @date: 2024/6/18
 */
class TaskScheduler {
    public List<TaskNode> topologicalSort(List<TaskNode> tasks) throws Exception {
        List<TaskNode> sortedTasks = new ArrayList<>();
        Set<TaskNode> visited = new HashSet<>();
        Set<TaskNode> visiting = new HashSet<>();

        for (TaskNode task : tasks) {
            if (!visited.contains(task)) {
                dfs(task, visited, visiting, sortedTasks);
            }
        }

        return sortedTasks;
    }

    private void dfs(TaskNode task, Set<TaskNode> visited, Set<TaskNode> visiting, List<TaskNode> sortedTasks) throws Exception {
        if (visiting.contains(task)) {
            throw new Exception("Detected a cycle in the graph");
        }

        if (!visited.contains(task)) {
            visiting.add(task);
            for (TaskNode dependency : task.getDependencies()) {
                dfs(dependency, visited, visiting, sortedTasks);
            }
            visiting.remove(task);
            visited.add(task);
            sortedTasks.add(task);
        }
    }
}

