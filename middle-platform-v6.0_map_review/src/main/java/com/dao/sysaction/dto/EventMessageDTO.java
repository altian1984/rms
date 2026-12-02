package com.dao.sysaction.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.dao.webhook.entity.EventType;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/01/06
 */

@Data
public class EventMessageDTO {
    /**
     * 事件code
     */
    @JsonIgnore
    private String eventCode;
    /**
     * 区域id
     */
    private Integer siteId;

    /**
     * 小车code
     */
    private String vehicleCode;

    /**
     * 小车类型
     */
    private String vehicleType;

    private String vehicleTypeName;

    private String vehicleModel;

    /**
     * 载具code
     */
    private List<String> loadCodes;

    /**
     * 载具方向 key-载具code，value-载具方向
     */
    private Map<String, Integer> loadAngle;

    private String locationId;

    private String navId;

    private Integer vehicleAngle;


    /**
     * 当前子任务步数
     */
    private String stepTaskId;

    /**
     * 任务id
     */
    private String taskId;

    /**
     * 事件类型
     */
    private EventType eventType;

    /**
     * 自定义任务的code
     */
    private String customTaskCode;

    /**
     * 电梯内部点
     */
    private Integer elevatorInnerCellId;

    /**
     * 电梯目标楼层
     */
    private Integer elevatorTargetFloor;

    /**
     * 电梯地图逻辑区Id
     */
    private String areaCode;

    /**
     * 电梯当前通知的消息点位类型
     */
    private String messageCellType;

    /**
     * 站点code
     */
    private String stationCode;

    /**
     * 站点任务数量
     */
    private Integer stationTasks;

    /**
     * 订单id
     */
    private String orderId;

    /**
     * 订单code
     */
    private String customOrderCode;

}
