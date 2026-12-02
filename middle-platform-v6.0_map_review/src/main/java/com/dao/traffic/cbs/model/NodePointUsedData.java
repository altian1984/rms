package com.dao.traffic.cbs.model;

import com.dao.mapc.arithmetic.NodePoint;

/**
 * @author Mireille
 * @date 2025 08
 */
public class NodePointUsedData {

    private String agentId;
    private NodePoint nodePoint;

    public NodePointUsedData(String agentId, NodePoint nodePoint) {
        this.agentId = agentId;
        this.nodePoint = nodePoint;
    }

    public NodePointUsedData() {
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public NodePoint getNodePoint() {
        return nodePoint;
    }

    public void setNodePoint(NodePoint nodePoint) {
        this.nodePoint = nodePoint;
    }
}
