package com.dao.matrixMap.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author：wangrifeng
 * @date: 2020/4/2
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Obstacle implements Serializable {

    private static final long serialVersionUID = 1L;

    private String type;

    private Integer radius;

    private Integer angle;

    private Integer x;

    private Integer y;

    private Integer width;

    private Integer height;

}
