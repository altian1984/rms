package com.dao.matrixMap.entity;

import lombok.Data;

import java.io.Serializable;

@Data
public class DumpRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 货框KEY
     */
    private String key;

    /**
     * 货框x
     */
    private Integer x;

    /**
     * 货框y
     */
    private Integer y;

    /**
     * 货框方向
     */
    private Integer direction;

    /**
     * 货框离路线的距离
     */
    private Integer distance;

    /**
     * 小车在抛物点的速度
     */
    private Integer speed;
}
