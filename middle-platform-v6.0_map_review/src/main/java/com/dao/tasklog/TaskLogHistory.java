package com.dao.tasklog;

import com.dao.alert.entity.AlertCenter;
import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

/**
 * @author qianl
 * @description: 任务日志 包含 任务、小车、设备、充电桩信息
 * @date 2022-05-15
 */
@Data
@Document(collection = "DaoTaskLogHistory")
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoTaskLogHistoryIndex", def = "{taskId : 1, vehicleCode : 1, podId : 1,deviceId: 1,chargerId: 1 }")
        })
@NoArgsConstructor
@AllArgsConstructor
public class TaskLogHistory extends BaseEntity {
    //添加index
    @Id
    private String id;//主键
    //区域id
    private Integer siteId;
    //任务Id
    private String taskId;
    //小车id
    private String vehicleCode;
    //货物id
    private List<String> goods;
    //设备id 载具
    private String deviceId;
    //充电桩id
    private String chargerId;
    //触发cellId
    private Integer cellId;
    //日志记录类型 系统的任务或者小车的错误
    private LogType logType;
    //级别
    private LogLevel logLevel;
    //日志Id 错误code等
    private String logId;
    //日志名称 翻译code
    private String logName;
    //详情 包含上报的故障附加信息 key-value
    private List<AdditionalInfo> detail;
    //描述
    private String description;
    //操作人
    private String operator;
    //小车任务日志关联的 告警信息 前端显示用
    @Transient
    private List<AlertCenter> alertCenterList;


    public TaskLogHistory(String taskId, Integer siteId, String vehicleCode, List<String> goods, String deviceId, String chargerId, LogType logType, String logId,
                          String logName, String description, LogLevel logLevel, Integer cellId, List<AdditionalInfo> detail, String operator) {
        this.taskId = taskId;
        this.siteId = siteId;
        this.vehicleCode = vehicleCode;
        this.goods = goods;
        this.deviceId = deviceId;
        this.chargerId = chargerId;
        this.logType = logType;
        this.logId = logId;
        this.logName = logName;
        this.description = description;
        this.logLevel = logLevel;
        this.cellId = cellId;
        this.detail = detail;
        this.operator = operator;
    }

}

