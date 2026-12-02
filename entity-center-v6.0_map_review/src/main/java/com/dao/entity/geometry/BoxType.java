package com.dao.entity.geometry;

/**
 * @author Jie.Tan
 * @date 2022/3/14 8:33 PM
 */
public enum BoxType {
    Rectangle, //普通长方形，坐标点在中心。旋转时看作圆形，r^2=w^2+h^2
    Circle, // 圆形，坐标点在中心点
    GOTO_ROTATING, //将去旋转点，某一半认为是半圆
    CUSTOM_POLYGON, // 多边形
}