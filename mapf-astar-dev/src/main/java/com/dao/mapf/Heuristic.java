package com.dao.mapf;

import com.dao.mapf.inter.Configuration;
import com.dao.mapf.pojo.map.Point;

import java.awt.geom.Point2D;

/**
 * A* 启发函数
 * @Author Wesley Xiao
 */
public class Heuristic {
	/**
	 * 获取 启发函数预估cost
	 * @param sourcePoint
	 * @param targetPoint
	 * @return
	 */
	public static double getCostEstimate(Point sourcePoint, Point targetPoint) {
		if (null == sourcePoint || null == targetPoint) {
			if (null == sourcePoint && null == targetPoint) {
				return 0;
			} else {
				return 1;
			}
		}

		double turnCost = 0;
		if (sourcePoint.getX() != targetPoint.getX() && sourcePoint.getY() != sourcePoint.getY()) {
			turnCost = Configuration.TURN_COEFFICIENT;
		}
		//曼哈顿距离
		return Math.abs(sourcePoint.getX() - targetPoint.getX()) + Math.abs(sourcePoint.getY() - targetPoint.getY()) + turnCost;
	}

	public static double getCostEstimate(com.dao.mapc.arithmetic.Point sourcePoint, com.dao.mapc.arithmetic.Point targetPoint) {
		if (null == sourcePoint || null == targetPoint) {
			if (null == sourcePoint && null == targetPoint) {
				return 0;
			} else {
				return 1;
			}
		}

		double turnCost = 0;
		if (sourcePoint.getX() != targetPoint.getX() && sourcePoint.getY() != sourcePoint.getY()) {
			turnCost = Configuration.TURN_COEFFICIENT;
		}
		//曼哈顿距离
		return Math.abs(sourcePoint.getX() - targetPoint.getX()) + Math.abs(sourcePoint.getY() - targetPoint.getY()) + turnCost;
	}

	/**
	 * 曼哈顿距离启发式
	 */
	public static double heuristic(Point a, Point b) {
		if (null == a || null == b) {
			return 0;
		}
		return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
	}

	/**
	 * 曼哈顿距离启发式
	 */
	public static double heuristic(com.dao.mapc.arithmetic.Point a, com.dao.mapc.arithmetic.Point b) {
		if (null == a || null == b) {
			return 0;
		}
		return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
	}

}