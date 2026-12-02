package com.dao.matrixMap.entity.logic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BackGround implements Serializable {

    private static final long serialVersionUID = 1L;

    //背景类型 image/wireframe
    private String type;

    //图片链接
    private String imageUrl;

    //图片是否固定宽高比列
    private Boolean isFixedRatio = false;

    //图片固定宽高比例
    private Float ratio;

    //线框颜色
    private String labelColor;

    //形状
    private String shape;

    //名称
    private String name;

    //点位
    private Integer cellId;

    //点位x坐标
    private Integer x;

    //点位y坐标
    private Integer y;

    //图形X轴长度
    private Float width;

    //图形Y轴长度
    private Float height;

    //图形角度
    private Float angle;

    //圆形半径
    private Float radius;

    //透明度
    private Float opacity;

    //框子大小
    private Float fontSize;

    //x偏差
    private Float xoffset;

    //y偏差
    private Float yoffset;
}
