package com.dao.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Wallen
 * @date 2024/10/23 14:38
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PathRunCalculateDTO {
    /**
     * 行驶距离/m
     */
    private double runDistance;
    /**
     * 最终速度(m/s)
     */
    private double endSpeed;
    /**
     * 耗时/s
     */
    private double timeCost;
}
