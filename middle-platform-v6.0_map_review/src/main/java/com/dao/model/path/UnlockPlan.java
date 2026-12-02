package com.dao.model.path;

import com.dao.mapc.arithmetic.NodePoint;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

/**
 * 解锁方案
 * 有解锁方案的车，在锁格轮询的时候，优先级最高
 * 然后看LockPriority
 *
 * @author Jie.Tan
 * @date 2025/4/22 17:15
 */
@Data
@NoArgsConstructor
public class UnlockPlan {

    String planId; // 方案ID

    long creatTime; // 创建时间

    boolean isValid = true; // 方案有效，默认true。 如果小车行驶的路径和时间偏离方案，则此方案会无效

    Set<String> vehicleIdSet; // 车辆集合

    Map<String, List<NodePoint>> solution; // 方案. key: vehicleId, value: 带时间步的点位集合

    public UnlockPlan(String planId, long creatTime, Map<String, List<NodePoint>> solution) {
        this.planId = planId;
        this.creatTime = creatTime;
        this.solution = solution;
    }

    // UnlockPlan 的深拷贝方法
    public UnlockPlan deepCopy() {
        UnlockPlan copy = new UnlockPlan();
        // 复制基本类型属性
        copy.planId = this.planId;
        copy.creatTime = this.creatTime;
        copy.isValid = this.isValid;

        // 深拷贝 vehicleIdSet
        if (this.vehicleIdSet != null) {
            copy.vehicleIdSet = new HashSet<>(this.vehicleIdSet);
        }

        // 深拷贝 solution
        if (this.solution != null) {
            copy.solution = new HashMap<>();
            for (Map.Entry<String, List<NodePoint>> entry : this.solution.entrySet()) {
                String vehicleId = entry.getKey();
                List<NodePoint> nodePoints = entry.getValue();
                List<NodePoint> copiedNodePoints = new ArrayList<>();
                for (NodePoint nodePoint : nodePoints) {
                    // 假设 NodePoint 有 deepCopy 方法
                    NodePoint copiedNodePoint = new NodePoint();
                    copiedNodePoint.setNodeId(nodePoint.getNodeId());
                    copiedNodePoint.setX(nodePoint.getX());
                    copiedNodePoint.setY(nodePoint.getY());
                    copiedNodePoint.setTime(nodePoint.getTime());
                    copiedNodePoints.add(copiedNodePoint);
                }
                copy.solution.put(vehicleId, copiedNodePoints);
            }
        }

        return copy;
    }

}
