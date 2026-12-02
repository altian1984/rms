package com.dao.dag;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * DAG任务
 *
 * @author：AlexTian
 * @date: 2024/6/18
 */
public class DAGExampleWithConditionsAndLocks {
    public static void main(String[] args) {
        try {
            // 创建锁
            Lock lockA = new ReentrantLock();
            Lock lockB = new ReentrantLock();
            Lock lockC1 = new ReentrantLock();
            Lock lockC2 = new ReentrantLock();
            Lock lockD = new ReentrantLock();

            // 创建任务节点，定义不同条件下的任务
            TaskNode taskA = new TaskNode("A", () -> System.out.println("执行任务A"), lockA);
            TaskNode taskB = new TaskNode("B", () -> System.out.println("执行任务B"), lockB);
            TaskNode taskC1 = new TaskNode("C1", () -> System.out.println("执行任务C1"), lockC1);
            TaskNode taskC2 = new TaskNode("C2", () -> System.out.println("执行任务C2"), lockC2);
            TaskNode taskD = new TaskNode("D", () -> System.out.println("执行任务D"), lockD);

            // 定义依赖关系
            taskB.addDependency(taskA);
            taskC1.addDependency(taskB);
            taskC2.addDependency(taskB);
            taskD.addDependency(taskC1);
            taskD.addDependency(taskC2);

            // 创建任务列表
            List<TaskNode> tasks = Arrays.asList(taskA, taskB, taskC1, taskC2, taskD);

            // 进行拓扑排序
            TaskScheduler scheduler = new TaskScheduler();
            List<TaskNode> sortedTasks = scheduler.topologicalSort(tasks);

            // 在所有任务开始前锁定资源（如果需要）
            lockA.lock();
            lockB.lock();
            lockC1.lock();
            lockC2.lock();
            lockD.lock();

            try {
                // 按顺序执行任务，根据条件选择执行哪个分支
                for (TaskNode task : sortedTasks) {
                    if (task.getName().equals("C1") || task.getName().equals("C2")) {
                        if (someCondition()) {
                            if (task.getName().equals("C1")) {
                                task.lockResource();
                                try {
                                    task.getTask().run();
                                } finally {
                                    task.unlockResource();
                                }
                            }
                        } else {
                            if (task.getName().equals("C2")) {
                                task.lockResource();
                                try {
                                    task.getTask().run();
                                } finally {
                                    task.unlockResource();
                                }
                            }
                        }
                    } else {
                        task.lockResource();
                        try {
                            task.getTask().run();
                        } finally {
                            task.unlockResource();
                        }
                    }
                }
            } finally {
                // 解锁资源（如果在所有任务前锁定资源）
                lockA.unlock();
                lockB.unlock();
                lockC1.unlock();
                lockC2.unlock();
                lockD.unlock();
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    private static boolean someCondition() {
        // 定义具体条件逻辑
        return Math.random() > 0.5;
    }
}

