package com.dao.mapc.arithmetic;

import com.dao.matrixMap.entity.Relation;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author Jie.Tan
 * @date 2025/3/11 16:01
 */
@Data
public class NodePoint{

    private String nodeId;
    private int x;
    private int y;
    private int time;
    private Relation preRelation;

    public NodePoint() {
        super();
    }

    public NodePoint(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public NodePoint(String nodeId, int time) {
        this.nodeId = nodeId;
        this.time = time;
    }

    public NodePoint(int x, int y, String nodeId, int time) {
        this.x = x;
        this.y = y;
        this.nodeId = nodeId;
        this.time = time;
    }

    @Override
    public String toString() {
        return "NodePoint{" +
                "nodeId='" + nodeId + '\'' +
                ", x=" + x +
                ", y=" + y +
                ", time=" + time +
                ", preRelation=" + (preRelation==null ? "null" : preRelation.getRelationId()) +
                '}';
    }
}
