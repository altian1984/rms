package com.dao.traffic.cbs.model;


import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * 小车交通信息
 * @date 2025 11
 */
@Data
public class VehicleTrafficInfo {

    String vehicleId; // 小车ID

    String taskId; // 任务ID

    String currentLocationId; // 当前节点Id

    String areaCode; // 区域编码

    String scopeCode; // 范围编码

    boolean isLatentVehicle; // 是否为潜伏车。 潜伏车在下降的时候可以走储位，在顶升的时候不能走储位

    boolean isUpStatus; // 是否为顶升状态。  true: 顶升状态; false: 非顶升状态

    boolean isToolingVehicle; // 是否为工装车。 工具车一般不能走储位

    long stayTime; // 在点位上停留时间(mm)

    List<BriefPathPoint> pathPoints = new ArrayList<>(); // 路径节点

    List<BriefLockCell> lockCells = new ArrayList<>(); // 当前的锁格

    public VehicleTrafficInfo(String vehicleId) {
        this.vehicleId = vehicleId;
    }

    // 简洁版路径节点
    @Data
    @NoArgsConstructor
    public static class BriefPathPoint {

        public BriefPathPoint(String nodeId, int x, int y, int angle, int sequenceId) {
            this.nodeId = nodeId;
            this.x = x;
            this.y = y;
            this.angle = angle;
            this.sequenceId = sequenceId;
        }

        String nodeId; // 节点Id
        int x;
        int y;
        int angle; // 角度
        int sequenceId; // 路径序号，用于寻找OrderNode
    }

    // 简洁版锁格
    @Data
    @NoArgsConstructor
    public static class BriefLockCell {

        public BriefLockCell(String nodeId, int x, int y, int angle) {
            this.nodeId = nodeId;
            this.x = x;
            this.y = y;
            this.angle = angle;
        }

        String nodeId; // 锁格Id
        int x;
        int y;
        int angle; // 角度
    }

}
