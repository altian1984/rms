package com.dao.traffic.cbs.model;

import com.dao.dto.base.vda5050.OrderNode;
import com.dao.mapc.model.LaneData;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 地图中的任务路径数据
 * @author Jie.Tan
 * @date 2025/2/18 14:18
 */
@Data
@NoArgsConstructor
public class MapPathData {

    String uniqueId; // 结合SiteId + mapId + areaCode
    Integer siteId;
    String vehicleUniqueId; // 车辆ID
    List<OrderNode> runningNodes; // 当前使用的路径节点
    List<LaneData> laneDataList = new ArrayList<>(); // 当前通道
}
