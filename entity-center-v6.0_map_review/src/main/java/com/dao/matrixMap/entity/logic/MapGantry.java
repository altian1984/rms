package com.dao.matrixMap.entity.logic;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 地图门架
 *
 * @author wallen
 * @date 2023/5/23 15:24
 */
@Data
public class MapGantry implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    /**
     * 唯一（不自动生成）
     */
    private String code;
    /**
     * 地图门架点位
     */
    private List<MapGantryPoint> mapGantryPoints;
}
