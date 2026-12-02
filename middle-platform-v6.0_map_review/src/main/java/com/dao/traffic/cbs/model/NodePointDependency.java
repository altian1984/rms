package com.dao.traffic.cbs.model;

import com.dao.mapc.arithmetic.NodePoint;

/**
 * @author Mireille
 * @date 2025 08
 */
public class NodePointDependency {

    private NodePoint nodePoint;
    private String dependentAgentId;
    private NodePoint dependentNodePoint;

    public NodePointDependency(NodePoint nodePoint, String dependentAgentId, NodePoint dependentNodePoint) {
        this.nodePoint = nodePoint;
        this.dependentAgentId = dependentAgentId;
        this.dependentNodePoint = dependentNodePoint;
    }

    public NodePoint getNodePoint() {
        return nodePoint;
    }

    public void setNodePoint(NodePoint nodePoint) {
        this.nodePoint = nodePoint;
    }

    public String getDependentAgentId() {
        return dependentAgentId;
    }

    public void setDependentAgentId(String dependentAgentId) {
        this.dependentAgentId = dependentAgentId;
    }

    public NodePoint getDependentNodePoint() {
        return dependentNodePoint;
    }

    public void setDependentNodePoint(NodePoint dependentNodePoint) {
        this.dependentNodePoint = dependentNodePoint;
    }
}
