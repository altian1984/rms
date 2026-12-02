package com.dao.matrixMap.entity.logic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Label implements Serializable {

    private static final long serialVersionUID = 1L;

    private String text;

    private Integer x;

    private Integer y;

    private Integer width;

    private Integer height;

    private String code;

    private String color;
    //前端说不要了
//    private String layout;
    private String fontSize;

    /**
     * 前段要
     */
    private Double rotation;
}
