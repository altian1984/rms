package com.dao.matrixMap.entity;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class DumpStation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 抛货站名称
     */
    private String name;

    /**
     * 抛货对应点或线
     */
    private List<DumpRelation> dumpBasket;

    /**
     * 抛货站x
     */
    private Integer x;

    /**
     * 抛货站y
     */
    private Integer y;

    /**
     * 准备抛货点id
     */
    private String locationId;

    /**
     * 目标点id
     */
    private String toLocationId;

    /**
     * 准备抛货点到实际抛货点距离
     */
    private Integer distance = 0;

    /**
     * 抛货小车方向
     */
    private Integer vehicleDirection;
}
