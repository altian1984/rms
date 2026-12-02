package com.dao.scene.custom.entity;


import com.dao.resource.entity.AppointResource;
import lombok.Data;

@Data
public class CustomStart {

    //code 唯一
    private String code;

    //自定义节点类别
    private CustomType customType = CustomType.START;

    //是否需要锁目标点/组
    //private Boolean needLockTarget = true;

    //是否需要锁存储点/组
    //private Boolean needLockStore = true;

    /**
     * 当前执行任务的指定vehicle资源 小车/小车组/无
     */
    private AppointResource vehicle;

    /**
     * 自定义任务约束
     */
    private CustomLimit customLimit;

    //行车速度
    private Integer speed = 4;

    //路径code
    private String pathCode;

    //是否重算
    private Boolean canReCalculatePath = true;

    /**
     * 是否使用无组小车
     */
    private Boolean useNoGroupVehicle = false;

    //通过载具反向查找
    private Boolean findVehicleByLoad = true;

    //是否跳过该步骤
    private Boolean skip = false;
}
