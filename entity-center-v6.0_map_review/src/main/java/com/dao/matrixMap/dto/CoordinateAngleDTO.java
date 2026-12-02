package com.dao.matrixMap.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 坐标角度对象
 *
 * @author wallen
 * @date 2024/4/9 18:43
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CoordinateAngleDTO {
    private Double x;
    private Double y;
    private Double angle;
}
