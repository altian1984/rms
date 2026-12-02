package com.dao.task.dto;

import com.dao.entity.action.ActionType;
import com.dao.util.Constant;
import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 小车任务交互数据
 *
 * @author wallen
 * @date 2023/11/2 15:54
 */
@Data
public class VehicleTaskInteractiveDataDTO {
    /**
     * 小车id
     */
    @NotNull
    private String vehicleCode;
    @NotNull
    private Integer siteId;
    /**
     * 小车类型
     */
    @NotNull
    private String vehicleType;
    /**
     * 当前任务orderId
     */
    @NotNull
    private String orderId;
    /**
     * 交互类型:1适配器发给AGV，2AGV发给适配器
     */
    @Min(1)
    @Max(2)
    @NotNull
    private Integer messageKind;
    /**
     * 消息类型：行走、旋转、充电等
     * {@link ActionType}
     */
    @NotNull
    private String messageType;
    /**
     * 交互内容
     */
    @NotNull
    private Object interactiveData;
    /**
     * 交互内容(交互数据对应的可读的内容)
     */
    @NotNull
    private String interactiveContent;
    /**
     * 记录时间
     */
    @NotNull
    private LocalDateTime recordTime;

    public VehicleTaskInteractiveDataDTO() {
    }

    public VehicleTaskInteractiveDataDTO(String vehicleCode, Integer siteId, String vehicleType, String orderId,
                                         Integer messageKind, String messageType, Object interactiveData,
                                         String interactiveContent, LocalDateTime recordTime) {
        this.vehicleCode = vehicleCode;
        this.siteId = siteId;
        this.vehicleType = vehicleType;
        this.orderId = orderId;
        this.messageKind = messageKind;
        this.messageType = messageType;
        this.interactiveData = interactiveData;
        this.interactiveContent = interactiveContent;
        this.recordTime = recordTime;
    }

    /**
     * 拼接内存中map的key
     *
     * @return
     */
    public String getMapKey() {
        return this.getSiteId() + Constant.HYPHEN + this.getVehicleType() + Constant.HYPHEN + this.getVehicleCode();
    }
}
