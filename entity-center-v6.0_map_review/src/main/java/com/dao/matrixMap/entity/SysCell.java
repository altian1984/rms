package com.dao.matrixMap.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SysCell implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 地图显示点位
     */
    private String locationId;

    /**
     * 物理坐标x
     */
    private Integer x;

    /**
     * 物理坐标y
     */
    private Integer y;

    /**
     * 区域
     */
    private String areaCode;

    /**
     * key-mapId
     */
    private Map<String, Cell> cellMap = new ConcurrentHashMap<>();

    /**
     * 电梯code
     */
    private String elevatorCode;

    // 计算到中心的距离的平方
    public double calculateDistanceToCenter() {
//        int centerX = 8575;  // 中心的 x 坐标
//        int centerY = -13475;  // 中心的 y 坐标
        int centerX = 0;  // 中心的 x 坐标
        int centerY = 0;  // 中心的 y 坐标
        return Math.pow(x - centerX, 2) + Math.pow(y - centerY, 2);
    }

    // 计算到中心的距离的平方
    public double calculateDistanceToTai() {
//        int centerX = 8575;  // 中心的 x 坐标
//        int centerY = -13475;  // 中心的 y 坐标
        int centerX = 7350;  // 中心的 x 坐标
        int centerY = -11025;  // 中心的 y 坐标
        return Math.pow(x - centerX, 2) + Math.pow(y - centerY, 2);
    }
    // 计算到中心的距离的平方
    public double calculateDistanceToYe() {
//        int centerX = 8575;  // 中心的 x 坐标
//        int centerY = -13475;  // 中心的 y 坐标
        int centerX = 9800;  // 中心的 x 坐标
        int centerY = -12250;  // 中心的 y 坐标
        return Math.pow(x - centerX, 2) + Math.pow(y - centerY, 2);
    }
}
