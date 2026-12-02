package com.dao.traffic.cbs;

import com.dao.dto.base.vda5050.OrderNode;
import com.dao.model.path.LockPriority;
import com.dao.model.path.TrafficJamRelation;
import com.dao.traffic.cbs.dto.SitePointHeatDTO;
import com.dao.traffic.cbs.model.*;

import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

/**
 * @author Jie.Tan
 * @date 2025/2/12 16:04
 */
public class CBSData {

    // 是否生效，每个Site一个flag。 顺序规划
    public static Map<Integer, Boolean> dynamicallyAdjustCostsFlagMap = new NullSafeConcurrentMap<>();

    // 分拣重算标志
    public static Map<Integer, Boolean> sortRecalculateFlagMap = new NullSafeConcurrentMap<>();

    // 锁格优先级排序计算
    public static Map<Integer, Boolean> lockPriorityFlagMap = new NullSafeConcurrentMap<>();

    // 新动态路径计算标志
    public static Map<Integer, Boolean> newDynamicPathFlagMap = new NullSafeConcurrentMap<>();

    // CBS是否生效，每个Site一个flag, 基于冲突来算
    public static Map<Integer, Boolean> cbsFlagMap = new NullSafeConcurrentMap<>();

    // 点位热度开关
    public static Map<Integer, Boolean> pointHeatFlagMap = new NullSafeConcurrentMap<>();

    // 冲突基于搜索算法开关
    public static Map<Integer, Boolean> conflictBasedSearchEffectFlagMap = new NullSafeConcurrentMap<>();

    // 冲突基于搜索算法调试开关
    public static Map<Integer, Boolean> conflictBasedSearchDebugFlagMap = new NullSafeConcurrentMap<>();

    // CBS使用的点位向量数据
    public static Map<String, CBSAreaNodeVector> cbsAreaNodeVectorMap = new NullSafeConcurrentMap<>();

    // 任务节点使用信息
    public static Map<Integer, Map<String, List<OrderNode>>> taskNodeMap = new NullSafeConcurrentMap<>();


    // 锁格优先级
    /**
     * 锁格优先级
     * key: siteId
     * value: 锁格优先级
     */
    public static Map<Integer, LockPriority> lockPriorityMap = new NullSafeConcurrentMap<>();


     /**
     * A static concurrent map that stores traffic jam relation information.
     * Each entry in the map represents a traffic jam relation identified by a unique string key.
     * The key could be a combination of relevant identifiers such as site ID, area code, etc.,
     * and the value is a {@link TrafficJamRelation} object that contains details about the traffic jam relation.
     *
     * This map is thread-safe due to the use of {@link NullSafeConcurrentMap},
     * which ensures that multiple threads can access and modify the map simultaneously without data inconsistency.
     */
    public static Map<Integer, TrafficJamRelation> trafficJamRelationMap = new NullSafeConcurrentMap<>();

    /**
     * A static concurrent map that stores point heat information.
     * Each entry in the map represents a point's heat data identified by a unique string key.
     * The key could be a combination of relevant identifiers such as site ID, point code, etc.,
     * and the value is a {@link PointHeat} object that contains details about the point's heat,
     * such as congestion level, waiting time, etc.
     *
     * This map is thread-safe due to the use of {@link NullSafeConcurrentMap},
     * which ensures that multiple threads can access and modify the map simultaneously without data inconsistency.
     */
    public static Map<String, PointHeat> pointHeatMap = new NullSafeConcurrentMap<>();

    // Site的热度数据
    public static Map<Integer, SitePointHeatDTO> sitePointHeatDTOMap = new NullSafeConcurrentMap<>();


    /**
     * Retrieve a task map based on the site ID and filter out a specific vehicle.
     *
     * @param siteId      The ID of the site for which the task map is retrieved.
     * @param vehicleCode The code of the vehicle to be filtered out from the task map.
     * @return A map where the key is a string and the value is a list of OrderNode objects,
     *         representing the task map after filtering out the specified vehicle.
     */
    public static Map<String, List<OrderNode>> getTaskMapBySiteIdAndFilterVehicle(Integer siteId, String vehicleCode) {
        // Retrieve the task map for the given site ID. If the map does not exist, create a new NullSafeConcurrentMap.
        Map<String, List<OrderNode>> map = taskNodeMap.computeIfAbsent(siteId, k -> new NullSafeConcurrentMap<>());
        // Remove the entry corresponding to the specified vehicle code from the task map.
        map.remove(vehicleCode);
        // Return the task map after filtering out the specified vehicle.
        return map;
    }

    // 点位热度 - 等待时间系数
    public static Map<Integer, Integer> waitingTimeCoefficientMap = new NullSafeConcurrentMap<>();

    // 点位热度 - 拥塞程度系数
    public static Map<Integer, Integer> congestionCoefficientMap = new NullSafeConcurrentMap<>();

    // CBS解决方案
    public static Map<String, CBSSolution> cbsSolutionMap = new NullSafeConcurrentMap<>();

    // CBS待处理的冲突(地图ID - 死锁记录)
    public static Map<String, DeadLockRecord> cbsConflictRelationMap = new NullSafeConcurrentMap<>();

    public static Map<String, DeadLockResolveVerticle> deadLockResolveVerticleMap = new NullSafeConcurrentMap<>();

}
