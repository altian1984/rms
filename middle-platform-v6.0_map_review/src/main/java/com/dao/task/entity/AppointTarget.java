package com.dao.task.entity;


import com.dao.entity.action.ParamType;
import lombok.Data;

@Data
public class AppointTarget {

    //路径code
    private String code;

    //路径index
    private Integer step;

    //资源target
    private String target;



    //到达方向,有货物则是货物方向/没有则是小车方向
    private Integer targetAngle;

    //资源类别
    private ParamType type;

    //是否统计了
    private Boolean countFlag = false;

}
