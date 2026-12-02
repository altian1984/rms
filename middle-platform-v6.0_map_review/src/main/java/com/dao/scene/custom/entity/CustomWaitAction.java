package com.dao.scene.custom.entity;

import com.dao.resource.entity.AppointResource;
import com.dao.task.entity.VehicleWaitTask;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.util.List;
import java.util.Map;

@Data
public class CustomWaitAction {

    //节点id-前端用
    private String id;

    //code 唯一
    private String code;

    private String name;

    private String label;

    private String desc;

    private Map<String,AppointResource> waitTaskCell;

    //自定义节点类别
    private CustomType customType = CustomType.WAIT;

    //是否跳过该步骤
    private Boolean skip = false;

    //等待任务
    private VehicleWaitTask vehicleWaitTask;

    //置换参数
    private Map<String,Object> replaceParams;

    //前置检测
    private List<CustomCheckParam> checkParams;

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

    private String step;

    private long trafficPriority = 5;

    private CustomInterrupter canInterrupter = CustomInterrupter.Interrupter;

    @Transient
    private String executeSequenceCode;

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
}
