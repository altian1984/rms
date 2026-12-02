package com.dao.util.ctu;

/**
 * @author Jie.Tan
 * @date 2025/7/11 17:38
 */
public class RotatedRectangle {

    private double centerX;
    private double centerY;
    private double distToLeft;   // 左边到中心点的垂直距离
    private double distToRight;  // 右边到中心点的垂直距离
    private double distToTop;    // 上边到中心点的垂直距离
    private double distToBottom; // 下边到中心点的垂直距离
    private double angle;        // 旋转角度（弧度制）

    public RotatedRectangle(double centerX, double centerY,
                            double distToLeft, double distToRight,
                            double distToTop, double distToBottom,
                            double angle) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.distToLeft = distToLeft;
        this.distToRight = distToRight;
        this.distToTop = distToTop;
        this.distToBottom = distToBottom;
        this.angle = angle;
    }

    public Point[] calculateVertices() {
        Point[] vertices = new Point[4];
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        // 计算四个边的法向量（考虑旋转角度）
        double leftNormalX = -cos;
        double leftNormalY = -sin;
        double rightNormalX = cos;
        double rightNormalY = sin;
        double topNormalX = -sin;
        double topNormalY = cos;
        double bottomNormalX = sin;
        double bottomNormalY = -cos;

        // 计算四条边的直线方程（ax + by + c = 0）
        double leftC = -centerX * leftNormalX - centerY * leftNormalY - distToLeft;
        double rightC = -centerX * rightNormalX - centerY * rightNormalY - distToRight;
        double topC = -centerX * topNormalX - centerY * topNormalY - distToTop;
        double bottomC = -centerX * bottomNormalX - centerY * bottomNormalY - distToBottom;

        // 计算四条边的交点（顶点）
        vertices[0] = lineIntersection(leftNormalX, leftNormalY, leftC, topNormalX, topNormalY, topC);     // 左上
        vertices[1] = lineIntersection(rightNormalX, rightNormalY, rightC, topNormalX, topNormalY, topC);   // 右上
        vertices[2] = lineIntersection(rightNormalX, rightNormalY, rightC, bottomNormalX, bottomNormalY, bottomC); // 右下
        vertices[3] = lineIntersection(leftNormalX, leftNormalY, leftC, bottomNormalX, bottomNormalY, bottomC);  // 左下

        return vertices;
    }

    private Point lineIntersection(double a1, double b1, double c1,
                                   double a2, double b2, double c2) {
        double det = a1 * b2 - a2 * b1;
        if (det == 0) {
            throw new IllegalArgumentException("两条直线平行，无交点");
        }
        double x = (b1 * c2 - b2 * c1) / det;
        double y = (a2 * c1 - a1 * c2) / det;
        return new Point(x, y);
    }

    public static class Point {
        public double x;
        public double y;

        public Point(double x, double y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public String toString() {
            return "(" + String.format("%.2f", x) + ", " + String.format("%.2f", y) + ")";
        }
    }

    public static void main(String[] args) {
        // 示例：中心在(0,0)，各边距离中心点垂直距离为10，旋转30度的矩形
        double angleInDegrees = 30;
        RotatedRectangle rect = new RotatedRectangle(
                0, 0, 10, 10, 10, 10, Math.toRadians(angleInDegrees)
        );

        Point[] vertices = rect.calculateVertices();
        System.out.println("矩形顶点坐标（角度: " + angleInDegrees + "度）:");
        for (int i = 0; i < vertices.length; i++) {
            System.out.println("顶点" + (i + 1) + ": " + vertices[i]);
        }
    }
}
