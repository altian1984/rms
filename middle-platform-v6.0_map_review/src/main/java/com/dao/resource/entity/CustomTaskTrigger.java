package com.dao.resource.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.common.BaseEntity;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.dao.util.NullSafeConcurrentMap;

@Data
@Document(value = "DaoCustomTaskTrigger")
@NoArgsConstructor
@AllArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoCustomTaskTriggerIndexs", def = "{siteId : 1, updateTime : 1}")
        })
@Component("CustomTaskTrigger")
public class CustomTaskTrigger extends BaseEntity {
    @Id
    private String id;

    private Integer siteId;

    /**
     * 触发模式（task-触发任务模式，station-触发站点模式）
     */
    private CustomTaskTriggerType triggerType;

    /**
     * 站点code
     */
    private List<String> stationCodes;

    /**
     * 期望任务数
     */
    private Integer expectTaskCount = 0;
    /**
     * 触发器名称
     */
    private String name;

    /**
     * 描述
     */
    private String describe;

    /**
     * 触发对象
     */
    private List<String> codes;

    /**
     * 出发对象期望数
     */
    private Map<String,Integer> expectCodeCounts;

    /**
     * 支持变量
     */
    private String variable;

    /**
     * 时间间隔
     */
    private Double timeInterval;

    /**
     * 总下发次数
     */
    private Integer totalCount;

    /**
     * 结束时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 状态
     */
    private String status;

    /**
     * 基于事件触发
     */
    private List<String> basedOnEvents;


    /**
     * 触发任务的变量和值的选择
     * key-自定义任务code
     */
    private Map<String, List<VariableValue>> variableValues;


    private Map<String, ParamStruct> customParams;

    /**
     * 上次发送执行时间
     */
    private Long lastSendTime;

    /**
     * 以完成次数
     */
    private Integer finishedCount = 0;

    /**
     * 最多同时下发10次
     */
    private Integer limitCount = 10;

    /**
     * 操作者
     */
    private String operator;

    /**
     * 任务链路
     */
    private List<String> taskLink;

    /**
     * 操作时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime operateTime;

    /**
     * 结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime finishTime;

    /**
     * 倍速模拟当前轮次开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime simulatorStartTime;

    /**
     * 倍速模拟当前轮次结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime simulatorEndTime;

    /**
     * 倍速模拟当前轮次
     */
    private String roundTimes;

    /**
     * 倍速模拟当前轮次已经下发任务数
     */
    private Integer roundTaskCount = 0;

    private Integer finishedTasks = 0;

    private Integer sendTaskSize = 1;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        CustomTaskTrigger that = (CustomTaskTrigger) o;
        return Objects.equals(id, that.id) && Objects.equals(siteId, that.siteId) && Objects.equals(expectTaskCount, that.expectTaskCount) && Objects.equals(name, that.name) && Objects.equals(describe, that.describe) && Objects.equals(codes, that.codes) && Objects.equals(variable, that.variable) && Objects.equals(timeInterval, that.timeInterval) && Objects.equals(totalCount, that.totalCount) && Objects.equals(endTime, that.endTime) && Objects.equals(status, that.status) && Objects.equals(basedOnEvents, that.basedOnEvents) && Objects.equals(variableValues, that.variableValues) && Objects.equals(lastSendTime, that.lastSendTime) && Objects.equals(finishedCount, that.finishedCount) && Objects.equals(limitCount, that.limitCount) && Objects.equals(operator, that.operator) && Objects.equals(taskLink, that.taskLink) && Objects.equals(operateTime, that.operateTime) && Objects.equals(finishTime, that.finishTime) && Objects.equals(simulatorStartTime, that.simulatorStartTime) && Objects.equals(simulatorEndTime, that.simulatorEndTime) && Objects.equals(roundTimes, that.roundTimes) && Objects.equals(roundTaskCount, that.roundTaskCount);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), id, siteId, expectTaskCount, name, describe, codes, variable, timeInterval, totalCount, endTime, status, basedOnEvents, variableValues, lastSendTime, finishedCount, limitCount, operator, taskLink, operateTime, finishTime, simulatorStartTime, simulatorEndTime, roundTimes, roundTaskCount);
    }
}
