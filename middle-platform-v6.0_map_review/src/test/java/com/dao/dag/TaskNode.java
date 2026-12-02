package com.dao.dag;

import java.util.*;
import java.util.concurrent.locks.Lock;

/**
 * DAG任务
 *
 * @author：AlexTian
 * @date: 2024/6/18
 */
class TaskNode {
    private String name;
    private List<TaskNode> dependencies;
    private Runnable task;
    private Lock resourceLock;

    public TaskNode(String name, Runnable task, Lock resourceLock) {
        this.name = name;
        this.dependencies = new ArrayList<>();
        this.task = task;
        this.resourceLock = resourceLock;
    }

    public String getName() {
        return name;
    }

    public List<TaskNode> getDependencies() {
        return dependencies;
    }

    public Runnable getTask() {
        return task;
    }

    public void addDependency(TaskNode node) {
        dependencies.add(node);
    }

    public void lockResource() {
        if (resourceLock != null) {
            resourceLock.lock();
        }
    }

    public void unlockResource() {
        if (resourceLock != null) {
            resourceLock.unlock();
        }
    }
}

