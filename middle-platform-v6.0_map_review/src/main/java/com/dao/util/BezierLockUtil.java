package com.dao.util;

import com.dao.common.BasicConstant;
import com.dao.dto.base.vda5050.NodePosition;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.lock.Point;
import com.dao.entity.lock.TFCell;
import com.dao.matrixMap.entity.Relation;
import com.dao.traffic.PathActionTask;
import org.springframework.util.CollectionUtils;

import java.awt.geom.Point2D;
import java.util.*;
import java.util.List;

/**
 * @author Jie.Tan
 * @date 2023/3/14 2:52 PM
 */
public class BezierLockUtil {

    public static final String SPLIT_POINTS_OF_BEZIER_RELATION = "SplitPoints";
    public static final String SPLIT_SIZE_OF_BEZIER_RELATION = "SplitSize";
    public static final String ORDER_NODE_LOCK = "OrderNodeLock";
    public static final String ORDER_EDGE_LOCK = "OrderEdgeLeaveLock";

    /**
     * 获取在Bezier上的小车锁格切分的点位和方向列表
     *
     * @param pathActionTask PathActionTask
     * @param relation Relation
     * @param startOrderNode 小车模型
     * @param endOrderNode 小车模型
     * @param count Bezier需要切分的点位数量
     *
     * @return 获取Bezier线上的小车锁格点位列表
     */
    public static Relation getSplitPointsOfBezierRelation(PathActionTask pathActionTask, Relation relation, OrderNode startOrderNode, OrderNode endOrderNode, int count) {

        if (BasicConstant.LINE_TYPE_BEZIER.equalsIgnoreCase(relation.getType()) && null != relation.getControlPoints()) {
            LinkedList<Point2D> controlPoints = new LinkedList<>();
            for (Map<String,Integer> point : relation.getControlPoints()) {
                if (null != point && null != point.get("x") && null != point.get("y")) {
                    Point2D point2D = new Point2D.Float(Float.valueOf(point.get("x")), Float.valueOf(point.get("y")));
                    controlPoints.add(point2D);
                }
            }
            if (CollectionUtils.isEmpty(controlPoints)) {
                return relation;
            } else {
                Point2D startPoint2D = new Point2D.Float(Float.valueOf(startOrderNode.getNodePosition().getX()), Float.valueOf(startOrderNode.getNodePosition().getY()));
                controlPoints.addFirst(startPoint2D);
                Point2D endPoint2D = new Point2D.Float(Float.valueOf(endOrderNode.getNodePosition().getX()), Float.valueOf(endOrderNode.getNodePosition().getY()));
                controlPoints.addLast(endPoint2D);
            }
            if (null != relation.getAdditional() && relation.getAdditional().containsKey(SPLIT_SIZE_OF_BEZIER_RELATION)) {
                int size = 0;
                try {
                    size = (int) relation.getAdditional().get(SPLIT_SIZE_OF_BEZIER_RELATION);
                } catch (Exception e) {
                    size = 0;
                }
                if (size > 0) {
                    count = size;
                }
            }

            NodePosition nodePosition = startOrderNode.getNodePosition();
            Point anchor = new Point(nodePosition.getX(), nodePosition.getY());

            Dimension dimension = startOrderNode.getLeaveLock();
            if(dimension == null){
                return relation;
            }
            // 生成路径点位
            List<TFCell> tfCellList = new ArrayList<>();
            if (count < 1) {
                count = 10;
            }
            for (int i = 0; i <= count; i++) {
                float t = (float) (i / (float) count);
                Point2D pos = BeUtil.getPosByT(controlPoints, t);
                double angle = BeUtil.getTangentAngle2(controlPoints, t);

                Point targetAnchor = new Point(pos.getX(), pos.getY());

                Point[] splitPoint = getRotatedRectangleCorners(anchor, targetAnchor, angle, LockCellUtil.buildPoints((int)pos.getX(),(int)pos.getY(),dimension,(int)angle).getNodes());
                TFCell tfCell = new TFCell(splitPoint, (int) angle);

                tfCell.setTaskId(pathActionTask.getTaskId());
                tfCell.setVehicleId(pathActionTask.getVehicleUniqueId());
//                tfCell.setNodeId(startOrderNode.getNodeId());
                tfCell.setEdgeId(relation.getRelationId());
                tfCell.setUniqueId(relation.getRelationId() + Constant.HYPHEN + i);
                int sequenceId = startOrderNode.getSequenceId();
                tfCell.setSequenceId(sequenceId);
                if (i == count) {
                    tfCell.getOthers().put(ORDER_NODE_LOCK, ORDER_NODE_LOCK);
                }
                tfCellList.add(tfCell);
            }

            Map<String, Object> additional = relation.getAdditional();
            if (null == additional) {
                additional = new HashMap<>();
            }
            additional.put(SPLIT_POINTS_OF_BEZIER_RELATION, tfCellList);
            relation.setAdditional(additional);
        }

        return relation;
    }

    // 计算矩形四个顶点坐标，围绕指定锚点旋转
    public static Point[] getRotatedRectangleCorners(Point anchor, Point targetAnchor, double angle, Point[] points) {
        // points 矩形四个顶点相对于矩形左上角的坐标（假设锚点为矩形左上角）

        // 计算锚点平移量
        int dx = targetAnchor.getX() - anchor.getX();
        int dy = targetAnchor.getY() - anchor.getY();

        // 新的矩形四个顶点坐标
        Point[] rotatedCorners = new Point[points.length];
        // 对矩形的每个顶点进行旋转
        for (int i = 0; i < points.length; i++) {
            Point p = points[i];
            // 1. 将锚点平移到原点
            int x = p.getX() + dx;
            int y = p.getY() + dy;

            // 2. 旋转矩形的每个角，使用旋转公式
            int rotatedX = (int) ((x - targetAnchor.x) * Math.cos(angle) - (y - targetAnchor.y) * Math.sin(angle));
            int rotatedY = (int) ((x - targetAnchor.x) * Math.sin(angle) + (y - targetAnchor.y) * Math.cos(angle));

            // 3. 将旋转后的坐标平移回原锚点位置
            rotatedCorners[i] = new Point(rotatedX + targetAnchor.x, rotatedY + targetAnchor.y);
//            rotatedCorners[i] = new Point( x, y);
        }

        return rotatedCorners;
    }
}
