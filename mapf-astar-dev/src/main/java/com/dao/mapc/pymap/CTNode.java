package com.dao.mapc.pymap;
import lombok.Getter;

import java.util.*;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2025/3/11 17:45
 */

// 约束树节点类，用于表示约束树中的一个节点
@Getter
public class CTNode implements Comparable<CTNode> {
    // 获取节点的约束
    private Constraints constraints;
    // 获取节点的解决方案
    private Map<Agent, List<Point>> solution;
    // 获取节点的成本
    private int cost;

    // 构造函数，初始化节点的约束和解决方案，并计算成本
    public CTNode(Constraints constraints, Map<Agent, List<Point>> solution) {
        this.constraints = constraints;
        this.solution = solution;
        this.cost = sic(solution);
    }

    // 计算 Sum-of-Individual-Costs 启发式成本
    private static int sic(Map<Agent, List<Point>> solution) {
        int sum = 0;
        for (Map.Entry<Agent, List<Point>> entry : solution.entrySet()) {
            sum += entry.getValue().size();
        }
        return sum;
    }

    // 实现 Comparable 接口，用于比较节点的成本
    @Override
    public int compareTo(CTNode other) {
        return this.cost - other.cost;
    }

    // 重写 toString 方法，返回节点的约束信息
    @Override
    public String toString() {
        return constraints.getAgentConstraints().toString();
    }
}

