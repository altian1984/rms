package com.dao.util;

import com.dao.dto.base.vda5050.NodePosition;
import com.dao.matrixMap.entity.Relation;
import org.springframework.util.CollectionUtils;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/7/26 10:46 AM
 */
public class BeUtil {

    /**
     * 贝塞尔曲线长度
     *
     * @param point0
     * @param point1
     * @param point2
     * @param point3
     * @return
     */
    public static Number calculateLen(Point2D point0, Point2D point1, Point2D point2, Point2D point3) {
        Number res = 0;
        double cx = 3 * (point1.getX() - point0.getX());
        double bx = 3 * (point2.getX() - point1.getX()) - cx;
        double ax = point3.getX() - point0.getX() - cx - bx;
        double cy = 3 * (point1.getY() - point0.getY());
        double by = 3 * (point2.getY() - point1.getY()) - cy;
        double ay = point3.getY() - point0.getY() - cy - by;
        return res;
    }

    /**
     * 行走的方向
     *
     * @param point2DList
     * @param t
     * @return 弧度
     */
    public static double getTangentAngle(List<Point2D> point2DList, float t) {
        float min = Math.max(t - 0.02f, 0);
        float max = Math.min(t + 0.02f, 1.f);
        Point2D p1 = getPosByT(point2DList, min);
        Point2D p2 = getPosByT(point2DList, max);
        return Math.atan((p2.getY() - p1.getY()) / (p2.getX() - p1.getX()));
    }

    /**
     * 根据t值获取切线角度
     *
     * @param point2DList
     * @param t
     * @return 返回角度
     */
    public static double getTangentAngle2(List<Point2D> point2DList, float t) {
        float min = Math.max(t - 0.02f, 0);
        float max = Math.min(t + 0.02f, 1.f);
        Point2D p1 = getPosByT(point2DList, min);
        Point2D p2 = getPosByT(point2DList, max);
        return BeUtil.calculateAngle(p1, p2);
    }

    public static double calculateAngle(Point2D point1, Point2D point2) {
        // 计算两个点之间的水平和垂直距离
        double deltaX = point2.getX() - point1.getX();
        double deltaY = point2.getY() - point1.getY();

        // 使用反三角函数计算角度
        double angleInRadians = Math.atan2(deltaY, deltaX);
        double angleInDegrees = Math.toDegrees(angleInRadians);

        // 将角度转换为0到360度的范围
        if (angleInDegrees < 0) {
            angleInDegrees += 360;
        }

        return angleInDegrees;
    }

    /**
     * 贝塞尔曲线长度
     *
     * @param point2DList
     * @return
     */
    public static Number getLen(List<Point2D> point2DList) {
        assert point2DList.size() > 1;
        return getLen(point2DList, 30);
    }

    public static Number getLen(List<Point2D> point2DList, int n) {
        assert point2DList.size() > 1;
        Number res = 0;
        Point2D lastPot = point2DList.get(0);
        for (int i = 0; i < n; i++) {
            float t = 1.0f * (i+1) / n;
            Point2D tmp = getPosByT(point2DList, t);
            double xDiff = tmp.getX() - lastPot.getX();
            double yDiff = tmp.getY() - lastPot.getY();
            Number l = Math.pow(Math.pow(xDiff, 2) + Math.pow(yDiff, 2), 0.5);
            res = res.doubleValue() + l.doubleValue();
            lastPot = tmp;
        }
        return res;
    }

    /**
     * 获取当前在贝塞尔曲线上的位置
     *
     * @param point2DList
     * @param t           0-1 路程走了多少
     * @return
     */
    public static Point2D getPosByT(List<Point2D> point2DList, float t) {
        assert t >= 0 && t <= 1;
        int n = point2DList.size() - 1;
        assert n >= 2;
        Point2D point2D = new Point2D.Double();

        double x = 0.f;
        double y = 0.f;
        for (int i = 0; i <= n; i++) {
            Point2D tmpPot = point2DList.get(i);
            double k = num(n, i) * Math.pow(1 - t, n - i) * Math.pow(t, i);
            x += k * tmpPot.getX();
            y += k * tmpPot.getY();
        }
        point2D.setLocation(x, y);
        return point2D;
    }

    public static int num(int n, int i) {
        int denominator = (factorial(i) * factorial(n - i));
        return factorial(n) / denominator;
    }

    public static int factorial(int n) {
        if (n <= 1) {
            return 1;
        }
        return n * factorial(n - 1);
    }

    /**
     * 获取bezier线上控制点
     *
     * @param relation
     * @param preNodePosition
     * @param latterNodePosition
     * @return
     */
    public static List<Point2D> getBezierControlPoint(Relation relation, NodePosition preNodePosition,
                                                      NodePosition latterNodePosition) {
        List<Point2D> controlPoints = new ArrayList<>();
        if (relation != null && !CollectionUtils.isEmpty(relation.getControlPoints())){
            List<Map<String, Integer>> controlPoints1 = relation.getControlPoints();
            if (controlPoints1.get(0).get("x") != preNodePosition.getX().intValue()
                    || controlPoints1.get(0).get("y") != preNodePosition.getY().intValue()){
                controlPoints.add(new Point2D.Double(preNodePosition.getX(), preNodePosition.getY()));
            }
            for (Map<String, Integer> controlPoint : controlPoints1) {
                Point2D controlPos1 = new Point2D.Double(controlPoint.get("x"), controlPoint.get("y"));
                controlPoints.add(controlPos1);
            }
            if (controlPoints1.get(controlPoints1.size() - 1).get("x") != preNodePosition.getX().intValue()
                    || controlPoints1.get(controlPoints1.size() - 1).get("y") != preNodePosition.getY().intValue()){
                controlPoints.add(new Point2D.Double(latterNodePosition.getX(), latterNodePosition.getY()));
            }
        }
        if (CollectionUtils.isEmpty(controlPoints)){
            Point2D startPos = new Point2D.Double(preNodePosition.getX(), preNodePosition.getY());
            controlPoints.add(startPos);
            Point2D endPos = new Point2D.Double(latterNodePosition.getX(), latterNodePosition.getY());
            controlPoints.add(endPos);
        }
        return controlPoints;
    }
}
