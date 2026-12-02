package com.dao.matrixMap.entity.logic;

import lombok.Data;

import java.util.List;

/**
 * 地图门架点位
 *
 * @author wallen
 * @date 2023/5/23 15:24
 */
@Data
public class MapGantryPoint {
    /**
     * 货架站点(locationId)
     */
    private String pointCode;

    /**
     * 货架站点code
     */
    private String stationCode;

    //入站点
    private String enterPointCode;
    /**
     * 货架规格
     */
    private List<String> podSpecificationCode;
    /**
     * 缓存点/等待点
     */
    private List<String> waitingPoints;
}
