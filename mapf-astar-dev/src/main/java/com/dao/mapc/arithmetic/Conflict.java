package com.dao.mapc.arithmetic;

/**
 * @author Jie.Tan
 * @date 2025/3/11 11:29
 */

import lombok.Getter;

import java.util.HashSet;
import java.util.Set;

/**
 * 表示多智能体路径规划中的冲突（顶点冲突或边冲突）
 */
public class Conflict {
    // 冲突类型枚举
    public enum ConflictType {
        VERTEX,  // 顶点冲突（多个智能体在同一时间占据同一位置）
        EDGE     // 边冲突（智能体在相邻时间步交换位置）
    }

    // ------------ Getter 方法 ------------
    // 冲突类型
    @Getter
    private final ConflictType type;
    // 涉及的智能体ID集合（通常包含两个智能体）
    private final Set<String> involvedAgents;
    // 冲突位置1（顶点冲突时为冲突点，边冲突时为第一个智能体的起点）
    @Getter
    private final NodePoint position1;
    // 冲突位置2（仅边冲突有效，表示第二个智能体的起点）
    @Getter
    private final NodePoint position2;
    // 冲突发生的时间步
    @Getter
    private final int time;

    /**
     * 构造函数（顶点冲突）
     */
    public Conflict(ConflictType type, Set<String> involvedAgents, NodePoint position, int time) {
        this(type, involvedAgents, position, null, time);
    }

    /**
     * 构造函数（边冲突）
     */
    public Conflict(ConflictType type, Set<String> involvedAgents, NodePoint position1, NodePoint position2, int time) {
        this.type = type;
        this.involvedAgents = new HashSet<>(involvedAgents); // 防御性拷贝
        this.position1 = position1;
        this.position2 = position2;
        this.time = time;

        // 校验参数逻辑
        if (type == ConflictType.EDGE && position2 == null) {
            throw new IllegalArgumentException("边冲突需要两个位置参数");
        }
    }

    public Set<String> getInvolvedAgents() {
        return new HashSet<>(involvedAgents); // 返回不可修改的副本
    }

    @Override
    public String toString() {
        if (type == ConflictType.VERTEX) {
            return String.format("VERTEX冲突: 智能体%s在时间%d位置%s", involvedAgents, time, position1);
        } else {
            return String.format("EDGE冲突: 智能体%s在时间%d交换位置(%s↔%s)", involvedAgents, time, position1, position2);
        }
    }
}