package com.dao.scene.custom.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class CustomEdge {

    private Boolean animated;

    private String type;

    private Integer interactionWidth;

    private CustomStyle style;

    private String source;

    private String sourceHandle;

    private String target;

    private String targetHandle;

    private String markerEnd;

    private String label;

    private String id;

    //线段属性 condition/true or false break/true or false
    private Map<String,Object> data;

}
