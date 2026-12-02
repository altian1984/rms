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
@Document(collection = "DaoTaskLog")
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoTaskLogIndex", def = "{taskId : 1, vehicleCode : 1, podId : 1,deviceId: 1,chargerId: 1 }")
        })
@NoArgsConstructor
@AllArgsConstructor
public class TaskLog extends BaseEntity {
    //添加index
    @Id
    private String id;//主键
    //区域id
    private Integer siteId;
    //任务Id
    private String taskId;
    //小车id
    private String vehicleCode;
    //小车类型
    private String vehicleType;
    //小车模型
    private String vehicleModel;
    //载具id
    private String loadUniqueId;
    //储位id
    private String storageUniqueId;
    //小车容器中的载具
    private List<String> loads;
    //设备id 载具
    private String deviceId;
    //充电桩id
    private String chargerId;
    //触发locationId
    private String locationId;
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
    //description内容中的填充参数
    private Object[] arguments;


    public TaskLog(String id, String taskId, Integer siteId, String vehicleCode, String vehicleModel, String vehicleType, List<String> loads, String deviceId, String chargerId, LogType logType, String logId,
                   String logName, String description, LogLevel logLevel, String locationId, List<AdditionalInfo> detail, String operator, String loadUniqueId, String storageUniqueId, Object... arguments) {
        this.id = id;
        this.taskId = taskId;
        this.siteId = siteId;
        this.vehicleCode = vehicleCode;
        this.vehicleModel = vehicleModel;
        this.vehicleType = vehicleType;
        this.loads = loads;
        this.deviceId = deviceId;
        this.chargerId = chargerId;
        this.logType = logType;
        this.logId = logId;
        this.logName = logName;
        this.description = description;
        this.logLevel = logLevel;
        this.locationId = locationId;
        this.detail = detail;
        this.operator = operator;
        this.loadUniqueId = loadUniqueId;
        this.storageUniqueId = storageUniqueId;
        this.arguments = arguments;
    }

    public TaskLog(String taskId, Integer siteId, String vehicleCode, String vehicleModel, String vehicleType, LogType logType, String logId,
                   String logName, String description, LogLevel logLevel, String operator, List<Object> arguments) {
        this.taskId = taskId;
        this.siteId = siteId;
        this.vehicleCode = vehicleCode;
        this.vehicleModel = vehicleModel;
        this.vehicleType = vehicleType;
        this.logType = logType;
        this.logId = logId;
        this.logName = logName;
        this.description = description;
        this.logLevel = logLevel;
        this.operator = operator;
        this.loadUniqueId = loadUniqueId;
        if(arguments != null){
            this.arguments = arguments.toArray();
        }
    }

}

