package com.dao.task.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 任务-小车交互数据-详情
 *
 * @author wallen
 * @date 2023/11/2 15:24
 */
@Data
public class VehicleTaskInteractiveDetailData {
    /**
     * 交互类型:1适配器发给AGV，2AGV发给适配器
     */
    private Integer messageKind;
    /**
     * 消息类型：行走、旋转、充电等
     */
    private String messageType;
    /**
     * 交互数据
     */
    private Object interactiveData;
    /**
     * 交互内容(交互数据对应的可读的内容)
     */
    private String interactiveContent;
    /**
     * 记录时间
     */
    private LocalDateTime recordTime;
}
