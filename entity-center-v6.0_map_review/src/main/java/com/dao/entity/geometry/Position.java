package com.dao.entity.geometry;

import com.dao.dto.base.vda5050.NodePosition;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 空间坐标
 * @author Jie.Tan
 * @date 2022/3/11 4:03 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Position {

    private int x;
    private int y;
    private int z;
    private float nX;
    private float nY;

    public static final Position ZERO = new Position(0, 0, 0);

    /**
     * 简单的平面场景，所有的z都可以是0
     * @param x
     * @param y
     */
    public Position(int x, int y) {
        this.x = x;
        this.y = y;
        this.z = 0;
    }

    public Position(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Position(int x, int y, float nX, float nY) {
        this.x = x;
        this.y = y;
        this.nX = nX;
        this.nY = nY;
        this.z = 0;
    }

    public Position(NodePosition nodePosition) {
        this.x = nodePosition.getX().intValue();
        this.y = nodePosition.getY().intValue();
        this.nX = nodePosition.getNX();
        this.nY = nodePosition.getNY();
        this.z = 0;
    }

}
