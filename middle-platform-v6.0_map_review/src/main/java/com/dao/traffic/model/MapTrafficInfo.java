package com.dao.traffic.model;

import com.dao.mapf.pojo.map.GraphMap;
import com.dao.traffic.cbs.model.VehicleTrafficInfo;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @date 2025 11
 */
@Data
@NoArgsConstructor
public class MapTrafficInfo {

    /**
     * 站点ID
     */
    Integer siteId;

    /**
     * 地图信息
     * key: 区域编码, value: 区域内的地图信息
     */
    Map<String, GraphMap> graphMapMap = new HashMap<>();

    /**
     * 储位点位
     */
    List<String> storageLocationIds = new ArrayList<>();

    /**
     * 不能行走的点位
     */
    List<String> blockPointIds = new ArrayList<>();

    /**
     * 车辆交通信息. key: 区域编码, value: 区域内的车辆流量信息
     */
    Map<String, List<VehicleTrafficInfo>> vehicleTrafficInfoMap = new HashMap<>();

}
