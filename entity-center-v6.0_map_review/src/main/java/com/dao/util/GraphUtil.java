package com.dao.util;

import com.dao.entity.lock.Point;
import com.dao.entity.lock.TFCell;
import org.springframework.util.StringUtils;

import java.awt.*;
import java.util.Arrays;


/**
 * @author Jie.Tan
 * @date 2024/11/25 14:30
 */
public class GraphUtil {


    public static boolean isHorizontalRectangle(Point[] points) {

        double epsilon = 0.0001; // 误差范围，可根据精度要求调整

        // 计算两两点之间的距离，并排序
        double[] edgeDistances = new double[4];
        double[] diagonalDistances = new double[2];

        for (int i = 0; i < 4; i++) {
            int j = i + 1;
            if (j == 4) {
                j = 0;
            }
            edgeDistances[i] = distance(points[i], points[j]);
        }
        diagonalDistances[0] = distance(points[0], points[2]);
        diagonalDistances[1] = distance(points[1], points[3]);

        // 判断矩形条件：
        // 1. 两条短边相等，两条长边相等
        // 2. 对角线相等
        // 3. 满足勾股定理
        boolean condition1 = (edgeDistances[0] == edgeDistances[2]) && (edgeDistances[1] == edgeDistances[3]);
        boolean condition2 = diagonalDistances[0] == diagonalDistances[1];
        boolean condition3 = (Math.pow(edgeDistances[0], 2) + Math.pow(edgeDistances[1], 2) == Math.pow(diagonalDistances[0], 2)) &&
                                (Math.pow(edgeDistances[2], 2) + Math.pow(edgeDistances[3], 2) == Math.pow(diagonalDistances[1], 2)) ;

        boolean isRect = condition1 && condition2 && condition3;

        double dx = points[1].x - points[0].x;
        double dy = points[1].y - points[0].y;
        // 计算弧度
        double radians = Math.atan2(dy, dx);

        // 转换为角度
        double degrees = Math.toDegrees(radians);


        boolean isRightAngle = Math.abs(degrees - 90) < epsilon;

        return  isRect && isRightAngle;
    }

    // 计算三角形面积
    private static double calculateArea(Point p1, Point p2, Point p3) {
        // 海伦公式
        double a = distance(p1, p2);
        double b = distance(p2, p3);
        double c = distance(p3, p1);
        double s = (a + b + c) / 2;
        return Math.sqrt(s * (s - a) * (s - b) * (s - c));
    }

    // 判断两条线段是否平行
    private static boolean areParallel(Point p1, Point p2, Point p3, Point p4) {
        // 计算两条边的斜率
        double slope1 = calculateSlope(p1, p2);
        double slope2 = calculateSlope(p3, p4);

        // 判断斜率是否相等或都为无穷大
        return (Double.isNaN(slope1) && Double.isNaN(slope2)) || Math.abs(slope1 - slope2) < 0.0001;
    }

    // 计算斜率
    private static double calculateSlope(Point p1, Point p2) {
        if (p2.x - p1.x == 0) {
            return Double.NaN; // 斜率为无穷大
        }
        return (p2.y - p1.y) / (p2.x - p1.x);
    }

    //  计算两点之间的距离
    private static double distance(Point p1, Point p2) {
        return Math.sqrt(Math.pow(p1.x - p2.x, 2) + Math.pow(p1.y - p2.y, 2));
    }

    // 判断两条线段是否垂直
    private static boolean isPerpendicular(Point p1, Point p2, Point p3) {
        // 向量点积为0，则两向量垂直
        double dotProduct = (p2.x - p1.x) * (p3.x - p2.x) + (p2.y - p1.y) * (p3.y - p2.y);
        return Math.abs(dotProduct) < 0.0001;
    }

    // 将Polygon转化为TFCell
    public static TFCell polygonToTFCell(Polygon polygon, String edgeId) {
        int points = polygon.npoints;
        assert points > 0;
        Point[] nodes = new Point[points];
        for (int i = 0; i < points; i++) {
            int x = polygon.xpoints[i];
            int y = polygon.ypoints[i];
            nodes[i] = new Point(x, y);
        }
        TFCell tfCell = new TFCell(nodes);
        if (!StringUtils.isEmpty(edgeId)) {
            tfCell.setEdgeId(edgeId);
        }
        return tfCell;
    }


    public static void main(String[] args) {

        Point p1 = new Point(0,0);
        Point p2 = new Point(0,10);
        Point p3 = new Point(10,10);
        Point p4 = new Point(10,0);

        Point[] points = {p1, p2, p3, p4};

        boolean isRectangle = isHorizontalRectangle(points);
        System.out.println(isRectangle);
    }

}
