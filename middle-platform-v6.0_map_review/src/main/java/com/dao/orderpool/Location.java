package com.dao.orderpool;

import lombok.Data;

@Data
public class Location {
    /**
     * 点位编码
     */
    private String locationCode;

    /**
     * 点位类型
     */
    //目标类型 CELL-点位 STORE-储位 STATION-站点
    private String locationType;
}
