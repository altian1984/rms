package com.dao.util;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import javax.swing.*;

public class RectangleMovementWithConvexHull extends JPanel {

    // 贝塞尔曲线的控制点
    private Point p0 = new Point(50, 300);  // 起点
    private Point p1 = new Point(200, 100); // 第一个控制点
    private Point p2 = new Point(400, 500); // 第二个控制点
    private Point p3 = new Point(600, 300); // 终点

    // 矩形的尺寸
    private int width = 50;
    private int height = 30;

    // 矩形的旋转角度
    private double angle = 0;

    // 计算贝塞尔曲线的点
    private Point calculateBezierPoint(Point p0, Point p1, Point p2, Point p3, float t) {
        int x = (int) ((1 - t) * (1 - t) * (1 - t) * p0.x + 3 * (1 - t) * (1 - t) * t * p1.x +
                3 * (1 - t) * t * t * p2.x + t * t * t * p3.x);
        int y = (int) ((1 - t) * (1 - t) * (1 - t) * p0.y + 3 * (1 - t) * (1 - t) * t * p1.y +
                3 * (1 - t) * t * t * p2.y + t * t * t * p3.y);
        return new Point(x, y);
    }

    // 计算旋转后的矩形四个角
    private List<Point> getRotatedRectangleCorners(Point center, double angle) {
        List<Point> corners = new ArrayList<>();
        // 矩形的四个角相对于中心点的位置
        Point[] rectCorners = {
                new Point(-width / 2, -height / 2),
                new Point(width / 2, -height / 2),
                new Point(width / 2, height / 2),
                new Point(-width / 2, height / 2)
        };

        // 旋转矩形的每个角
        for (Point p : rectCorners) {
            int x = (int) (center.x + p.x * Math.cos(angle) - p.y * Math.sin(angle));
            int y = (int) (center.y + p.x * Math.sin(angle) + p.y * Math.cos(angle));
            corners.add(new Point(x, y));
        }
        return corners;
    }

    // 使用凸包算法生成包围所有点的多边形
    private Polygon convexHull(List<Point> points) {
        if (points.size() < 3) return new Polygon();

        // 将点按x坐标排序
        points.sort(Comparator.comparingInt(p -> p.x));

        // 下凸包
        List<Point> lower = new ArrayList<>();
        for (Point p : points) {
            while (lower.size() >= 2 && crossProduct(lower.get(lower.size() - 2), lower.get(lower.size() - 1), p) <= 0) {
                lower.remove(lower.size() - 1);
            }
            lower.add(p);
        }

        // 上凸包
        List<Point> upper = new ArrayList<>();
        for (int i = points.size() - 1; i >= 0; i--) {
            Point p = points.get(i);
            while (upper.size() >= 2 && crossProduct(upper.get(upper.size() - 2), upper.get(upper.size() - 1), p) <= 0) {
                upper.remove(upper.size() - 1);
            }
            upper.add(p);
        }

        // 去掉重复的点，合并上下凸包
        lower.remove(lower.size() - 1);
        upper.remove(upper.size() - 1);
        lower.addAll(upper);

        Polygon polygon = new Polygon();
        for (Point p : lower) {
            polygon.addPoint(p.x, p.y);
        }
        return polygon;
    }

    // 计算叉积，用于判断点的方向
    private int crossProduct(Point o, Point a, Point b) {
        return (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x);
    }

    // 绘制占用区域的多边形
    private void drawOccupiedArea(Graphics2D g2d) {
        List<Point> allCorners = new ArrayList<>();

        // 生成路径点并计算矩形的位置
        for (float t = 0; t <= 1; t += 0.05f) {
            // 计算当前贝塞尔路径的点
            Point pathPoint = calculateBezierPoint(p0, p1, p2, p3, t);

            // 计算矩形旋转后的四个角
            List<Point> rotatedCorners = getRotatedRectangleCorners(pathPoint, angle);
            allCorners.addAll(rotatedCorners);

            // 旋转角度逐渐增加
            angle += Math.PI / 180; // 使矩形旋转
        }

        // 生成包围所有点的外包围多边形
        Polygon hull = convexHull(allCorners);

        // 绘制外包围多边形
        g2d.setColor(new Color(0, 255, 0, 100)); // 半透明绿色
        g2d.fill(hull);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        // 设置抗锯齿
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 绘制贝塞尔曲线
        g2d.setColor(Color.BLUE);
        g2d.setStroke(new BasicStroke(2));
        g2d.draw(new CubicCurve2D.Float(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, p3.x, p3.y));

        // 绘制矩形的占用区域（多边形）
        drawOccupiedArea(g2d);
    }

    public static void main(String[] args) {
        // 创建窗口
        JFrame frame = new JFrame("矩形占用区域可视化");
        RectangleMovementWithConvexHull panel = new RectangleMovementWithConvexHull();
        frame.add(panel);
        frame.setSize(800, 600);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }
}
