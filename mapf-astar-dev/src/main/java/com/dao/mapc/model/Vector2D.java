package com.dao.mapc.model;

import com.dao.mapc.type.CollisionType;

/**
 * @author Jie.Tan
 * @date 2025/2/12 10:10
 */
public class Vector2D {

    private double x;
    private double y;

    public Vector2D(double x, double y) {
        this.x = x;
        this.y = y;
    }

    // 向量加法
    public Vector2D add(Vector2D other) {
        return new Vector2D(this.x + other.x, this.y + other.y);
    }

    // 向量减法
    public Vector2D subtract(Vector2D other) {
        return new Vector2D(this.x - other.x, this.y - other.y);
    }

    // 点积
    public double dotProduct(Vector2D other) {
        return this.x * other.x + this.y * other.y;
    }

    // 模长
    public double magnitude() {
        return Math.sqrt(x * x + y * y);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }

    public static double calculateCosTheta(Vector2D v1, Vector2D v2) {
        double dotProduct = v1.dotProduct(v2);
        double magnitudeV1 = v1.magnitude();
        double magnitudeV2 = v2.magnitude();
        double cosTheta = dotProduct / (magnitudeV1 * magnitudeV2);
        return cosTheta;
    }

    public static CollisionType getCollisionType(Vector2D v1, Vector2D v2) {
        double cosTheta = calculateCosTheta(v1, v2);
        if (cosTheta > 0.7071 ) {
            return CollisionType.Same;
        } else if (cosTheta < -0.7071 ) {
            return CollisionType.Opposite;
        } else {
            return CollisionType.Penetration;
        }
    }

    public static void main(String[] args) {
        Vector2D v1 = new Vector2D(1, 2);
        Vector2D v2 = new Vector2D(1, 1);

        Vector2D sum = v1.add(v2);
        System.out.println("Sum: " + sum);

        Vector2D diff = v1.subtract(v2);
        System.out.println("Difference: " + diff);

        double dotProduct = v1.dotProduct(v2);
        System.out.println("Dot Product: " + dotProduct);

        double magnitude1 = v1.magnitude();
        System.out.println("Magnitude of v1: " + magnitude1);

        double cosTheta = Vector2D.calculateCosTheta(v1, v2);
        System.out.println("CosTheta: " + cosTheta);

        CollisionType collisionType = Vector2D.getCollisionType(v1, v2);
        System.out.println("CollisionType: " + collisionType.name());
    }
}
