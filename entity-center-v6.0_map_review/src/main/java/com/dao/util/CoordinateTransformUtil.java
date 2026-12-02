package com.dao.util;

import com.dao.common.BasicConstant;
import com.dao.dto.base.vda5050.NodePosition;
import com.dao.matrixMap.dto.CoordinateAngleDTO;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.Relation;
import com.mongodb.BasicDBObject;

import java.awt.geom.Point2D;
import java.util.List;
import java.util.Map;

/**
 * 坐标转换工具
 *
 * @author wallen
 * @date 2024/4/9 18:36
 */
public class CoordinateTransformUtil {
    /**
     * 根据物理角度反向计算导航角度
     *
     * @param sourceAngle
     * @param matrixMap
     * @return
     */
    public static double reTransformAngle(double sourceAngle, MatrixMap matrixMap) {

        if (matrixMap == null
                || matrixMap.getTransform() == null) {
            return sourceAngle;
        }

        try {
            BasicDBObject basicDBObject = matrixMap.getTransform();
            Map           map           = basicDBObject.toMap();
            if (map.containsKey("compensationAngle")) {
                //旋转角度
                sourceAngle = sourceAngle - (Double) map.get("compensationAngle");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return (sourceAngle + 360) % 360;
    }

    /**
     * 根据导航坐标获取转换前的世界坐标
     *
     * @param point     需要转换的点
     * @param matrixMap 地图
     * @return
     */
    public static CoordinateAngleDTO getWorldFromNaviPosition(CoordinateAngleDTO point, MatrixMap matrixMap) {
        return transformPoint(point, matrixMap, 1);
    }

    /**
     * 根据世界坐标获取转换前的导航坐标
     *
     * @param point     需要转换的点
     * @param matrixMap 地图
     * @return
     */
    public static CoordinateAngleDTO getNaviFromWorldPosition(CoordinateAngleDTO point, MatrixMap matrixMap) {
        return transformPoint(point, matrixMap, -1);
    }

    /**
     * 点位转换
     *
     * @param point
     * @param matrixMap
     * @param type      -1 世界坐标转导航坐标，1 导航坐标转世界坐标
     * @return
     */
    public static CoordinateAngleDTO transformPoint(CoordinateAngleDTO point, MatrixMap matrixMap, int type) {
        if (point == null || matrixMap == null
                || matrixMap.getTransform() == null) {
            return point;
        }
        CoordinateAngleDTO move   = new CoordinateAngleDTO(0D, 0D, null);
        CoordinateAngleDTO rotate = new CoordinateAngleDTO(0D, 0D, 0D);

        try {
            BasicDBObject basicDBObject = matrixMap.getTransform();
            Map           map           = basicDBObject.toMap();
            if (map.containsKey("compensationAngle")) {
                //旋转角度
                rotate.setAngle((Double) map.get("compensationAngle") * type);
            }
            if (map.containsKey("compensationOffset")) {
                //偏移xy
                Map compensationOffset = (Map) map.get("compensationOffset");
                move.setX((Double) compensationOffset.get("x") * type);
                move.setY((Double) compensationOffset.get("y") * type);
            }
            if (map.containsKey("rotateAnchor")) {
                //旋转基准点
                Map rotateAnchor = (Map) map.get("rotateAnchor");
                rotate.setX((Double) rotateAnchor.get("x") * type);
                rotate.setY((Double) rotateAnchor.get("y") * type);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (1 == type) {
            return transformFromNaviPoint(point, move, rotate);
        } else {
            return transformFromWorldPoint(point, move, rotate);
        }
    }

    /**
     * 计算给定点P先绕非原点Q旋转theta角度再平移后的新位置
     * 地图保存的转换参数是，导航坐标先平移再旋转，转换为世界坐标
     *
     * @param point  当前点
     * @param rotate 旋转中心点
     * @param move   需要平移的坐标值
     * @return
     */
    private static CoordinateAngleDTO transformFromNaviPoint(CoordinateAngleDTO point, CoordinateAngleDTO move,
                                                             CoordinateAngleDTO rotate) {
        // 转换为复数
        double px = point.getX() - rotate.getX() + move.getX();
        double py = point.getY() - rotate.getY() + move.getY();
        double qx = rotate.getX();
        double qy = rotate.getY();

        // 旋转公式
        double theta    = Math.toRadians(rotate.getAngle());
        double rotatedX = (px * Math.cos(theta) - py * Math.sin(theta)) + qx;
        double rotatedY = (px * Math.sin(theta) + py * Math.cos(theta)) + qy;

        // 设置结果
        CoordinateAngleDTO result = new CoordinateAngleDTO();
        result.setX(rotatedX);
        result.setY(rotatedY);
        result.setAngle((point.getAngle() + rotate.getAngle()) % 360);
        return result;
    }

    /**
     * 计算给定点P先绕非原点Q旋转theta角度再平移后的新位置
     * 地图保存的转换参数是，世界坐标先旋转再平移，转换为导航坐标
     *
     * @param point  当前点
     * @param rotate 旋转中心点
     * @param move   需要平移的坐标值
     * @return
     */
    public static CoordinateAngleDTO transformFromWorldPoint(CoordinateAngleDTO point, CoordinateAngleDTO move,
                                                             CoordinateAngleDTO rotate) {

        // 转换为复数
        double px = point.getX() - rotate.getX();
        double py = point.getY() - rotate.getY();
        double qx = rotate.getX();
        double qy = rotate.getY();

        // 旋转公式
        double theta    = Math.toRadians(rotate.getAngle());
        double rotatedX = (px * Math.cos(theta) - py * Math.sin(theta)) + qx;
        double rotatedY = (px * Math.sin(theta) + py * Math.cos(theta)) + qy;

        // 设置结果
        CoordinateAngleDTO result = new CoordinateAngleDTO();
        result.setX(rotatedX + move.getX());
        result.setY(rotatedY + move.getY());
        result.setAngle((point.getAngle() + rotate.getAngle()) % 360);
        return result;
    }

    /**
     * 获取线的导航角度
     *
     * @param relation
     * @param preNodePosition
     * @param latterNodePosition
     * @param targetStatus       是否是线段终点
     * @param backwardStatus
     * @return
     */
    public static double getLineAngle(Relation relation, NodePosition preNodePosition, NodePosition latterNodePosition,
                                      Boolean targetStatus, boolean backwardStatus) {
        //判断是否倒车行驶,倒退动作或者地图配了倒退按照或逻辑判断
        int compensate = 0;
        if (backwardStatus) {
            compensate = 1;
        } else {
            try {
                if (relation.getAdditional() != null && relation.getAdditional().get("dao") != null
                        && ((Map<?, ?>) relation.getAdditional().get("dao")).get("isBackUp") != null) {
                    if ((Boolean) ((Map<?, ?>) relation.getAdditional().get("dao")).get("isBackUp")) {
                        compensate = 1;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (BasicConstant.LINE_TYPE_BEZIER.equals(relation.getType())) {
            //曲线
            List<Point2D> point2DS = BeUtil.getBezierControlPoint(relation, preNodePosition, latterNodePosition);
            float         t        = 0F;
            if (Boolean.TRUE.equals(targetStatus)) {
                t = 1F;
            }
            return (180 * compensate + BeUtil.getTangentAngle2(point2DS, t) + 360) % 360;
        } else {
            //直线
            double deltaX = latterNodePosition.getX() - preNodePosition.getX();
            double deltaY = latterNodePosition.getY() - preNodePosition.getY();

            double angle = Math.atan2(deltaY, deltaX) * 180 / Math.PI;

            // 转换为0到360度的范围
            return (180 * compensate + angle + 360) % 360;
        }
    }

    public static void main(String[] args) {
        CoordinateAngleDTO point  = new CoordinateAngleDTO(10D, 10D, 90D); // 假设P(10, 10)
        CoordinateAngleDTO move   = new CoordinateAngleDTO(0D, 0D, null);  // 假设旋转中心Q(5, 5)
        CoordinateAngleDTO rotate = new CoordinateAngleDTO(5D, 5D, -90D);  // 假设旋转中心Q(5, 5)

        CoordinateAngleDTO result = transformFromWorldPoint(point, move, rotate);

        System.out.println("原始点: " + point);
        System.out.println("平移坐标: " + move);
        System.out.println("旋转中心: " + rotate);
        System.out.println("旋转后的点: " + result);
    }
}
