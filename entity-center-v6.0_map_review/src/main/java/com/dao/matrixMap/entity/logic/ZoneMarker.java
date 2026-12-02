package com.dao.matrixMap.entity.logic;

import com.dao.matrixMap.entity.SupportType;
import com.dao.matrixMap.entity.TimeLimit;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ZoneMarker implements Serializable {

    private static final long serialVersionUID = 1L;

    //前端用
    private String id;

    private MarkerType type;

    private Integer x;

    private Integer y;

    private Integer width;

    private Integer height;

    private Integer radius;

    private String data;

    private String code;

    private String color;

    private String text;
    //前端用
    private String fontSize;
    //前端用
    private Double rotation;

    //组code
    private String groupCode;

    /**
     * 区域内存在的最大车数
     */
    private Integer maxSize = 10000;

    /**
     * 需要查看的小车类型
     */
    private List<SupportType> supportTypes;


    /**
     * 区域类型。pathlock,trafficLock,marker
     */
    private ZoneType zoneType = ZoneType.Marker;

    /**
     * 限制小车组
     */
    private List<String> vehicleGroups;

    /**
     * 限制任务
     */
    private List<String> taskCodes;

    /**
     * 限制时段
     */
    private List<TimeLimit> times;

    /**
     * 是否可以重算
     */
    private Boolean reExecuteFlag = true;
    /**
     * 激活标记
     */
    private Boolean activeFlag = false;
}
