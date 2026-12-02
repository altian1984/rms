package com.dao.entity.lock;


/**
 * @author Jie.Tan
 * @date 2022/2/28 5:10 PM
 */
public enum LockLevel {
    BODY(1), // 本体锁，每个车有且必须有一个本体锁
    FROCK(2), // 工装
    CARGO(3), // 货品
    RESERVE4(4),
    RESERVE5(5),
    RESERVE6(6),
    RESERVE7(7),
    RESERVE8(8),
    RESERVE9(9),
    RESERVE10(10),
    TOOLING(11),
    EQUIPMENT(12),
    BODY_TOP(13),
    BODY_TOOLING(14);

    private int level;

    LockLevel(int level) {
        this.level = level;
    }
}
