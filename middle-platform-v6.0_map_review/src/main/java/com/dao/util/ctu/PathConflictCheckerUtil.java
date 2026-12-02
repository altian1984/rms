package com.dao.util.ctu;

import com.dao.collision3.model.Box3;
import com.dao.collision3.util.LockUtils;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.Position;
import com.dao.util.Util;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;


/**
 *
 * 路径冲突比较工具
 * @author Jie.Tan
 * @date 2025/7/11 17:11
 */
public class PathConflictCheckerUtil {

    // 冲突成本 - 有碰到
    private int conflictCostDefault = 10;
    // 冲突成本 - 明确是方向冲突
    private int conflictCostOpposite = 1000;
    // 冲突成本 - 明确是方向一致
    private int conflictCostSame = 5;

    /**
     * 比较两个任务路径是否有冲突
     * @param taskPathTimeModelA
     * @param taskPathTimeModelB
     * @return
     */
    public PathConflictCheckResult getConflictCost(TaskPathTimeModel taskPathTimeModelA, TaskPathTimeModel taskPathTimeModelB) {

        int conflictCost = 0;
        List<String> conflictDetailsList = new ArrayList<>();
        PathConflictCheckResult pathConflictCheckResult = new PathConflictCheckResult();

        Dimension dimensionA = taskPathTimeModelA.getDimension();
        Dimension dimensionB = taskPathTimeModelB.getDimension();
        int totalTimeA = taskPathTimeModelA.getTotalTime();
        int totalTimeB = taskPathTimeModelB.getTotalTime();

        // 遍历时间
        for (int t = 0; t < totalTimeA && t < totalTimeB ; t++) {
            NodeTimeModel nodeTimeModelA = taskPathTimeModelA.getNodeTimeModelByTime(t);
            NodeTimeModel nodeTimeModelB = taskPathTimeModelB.getNodeTimeModelByTime(t);

            if (nodeTimeModelA == null || nodeTimeModelB == null) {
                continue;
            }

            Box3 box3A = getBox3(nodeTimeModelA.getPosition(), dimensionA, nodeTimeModelA.getAngle());
            Box3 box3B = getBox3(nodeTimeModelB.getPosition(), dimensionB, nodeTimeModelB.getAngle());

            boolean intersect = LockUtils.isShapeIntersect(box3A, box3B);
            if (intersect) {
                // 在这个时刻，两个车有碰撞
                conflictCost += this.conflictCostDefault;
                String detail = "在时刻" + t + "，两个车有碰撞。";

                // 再看两车是否经过同一个点
                if (StringUtils.equals(nodeTimeModelA.getNodeId(), nodeTimeModelB.getNodeId())) {
                    // 经过同一个点的时候，可能是 相同、相对、相交。
                    // 相同判断：当后一个点都相同
                    if (StringUtils.equals(nodeTimeModelA.getNextNodeId(), nodeTimeModelB.getNextNodeId())) {
                        detail = detail + "两车下个点一致";
                        conflictCost += this.conflictCostSame;
                    }

                    // 相对判断: 一个车的 下个点是另一个车上个点
                    else if (StringUtils.equals(nodeTimeModelA.getNextNodeId(), nodeTimeModelB.getPreNodeId()) ||
                            StringUtils.equals(nodeTimeModelB.getNextNodeId(), nodeTimeModelA.getPreNodeId())
                    ) {
                        detail = detail + "两车相对而开";
                        conflictCost += this.conflictCostOpposite;
                    }

                    // 相交判断：前后点位无联系
                    else {
                        detail = detail + "两车相交";
                        conflictCost += this.conflictCostDefault;
                    }
                }
                conflictDetailsList.add(detail);
            }

            if (nodeTimeModelA.getPreNodeId() != null && nodeTimeModelB.getPreNodeId() != null) {
                if (StringUtils.equals(nodeTimeModelA.getPreNodeId(), nodeTimeModelB.getNodeId()) &&
                        StringUtils.equals(nodeTimeModelB.getPreNodeId(), nodeTimeModelA.getNodeId())) {
                    // 在这个时刻，两个车是相对开的
                    conflictCost += this.conflictCostOpposite;
                    String A = nodeTimeModelA.getPreNodeId() + "->" + nodeTimeModelA.getNodeId();
                    String B = nodeTimeModelB.getPreNodeId() + "->" + nodeTimeModelB.getNodeId();
                    conflictDetailsList.add("在时刻" + t + "，两个车相对行驶。路径分别为:" + A + ";" +  B );
                }
            }

        }

        if (conflictCost > 0) {
            pathConflictCheckResult.setConflict(true);
        }
        pathConflictCheckResult.setConflictCost(conflictCost);
        pathConflictCheckResult.setConflictDetails(conflictDetailsList);

        return pathConflictCheckResult;
    }

