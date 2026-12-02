package com.dao.model.path;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 *
 * 锁格优先级, 锁格优先级越高，越优先执行
 * 锁格轮询先看有没有解锁方案，如果有，则按照解锁方案执行。
 *
 * @author Jie.Tan
 * @date 2025/4/22 20:08
 */
@Data
@NoArgsConstructor
public class LockPriority {

    Integer siteId; // siteId。

    String areaCode; // 区域编码

    List<UnlockPlan> unlockPlans = new CopyOnWriteArrayList<>();

    Map<String, Integer> priorityMap = new NullSafeConcurrentMap<>(); // key: vehicleUniqueId, value: 优先级。 优先级越高，越优先执行

    public LockPriority(Integer siteId, String areaCode) {
        this.siteId = siteId;
        this.areaCode = areaCode;
    }

    public LockPriority(Integer siteId) {
        this.siteId = siteId;
    }

    // 深拷贝方法
    public LockPriority deepCopy() {
        LockPriority copy = new LockPriority(siteId, areaCode);
        // 深拷贝 unlockPlans
        for (UnlockPlan plan : unlockPlans) {
            copy.unlockPlans.add(plan.deepCopy());
        }
        // 复制 priorityMap，由于 Integer 是不可变对象，直接复制键值对
        copy.priorityMap.putAll(priorityMap);
        return copy;
    }
}
