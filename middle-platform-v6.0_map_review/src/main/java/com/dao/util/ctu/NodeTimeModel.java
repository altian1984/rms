package com.dao.util.ctu;

import com.dao.entity.geometry.Position;

import javax.validation.constraints.NotNull;

/**
 * @author Jie.Tan
 * @date 2025/7/11 16:43
 */
public class NodeTimeModel {

    private String nodeId; // 节点id
    private Integer sequence; // 节点序列
    private Position position; // 位置
    private int angle; // 角度
    private int stayTime; // 停留时间

    private int arriveTime; // 到达时间
    private int leaveTime; // 离开时间
    private String preNodeId; // 前一个节点id
    private String nextNodeId; // 后一个节点id

    public NodeTimeModel() {

    }

    public NodeTimeModel(@NotNull String nodeId, @NotNull Integer sequence,@NotNull Position position, int angle, int stayTime) {
        this.nodeId = nodeId;
        this.sequence = sequence;
        this.position = position;
        this.angle = angle;
        this.stayTime = stayTime;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public int getAngle() {
        return angle;
    }

    public void setAngle(int angle) {
        this.angle = angle;
    }

    public int getStayTime() {
        return stayTime;
    }

    public void setStayTime(int stayTime) {
        this.stayTime = stayTime;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public Integer getSequence() {
        return sequence;
    }

    public void setSequence(Integer sequence) {
        this.sequence = sequence;
    }

    public int getArriveTime() {
        return arriveTime;
    }

    public void setArriveTime(int arriveTime) {
        this.arriveTime = arriveTime;
    }

    public int getLeaveTime() {
        return leaveTime;
    }

    public void setLeaveTime(int leaveTime) {
        this.leaveTime = leaveTime;
    }

    public String getPreNodeId() {
        return preNodeId;
    }

    public void setPreNodeId(String preNodeId) {
        this.preNodeId = preNodeId;
    }

    public String getNextNodeId() {
        return nextNodeId;
    }

    public void setNextNodeId(String nextNodeId) {
        this.nextNodeId = nextNodeId;
    }
}
