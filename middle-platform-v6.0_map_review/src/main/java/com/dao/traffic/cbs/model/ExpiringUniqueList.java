package com.dao.traffic.cbs.model;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 一个带有自动过期和唯一性检查功能的列表实现。
 * 内部使用 ConcurrentHashMap 存储元素，以保证线程安全和高效查找。
 *
 * @param <T> 列表中的元素类型
 */
public class ExpiringUniqueList<T> {

    private final Map<T, Long> map;
    private final Lock cleanupLock = new ReentrantLock();

    public ExpiringUniqueList() {
        this.map = new ConcurrentHashMap<>();
    }

    /**
     * 添加一个新元素。如果元素已存在且未过期，则返回 false。
     * 如果元素不存在或已过期，则添加新元素并返回 true。
     *
     * @param element 待添加的元素
     * @param duration 过期时间长度
     * @param unit     过期时间单位
     * @return 如果成功添加，返回 true；如果元素已存在且未过期，返回 false。
     */
    public boolean add(T element, long duration, TimeUnit unit) {
        // 清理已过期的元素
        cleanupExpiredElements();

        // 检查元素是否已存在且未过期
        Long expirationTime = map.get(element);
        if (expirationTime != null && System.currentTimeMillis() < expirationTime) {
            return false; // 元素已存在且未过期
        }

        // 计算新的过期时间
        long newExpirationTime = System.currentTimeMillis() + unit.toMillis(duration);
        map.put(element, newExpirationTime);
        return true;
    }

    /**
     * 判断元素是否存在且未过期。
     *
     * @param element 待检查的元素
     * @return 如果元素存在且未过期，返回 true；否则返回 false。
     */
    public boolean contains(T element) {
        // 清理已过期的元素
        cleanupExpiredElements();

        Long expirationTime = map.get(element);
        return expirationTime != null && System.currentTimeMillis() < expirationTime;
    }

    /**
     * 获取列表中当前所有未过期的元素数量。
     *
     * @return 未过期元素的数量
     */
    public int size() {
        cleanupExpiredElements();
        return map.size();
    }

    /**
     * 移除所有已过期的元素。
     * 使用可重入锁确保清理过程的线程安全。
     */
    private void cleanupExpiredElements() {
        if (cleanupLock.tryLock()) {
            try {
                long now = System.currentTimeMillis();
                Iterator<Map.Entry<T, Long>> iterator = map.entrySet().iterator();
                while (iterator.hasNext()) {
                    Map.Entry<T, Long> entry = iterator.next();
                    if (now > entry.getValue()) {
                        iterator.remove(); // 移除已过期的元素
                    }
                }
            } finally {
                cleanupLock.unlock();
            }
        }
    }

    /**
     * 清空列表。
     */
    public void clear() {
        map.clear();
    }
}
