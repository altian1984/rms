package com.dao.matrixMap.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 地图区域
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MapArea {

    private String code;
    /**
     * 区域内点位
     */
    private List<String> areaLocationIds;

    /**
     * 区域内存在的最大车数
     */
    private Integer maxSize;

    private List<String> storages;

    /**
     * 限制小车类型
     */
    private Map<String, SupportType> vehicleTypes;

    /**
     * 限制小车组
     */
    private Map<String,Integer> vehicleGroups;

    /**
     * 限制任务
     */
    private Map<String,Integer> taskCodes;

    /**
     * 限制时段
     */
    private List<TimeLimit> times;



}
