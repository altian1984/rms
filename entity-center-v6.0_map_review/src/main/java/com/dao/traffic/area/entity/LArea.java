package com.dao.traffic.area.entity;


import com.dao.entity.common.BaseEntity;
import com.dao.matrixMap.entity.SupportType;
import com.dao.matrixMap.entity.TimeLimit;
import com.dao.matrixMap.entity.logic.Node;
import com.dao.matrixMap.entity.logic.ZoneType;
import com.dao.traffic.estop.entity.EStopType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 急停配置信息
 */
@Document(collection = "DaoLArea")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LArea extends BaseEntity implements Serializable {

    /**
     * 唯一编码
     */
    @Id
    private String code;

    /**
     * 名称
     */
    private String name;

    /**
     * 组名称
     */
    private String group;

    /**
     * 地图ID
     */
    private String mapId;

    /**
     * 是否是固定暂停区
     */
    private Boolean isFixed = false;

    /**
     * 类型
     */
    private EStopType areaType = EStopType.Area;

    /**
     * 模式
     */
    private ZoneType areaMode = ZoneType.Marker;

    /**
     * 状态
     */
    private boolean activated = false;

    /**
     * 交互状态
     */
    private boolean interactive = false;

    /**
     * site全局
     */
    private Integer siteId;

    /**
     * 逻辑区
     */
    private String areaCode;

    /**
     * 点位ID
     */
    private String locationId;

    /**
     * 点位X坐标
     */
    private Integer x;

    /**
     * 点位Y坐标
     */
    private Integer y;

    /**
     * 矩形角度
     */
    private Integer angle = 0;

    /**
     * 矩形X方向长度
     */
    private Integer xlength;

    /**
     * 矩形Y方向长度
     */
    private Integer ylength;

    /**
     * 圆形半径
     */
    private Integer r;

    /**
     * 字体大小
     */
    private Integer fontSize;

    /**
     * 颜色
     */
    private String color;

    /**
     * 是否推送状态
     */
    private boolean isSendMsg = false;

    /**
     * 区域内点位
     */
    private List<String> areaLocationIds;

    /**
     * 区域内存在的最大车数
     */
    private Integer maxSize;

    /**
     * 限制小车类型
     */
    private List<SupportType> vehicleTypes;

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

    /**
     * 方向限制
     */
    private Map<String, AreaAngleLimit> areaAngleLimits;

    /**
     * 矩阵点
     */
    private Node[] node;
}
