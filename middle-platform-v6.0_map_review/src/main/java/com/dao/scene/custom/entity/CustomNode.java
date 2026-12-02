package com.dao.scene.custom.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class CustomNode {

    private Integer width;

    private Integer height;

    private String id;

    private String type;

    private CustomPosition position;

    private CustomData data;

    private CustomPosition positionAbsolute;

    private Boolean selected = false;

    private Boolean dragging;

}
