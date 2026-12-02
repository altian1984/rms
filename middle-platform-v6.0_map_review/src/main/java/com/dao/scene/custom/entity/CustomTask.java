package com.dao.scene.custom.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "DaoCustomTask")
@Data
@CompoundIndexes(
        {
                @CompoundIndex(name = "customIndexs", def = "{siteId : 1, updateTime : 1 , workStationStopCellId : 1}"),
                @CompoundIndex(name = "customCodeIndex", def = "{siteId : 1, code : 1}")
        })
@Component("CustomTask")
public class CustomTask implements Comparable<CustomTask>{
    @Id
    private String id;

    private String code;

    private String name;

    private String label;

    /**
     * 区域Id
     */
    private Integer siteId;

    /**
     * 全局变量
     */
    private List<CustomGlobalParam> customGlobalParam;

    /**
     * 自定义任务起始
     */
    private CustomStart customStart;

    /**
     * 任务类型
     */
    private String vehicleTaskType;

    /**
     * 自定义路径任务
     */
    private Map<String, CustomAction> customActions;

    /**
     * 前置任务
     */
    private Map<String, CustomAction> customPreActions;

    /**
     * 待命子任务
     */
    private Map<String, CustomWaitAction> customWaits;

    /**
     * 任务执行顺序
     */
    private Map<String, CustomExecuteSequence> customExecuteSequenceMap;

    /**
     * 自定义任务结束
     */
    private CustomEnd customEnd;

    /**
     * 自定义任务步骤顺序
     */
    private List<String> codes;

    /**
     * 自定义任务路径code顺序集合
     */
    @Transient
    private List<String> actionCodes;

    /**
     * 自定义任务实际指定资源pod/cell
     */
    @Transient
    private Map<String, List<String>> actualTarget = new HashMap<>();

    /**
     * 优先级
     */
    private Integer priority;

    /**
     * 任务描述
     */
    private String desc;

    private Object sample;

    private boolean immediately = false;

    private boolean readOnly = false;

    /**
     * 货架状态
     */
    private Map<String, CustomPodStatus> customPodStatus;

    /**
     * 创建用户名
     */
    private String createdByUser = UserThreadLocalManager.getUserName();

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "latentVehicleCustomTaskCreateTime", direction = IndexDirection.DESCENDING)
    private LocalDateTime createTime = LocalDateTime.now();

    /**
     * 更新时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "latentVehicleCustomTaskUpdateTime", direction = IndexDirection.DESCENDING)
    private LocalDateTime updateTime;
    /**
     * 修改用户名
     */
    private String updatedByUser;

    /**
     * 操作用户
     */
    private String operator;

    private FlowInstance flowInstance;

    public void initActionCodes(){
        if(CollectionUtils.isEmpty(this.actionCodes)){
            this.actionCodes = new ArrayList<>();
            for(String actionCode : codes){
                if(customActions.containsKey(actionCode) || (customWaits != null && customWaits.containsKey(actionCode))){
                    actionCodes.add(actionCode);
                }else if(customExecuteSequenceMap != null && customExecuteSequenceMap.containsKey(actionCode)){
                    CustomExecuteSequence customExecuteSequence = customExecuteSequenceMap.get(actionCode);
                    String executeSequenceCode = customExecuteSequence.getCode();
                    List<List<String>> sequenceCodes = customExecuteSequence.getSequenceCodes();
                    if(!CollectionUtils.isEmpty(sequenceCodes)){
                        int index = actionCodes.size();
                        for(int i = 0;i < sequenceCodes.size();i++){
                            List<String> sequenceActionCodes = sequenceCodes.get(i);
                            if(!CollectionUtils.isEmpty(sequenceActionCodes)){
                                for(String sequenceActionCode : sequenceActionCodes){
                                    CustomAction customAction = customActions.get(sequenceActionCode);
                                    if(customAction != null){
                                        customAction.setExecuteSequenceCode(executeSequenceCode);
                                        customAction.setStepExecuteSequence(String.valueOf(i));
                                        customAction.setExecuteStep(index);
                                        actionCodes.add(sequenceActionCode);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public int compareTo(CustomTask that) {
        if (that==null){
            return -1;
        }
        if (this.priority == null && that.priority == null) {
            return 0;
        }
        if (this.priority == null) {
            return 1;
        }
        if (that.priority == null) {
            return -1;
        }
        if (this.priority > that.priority) {
            return -1;
        } else if (this.priority.equals(that.priority)) {
            return this.createTime.compareTo(that.createTime);
        } else {
            return 1;
        }
    }

    public String getName(){
        if(this.name != null){
            return this.name;
        }else if(this.label != null){
            return this.label;
        }
        return null;
    }
}
