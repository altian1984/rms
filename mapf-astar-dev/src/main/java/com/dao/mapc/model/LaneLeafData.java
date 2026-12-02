package com.dao.mapc.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 通道叶数据
 * @author Jie.Tan
 * @date 2025/2/19 14:34
 */
@Data
@NoArgsConstructor
public class LaneLeafData {

    // TODO： 考虑多个叶节点
    String leafRootPoint; // 叶根节点
    int leafRootIndex;
    List<String> leafPointIds = new LinkedList<>(); // 停留的分叉点，有顺序，一般不超过3个。
    List<String> leafLeftPointIds = new LinkedList<>(); // 分支左侧点位
    List<String> leafRightPointIds = new LinkedList<>(); // 分支右侧点位
    int leafDepth; // 深度

    boolean isLock; // 是否锁定
    String lockVehicleId; // 锁定的小车ID

    Map<String, String> vehicleLock = new ConcurrentHashMap<>(); // 小车锁. <小车ID，点位ID>
}
