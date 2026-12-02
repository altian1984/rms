package com.dao.entity.geometry;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 几何物理模型
 * @author Jie.Tan
 * @date 2022/3/15 10:32 AM
 */
@Data
@NoArgsConstructor
public class GeoModel {

    private Dimension dimension; // 尺寸
    private Position position; // 坐标
    private float angle;

    public GeoModel(Dimension dimension, Position position, float angle) {
        this.dimension = dimension;
        this.position = position;
        this.angle = angle;
    }
}
