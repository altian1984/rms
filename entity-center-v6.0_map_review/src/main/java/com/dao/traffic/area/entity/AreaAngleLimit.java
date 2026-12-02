package com.dao.traffic.area.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AreaAngleLimit {

    //自定义或单向
    private String type;

    //进入区域的角度
    private Integer inAngle;

    //进入区域角度偏差+-
    private Integer inAngleOffset;

    //离开区域的角度
    private Integer outAngle;

    //离开区域角度偏差+-
    private Integer outAngleOffset;
}
