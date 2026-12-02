package com.dao.matrixMap.entity.logic;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

@Data
public class Hoister implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;

    private String name;

    private String code;

    /**
     * 提供关联多个逻辑区的点位
     */
    private Map<Integer, HoisterLogicLocation> logicLocations;

}