    @NotNull
    private static Box3 getBox3(Position position, Dimension dimensionA, int angle) {
        RotatedRectangle rotatedRectangleA = new RotatedRectangle(position.getX(), position.getY(),
                dimensionA.getFront(), dimensionA.getRear(), dimensionA.getLeft(), dimensionA.getRight(), angle);
        RotatedRectangle.Point[] pointsA = rotatedRectangleA.calculateVertices();
        double[] x = new double[pointsA.length];
        double[] y = new double[pointsA.length];
        for (int i = 0; i < pointsA.length; i++) {
            x[i] = pointsA[i].x;
            y[i] = pointsA[i].y;
        }
        return new Box3(x, y);
    }

    public int getConflictCostDefault() {
        return conflictCostDefault;
    }

    public void setConflictCostDefault(int conflictCostDefault) {
        this.conflictCostDefault = conflictCostDefault;
    }

    public int getConflictCostOpposite() {
        return conflictCostOpposite;
    }

    public void setConflictCostOpposite(int conflictCostOpposite) {
        this.conflictCostOpposite = conflictCostOpposite;
    }

    public int getConflictCostSame() {
        return conflictCostSame;
    }

    public void setConflictCostSame(int conflictCostSame) {
        this.conflictCostSame = conflictCostSame;
    }


    public static void main(String[] args) {
        // 测试方法

        // 1. new 一个工具对象，可以修改 相同、相对、相交的成本
        PathConflictCheckerUtil pathConflictCheckerUtil = new PathConflictCheckerUtil();

        // 2. 初始化两个车的任务
        // 2.1 初始化A车任务
        Dimension dimension = new Dimension(600, 600, 400, 400, 700, 1500); //车辆几何模型
        List<NodeTimeModel> nodeTimeModelListA = new ArrayList<>(); //节点时间模型
        for (int i = 1; i < 10; i++) {
            String nodeId = i + "";
            Position position = new Position(1250 * i, 0);
            NodeTimeModel nodeTimeModel = new NodeTimeModel(nodeId, i-1, position, 0,0);
            nodeTimeModelListA.add(nodeTimeModel);
        }
        TaskPathTimeModel taskPathTimeModelA = new TaskPathTimeModel("taskA", dimension, nodeTimeModelListA);

        // 2.2 初始化B车任务
        List<NodeTimeModel> nodeTimeModelListB = new ArrayList<>();
        for (int i = 1; i < 10; i++) {
            String nodeId = (10 - i) + "";
            Position position = new Position(1250 * (10 - i), 0);
            NodeTimeModel nodeTimeModel = new NodeTimeModel(nodeId, i-1, position, 0,0);
            nodeTimeModelListB.add(nodeTimeModel);
        }
        TaskPathTimeModel taskPathTimeModelB = new TaskPathTimeModel("taskB", dimension, nodeTimeModelListB);

        // 3.进行比较
        PathConflictCheckResult pathConflictCheckResult = pathConflictCheckerUtil.getConflictCost(taskPathTimeModelA, taskPathTimeModelB);
        System.out.println(Util.GSON.toJson(pathConflictCheckResult));
    }

}
