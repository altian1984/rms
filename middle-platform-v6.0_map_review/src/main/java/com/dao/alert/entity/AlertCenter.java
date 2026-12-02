package com.dao.alert.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.common.BaseEntity;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @author qianl
 * @description: 小车及任务警告信息
 * @date 2021-11-25
 */
@Data
@Document(collection = "DaoAlertCenter")
@CompoundIndexes(
        {
                @CompoundIndex(name = "AlertCenterIndex", def = "{taskId : 1, vehicleCode : 1}")
        })
public class AlertCenter extends BaseEntity {

    @Id
    private String id;//告警ID

    private Integer siteId;

    AlertType alertType; // 任务告警，小车告警，系统告警

    Map<String, AlertDetail> alertDetailMap;// 任务告警 String 为 任务ID，小车告警，String为小车ID，系统告警，String为系统错误ID

    @Transient
    List<AlertItem> alertItemList; //前端显示用

    String vehicleModel; //前端显示用

    String vehicleType; //前端显示用

    String vehicleCode;

    List<String> vehicleGroup;

    String chargerId;

    /**
     * Vehicle的类型名称（前段显示）
     */
    @Transient
    private String vehicleTypeName;

    String taskId;

    Boolean isDismissed = false; //告警是否解除

    private String dismissedUserName;//处理人

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    LocalDateTime dismissedTime;//解除时间

    Boolean hasReported; //是否上报过

    Boolean needReport; //是否需要上报

    long existTime = -1;

    //记录频道增量推送时间  key broadcastchannel id
    private Map<String,Long> pushTimeMap;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    LocalDateTime reportTime;//最近上报时间

}

