package com.dao.entity.lock;

import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.geometry.Dimension;
import com.dao.util.AABB;
import com.dao.util.GraphUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2024/11/12 19:33
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class TFCell extends Shape {

    private Point[] nodes; // 顶点坐标
    private String uniqueId; //唯一ID
    private String nodeId; // 路径节点ID;
    private String edgeId; // 路径线ID
    private String taskId; // 任务ID
    private String vehicleId; // 小车ID
    private int sequenceId = 0; // 序号
    private Integer startSequenceId = null; // 开始序号

    private boolean isCircle; // ture-是圆形
    private Point center; // 圆心
    private double radius; // 半径
    boolean isLarge = false; // 是否是大型锁格
    private boolean isAABB; //判断是否符合AABB规则
    private AABB aabb;
    private boolean locked = true;

    private Map<String, String> others = new HashMap<>();

    public final static int largeDistance = 2_500;

    public Point getOneNode() {
        if (oneNode == null) {
            if (this.isCircle) {
                this.oneNode = center;
            } else {
                this.oneNode = this.nodes[0];
            }
        }
        return oneNode;
    }

    private Point oneNode;
    private Integer angle;
    private Dimension dimension;

    public TFCell(Point[] nodes) {
        assert nodes.length != 0;
        this.nodes = nodes;
        this.isLarge = checkLarge(nodes);
        this.isAABB = checkIsAABB(nodes);
        this.oneNode = this.nodes[0];
        this.angle = 0;
        if (this.isAABB) {
            this.aabb = new AABB(this.nodes);
        }
    }

    public TFCell(Point[] nodes,Integer angle) {
        assert nodes.length != 0;
        this.nodes = nodes;
        this.isLarge = checkLarge(nodes);
        this.isAABB = checkIsAABB(nodes);
        this.oneNode = this.nodes[0];
        this.angle = angle;
        if (this.isAABB) {
            this.aabb = new AABB(this.nodes);
        }
    }

    public TFCell(Point center, double radius) {
        assert center != null;
        this.center = center;
        this.radius = radius;
        this.isCircle = true;
        if (radius > largeDistance) {
            this.isLarge = true;
        }
        this.oneNode = center;
    }

    @Override
    public Point getNode(int i, Point Axis) {
        if (isCircle) {
            if(i==0) {
                return new Point(center.x + (-Axis.normal().y * radius),  center.y + (Axis.normal().x * radius));
            } else {
                return new Point(center.x + (Axis.normal().y * radius),  center.y + (-Axis.normal().x * radius));
            }
        } else {
            return nodes[i];
        }
    }

    @Override
    public Point[] getAxes() {
        if (isCircle) {
            return new Point[]{};
        } else {
            Point[] axes = new Point[nodes.length];
            for(int i = 0; i < nodes.length; i++) {
                Point vector = new Point(nodes[i].x - nodes[i+1==nodes.length ? 0:i+1].x,
                        nodes[i].y - nodes[i+1==nodes.length ? 0:i+1].y);
                axes[i] = vector.normal().normalize();
            }
            return axes;
        }
    }

    @Override
    public int getNumOfNodes() {
        if (isCircle) {
            return 2;
        } else {
            return nodes.length;
        }
    }

    private static double calculateDistance(Point p1, Point p2) {
        double dx = p2.x - p1.x;
        double dy = p2.y - p1.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private static boolean checkLarge(Point[] nodes) {
        double maxDistance = 0;
        for (int i = 0; i < nodes.length - 1; i++) {
            for (int j = i + 1; j < nodes.length; j++) {
                double distance = calculateDistance(nodes[i], nodes[j]);
                maxDistance = Math.max(maxDistance, distance);
            }
        }
        return maxDistance > largeDistance * 1.6;
    }

    private static boolean checkIsAABB(Point[] nodes) {
        if (nodes.length != 4) {
            return false;
        }
        return GraphUtil.isHorizontalRectangle(nodes);
    }

    public TFCell updateOrderNodeArriveLock(TFCell tfCell, OrderNode orderNode) {

        return tfCell;
    }

}
