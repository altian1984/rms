package com.dao.scene.custom.entity;

import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.load.LoadSpecification;
import com.dao.resource.entity.AppointResource;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.util.List;
import java.util.Map;

@Data
public class CustomAction {

    //节点id-前端用
    private String id;

    //code 唯一
    private String code;

    //名称
    private String name;

    private String label;

    //描述
    private String decs;

    //自定义节点类别
    private CustomType customType = CustomType.ACTION;

    //路径code
    private Map<String,String> pathCode;

    //电梯
    private List<AppointResource> elevators;

    //逻辑区联通点
    private List<AppointResource> logicConnects;

    //可自动切换路线
    private Boolean canReCalculatePath = true;

    //资源信息
    private TargetAction targetAction;

    //检查条件，如果满足条件就执行该节点
    private List<CustomCheckParam> checkParams;

    //置换参数
    private Map<String,Object> replaceParams;

    //路径函数
    private List<VehicleAction> pathProgramming;

    //确定资源时机 BeginTaskStart,BeginStepTaskStart
    LockTime confirmResourceTime;
    //释放资源时机 key-TARGET,STORE,LOAD
    Map<String,LockTime> releaseResourceTime;

    //锁时机 key-TARGET,STORE,LOAD；value-NO,Lock,WithResourceTime(同确认资源时机一起)
    Map<String,LockTime> lockTimes;

    //锁储位时可能需要
    private String loadModelCode;

    //是否跳过该步骤
    private Boolean skip = false;

    //自定义代码段
    private String programCode;

    private Boolean splitExecute = true;

    private long trafficPriority = 5;

    private ActionExecuteType actionExecuteType = ActionExecuteType.SPLIT;

    /**
     * 附加字段
     */
    private Map<String,Object> additional;

    /**
     * 插件
     */
    private String item;
    //备注
    private String remark;

    //脚本
    private String parser;

    //当前节点是否可打断
    private CustomInterrupter canInterrupter = CustomInterrupter.Not;

    private String step;

    @Transient
    private String executeSequenceCode;

    @Transient
    private String stepExecuteSequence;

    @Transient
    private Integer executeStep;


    public String getActionName(){
        if(this.label != null){
            return this.label;
        }else{
            return this.name;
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

    public LockTime getResourceTime(Map<String,CustomExecuteSequence> customExecuteSequenceMap){
        if(customExecuteSequenceMap == null || !customExecuteSequenceMap.containsKey(executeSequenceCode)){
            if(confirmResourceTime == null){
                return LockTime.BeginTaskStart;
            }
            return confirmResourceTime;
        }else{
            CustomExecuteSequence customExecuteSequence = customExecuteSequenceMap.get(executeSequenceCode);
            if(customExecuteSequence.getConfirmResourceTime() == null){
                return LockTime.BeginTaskStart;
            }
            return customExecuteSequence.getConfirmResourceTime();
        }
    }

    public LockTime getResourceTime(){
        return confirmResourceTime;
    }
}
