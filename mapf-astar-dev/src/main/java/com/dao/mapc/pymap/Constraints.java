package com.dao.mapc.pymap;
import lombok.Getter;
import java.util.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;


/**
 * @author Jie.Tan
 * @date 2025/3/11 17:46
 */

// 约束类，用于表示代理的约束信息
@Getter
public class Constraints {

    // 获取代理约束信息
    // 存储每个智能体在不同时间的约束位置集合
    private Map<Agent, Map<Integer, Set<Point>>> agentConstraints;

    // 构造函数，初始化代理约束信息
    public Constraints() {
        this.agentConstraints = new HashMap<>();
    }

    // 复制当前约束并添加新的约束
    public Constraints fork(Agent agent, Point obstacle, int start, int end) {
        // 复制当前的约束信息
        Map<Agent, Map<Integer, Set<Point>>> agentConstraintsCopy = new HashMap<>(this.agentConstraints);
        for (int time = start; time < end; time++) {
            // 为指定智能体在指定时间添加约束位置
            agentConstraintsCopy.computeIfAbsent(agent, k -> new HashMap<>())
                    .computeIfAbsent(time, k -> new HashSet<>())
                    .add(obstacle);
        }
        // 创建新的约束对象并设置复制后的约束信息
        Constraints newConstraints = new Constraints();
        newConstraints.agentConstraints = agentConstraintsCopy;
        return newConstraints;
    }

    // 获取指定代理的约束信息
    public Map<Integer, Set<Point>> get(Agent agent) {
        return agentConstraints.get(agent);
    }

    // 设置默认值
    public Map<Integer, Set<Point>> setdefault(Agent key, Map<Integer, Set<Point>> defaultVal) {
        return agentConstraints.computeIfAbsent(key, k -> defaultVal);
    }

    // 重写 toString 方法，返回代理约束信息的字符串表示
    @Override
    public String toString() {
        return agentConstraints.toString();
    }
}

