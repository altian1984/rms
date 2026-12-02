package com.dao.mapf.pojo.map;


import com.dao.mapf.base.ArrayUnenforcedSet;
import com.dao.matrixMap.entity.Cell;
import lombok.Data;

import java.util.Objects;
import java.util.Set;

/**
 * 车辆行驶的点
 */

@Data
public class Point {

	String id;//使用系统码
	int x;
	int y;
	Set<Line> outLines = new ArrayUnenforcedSet<>(1);
	Set<Line> inLines = new ArrayUnenforcedSet<>(1);
	/*
	关联对象
	 */
	Object ref;

	long time;
	int gScore; // 实际代价分数
	int hScore; // 启发式估计代价分数

	public Point(String id, int x, int y) {
		this.id = id;
		this.x = x;
		this.y = y;
	}

	public Point(Cell cell) {
		this.id = String.valueOf(cell.getLocationId());
		this.x = cell.getX();
		this.y = cell.getY();
	}

	public int f() {
		return gScore + hScore;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		Point point = (Point) o;
		return id.equals(point.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id);
	}

	@Override
	public String toString() {
		return "Point{" +
				"id='" + id + '\'' +
				", x=" + x +
				", y=" + y +
				", outLines=" + outLines +
				", inLines=" + inLines +
				", ref=" + ref +
				'}';
	}
}
