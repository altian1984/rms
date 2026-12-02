package com.dao.task.entity;


import com.dao.entity.common.BaseEntity;
import com.dao.entity.action.ParamType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoTaskLimiter")
@CompoundIndexes(
        {
                @CompoundIndex(name = "taskLimiterIndexs", def = "{siteId : 1, updateTime : 1 , mapId : 1, type : 1}")
        })
@Component("TaskLimiter")
public class TaskLimiter extends BaseEntity {
    @Id
    private String id;
    private Integer siteId;
    private String name;
    /**
     * 描述
     */
    private String describe;
    /**
     * 限流类型 资源/资源组/任务
     */
    private String limitType;

    /**
     * code
     */
    private List<String> resourceCodes;

    /**
     *
     */
    private String resourceType;
    /**
     * 限制数量
     */
    private Integer limitNum;

    /**
     * 均衡数量
     */
    private Integer balanceNum;

    /**
     * 是否进入prepare
     */
    private Boolean canPrepare = true;

    /**
     * 限流时机
     */
    private TaskLimitTime taskLimitTime;

    /**
     * 禁用/启用
     */
    private Boolean disabled = false;

    /**
     * 内容总限流
     */
    private Boolean allLimit = true;

    /**
     * 是否开启均衡
     */
    private boolean isLimit = true;

    /**
     * 内容总均衡
     */
    private Boolean allBalance = true;

    /**
     * 是否开启均衡
     */
    private boolean isBalance = true;

    @Transient
    private List<String> currentUse;

    @Transient
    private String type;

    @Transient
    private String limitResource;

    /**
     * clone
     * @param taskLimiter
     */
    public static TaskLimiter cloneTaskLimit(TaskLimiter taskLimiter){
        TaskLimiter limiter = new TaskLimiter();
        limiter.setId(taskLimiter.getId());
        limiter.setSiteId(taskLimiter.getSiteId());
        limiter.setName(taskLimiter.getName());
        limiter.setDescribe(taskLimiter.getDescribe());
        limiter.setLimitType(taskLimiter.getLimitType());
        limiter.setResourceCodes(taskLimiter.getResourceCodes());
        limiter.setResourceType(taskLimiter.getResourceType());
        limiter.setLimitNum(taskLimiter.getLimitNum());
        limiter.setBalanceNum(taskLimiter.getBalanceNum());
        limiter.setCanPrepare(taskLimiter.getCanPrepare());
        limiter.setTaskLimitTime(taskLimiter.getTaskLimitTime());
        limiter.setDisabled(taskLimiter.getDisabled());
        limiter.setAllLimit(taskLimiter.getAllLimit());
        limiter.setLimit(taskLimiter.isLimit());
        limiter.setAllBalance(taskLimiter.getAllBalance());
        limiter.setBalance(taskLimiter.isBalance());
        return limiter;
    }
}
