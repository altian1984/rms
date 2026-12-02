package com.dao.matrixMap.dto;


import com.dao.common.Status;
import com.dao.matrixMap.entity.PopStationModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StationDTO {

    private String code;

    private Integer angle;

    private Integer direction;

    private Integer x;

    private Integer y;

    private String locationId;

    private String stationType;

    private String customType;

    private Boolean isDisabled = false;

    private String stationName;

    private String stationComment;

    private Status status;

    /**
     * 站点的旋转点
     */
    private List<Integer> rotateCellIds;

    /**
     * 站点的buffer点
     */
    private List<Integer> bufferCellIds;

    /**
     * 站点最大接pod数量
     */
    private Integer maxPod;

    /**
     * 存储点到站点的距离
     */
    private Map<String, Integer> distanceMap;

    /**
     * 潜伏料箱站点的模式 上架/捡货/理货
     */
    private PopStationModel model;
}
