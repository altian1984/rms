package com.dao.mapc.model;

import com.dao.mapc.type.LaneOrder;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

/**
 * @author Jie.Tan
 * @date 2025/1/21 11:03
 */
@Data
public class LaneData {

    String laneId; // 通道ID
    LinkedList<String> pointIds = new LinkedList<>(); // 通道点位
    LaneOrder laneOrder = LaneOrder.UNORDERED;
    List<String> reversePointIds = new LinkedList<>(); // 逆向点位

    LinkedList<Line> lines = new LinkedList<>(); // 通道路径线

    Set<String> innerForkPoint = new HashSet<>(); // 通道内分叉的点，有可能做避让。
    List<List<String>> subSectionPointIds = new LinkedList<>(); // 分段点位 (包含两端的端点)，按通道顺序
    Map<String, LaneLeafData> laneLeafDataList = new HashMap<>(); // 通道内的分叉数据 <分叉点，数据>
    Map<String, LaneVehicleData> laneVehicleDataMap = new HashMap<>(); // 通道内小车的数据 <小车，数据>

    boolean isOneDirection = false ; // 是否只有一个方向（一个方向负责进，另一个方向负责出）
    String oneDirectionIn; // 一个方向的情况下，进入点
    String oneDirectionOut; // 一个方向的情况下，离开点

    boolean isOneEndPoint = false ; // 是否是死胡同（只有一个端点能进和出，另一个端点既不能进也不能出）
    String theOnlyEndPoint; // 判断出死胡同，记录的死胡同点
    String theOnlyEndOutPoint; // 判断出死胡同，死胡同可离开点

    GraphMap graphmap; // 图数据

    public LaneData() {
    }

    public void setPointIds(LinkedList<String> pointIds) {
        this.pointIds = pointIds;
        this.laneId = String.join("_", pointIds);
    }


}
