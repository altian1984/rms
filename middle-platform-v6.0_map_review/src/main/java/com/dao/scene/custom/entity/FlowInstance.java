package com.dao.scene.custom.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class FlowInstance {

    private List<CustomNode> nodes;

    private List<CustomEdge> edges;

    //private List<CustomViewPort> viewport;
}
