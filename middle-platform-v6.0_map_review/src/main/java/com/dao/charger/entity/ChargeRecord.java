package com.dao.charger.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * 用来记录每次小车充电的信息
 * Created by Theo Zhang on 2018/11/26.
 */
@Data
@Document(collection = "DaoChargeRecord")
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoChargeRecordBackUpIndexs", def = "{siteId : 1, updateTime : 1 }")
        })
public class ChargeRecord {
    @Id
    private String id;

    public void setTaskId(String taskId) {
        this.taskId = taskId;
        this.id = taskId;
    }

    /**
     * 充电任务的Id
     */
    private String taskId;

    /**
     * 小车Id
     */
    private String vehicleCode;

    /**
     * 区域Id
     */
    private Integer siteId;

    /**
     * 机器人类型
     */
    private String vehicleType;

    /**
     * 小车模版
     */
    private String vehicleModel;

    /**
     * 小车所属的RCS服务器的序号
     */
    private String clusterIndex;

    /**
     * 开始充电的时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startChargingTime;

    /**
     * 结束充电的时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime stopChargingTime;

    /**
     * 任务下发时的小车电量（单位：%）
     */
    private Float taskSendBattery;

    /**
     * 任务下发时的小车电压
     */
    private Float taskSendVoltage;

    /**
     * 开始充电时的电量（单位：%）
     */
    private Float startChargingBattery;

    /**
     * 开始充电时的电压
     */
    private Float startChargingVoltage;

    /**
     * 开始充电时的电池温度1
     */
    private Float startChargingBatteryTemperature;

    /**
     * 结束充电时的电量（单位：%）
     */
    private Float finishChargingBattery;

    /**
     * 结束充电时的电压
     */
    private Float finishChargingVoltage;

    /**
     * 结束充电时的电池温度1
     */
    private Float finishChargingBatteryTemperature;

    private Boolean isFullCharge = false;

    private Long lastFullChargeTime;

    /**
     * 充电策略的类型
     */
    private ChargingStrategyType chargingStrategyType;

    /**
     * 充电策略的类型（前段显示）
     */
    private String chargingStrategyTypeName;

    /**
     * 充电策略
     */
    private String chargingStrategyId;

    /**
     * 充电策略名称
     */
    private String chargingStrategyName;

    /**
     * 是否手动下发充电任务
     */
    private Boolean isManualCharge;

    /**
     *
     */
    private String finishReason;

    /**
     * 创建用户名
     */
    private String createdByUser = UserThreadLocalManager.getUserName();

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTime = LocalDateTime.now();

    /**
     * 修改用户名
     */
    private String updatedByUser;

    /**
     * 修改时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTime = LocalDateTime.now();
}
