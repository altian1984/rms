package com.dao.mapc.type;


/**
 * @author Jie.Tan
 * @date 2025/1/3 15:15
 */
public enum CollisionType {
    Same, // 方向一致
    Opposite, // 方向相反
    Penetration // 方向穿插（90 or 270）
}
