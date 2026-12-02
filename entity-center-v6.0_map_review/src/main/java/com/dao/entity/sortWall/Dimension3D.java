package com.dao.entity.sortWall;

import lombok.Data;

/**
 * @author Mireille
 * @date 2025 09
 */
@Data
public class Dimension3D {
    int lengthX;
    int lengthY;
    int lengthZ;

    public Dimension3D(double slotWidth, int lengthY, double slotHeight) {
        this.lengthX = (int) slotWidth;
        this.lengthY = lengthY;
        this.lengthZ = (int) slotHeight;
    }
}
