package com.dao.mapf.pojo.map;

import lombok.Data;
import lombok.ToString;

import java.util.Objects;

/**
 * 车辆行驶的线（箭头方向）
 */
@Data
public class Line{
	/*
	两点之间可以有多根线，用唯一id区分
	 */
	String id;
	int startDegreeRange = -1; //车头角度范围
	Integer angleDeviation = null;
	int endDegreeRange = -1;
	double cost = 0.0;  //TODO 增加曲线成本自动叠加。 从车的曲线行走获取曲线成本，不同车，在不同形状用不同cost
    Point source;
	Point target;
	LineType lineType = LineType.STRAIGHT_LINE;  //曲线额外成本

	/*
关联对象
 */
	Object ref;


	public Line(String id, int startDegreeRange, int endDegreeRange, Point source, Point target, LineType lineType, double cost, Integer angleDeviation) {
		this.id = id;
		this.startDegreeRange = startDegreeRange;
		this.angleDeviation = angleDeviation;
		this.endDegreeRange = endDegreeRange;
		this.source = source;
		this.target = target;
		this.cost = cost;
		this.lineType = lineType;
	}

	public Line(Line other) {
		this.id = other.id;
		this.startDegreeRange = other.startDegreeRange;
		this.angleDeviation = other.angleDeviation;
		this.endDegreeRange = other.endDegreeRange;
		this.source = other.source;
		this.target = other.target;
		this.cost = other.cost;
		this.lineType = other.lineType;
	}


	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		Line line = (Line) o;
		return id.equals(line.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id);
	}

	@Override
	public String toString() {
		return "Line{" +
				"id='" + id + '\'' +
				", startDegreeRange=" + startDegreeRange +
				", angleDeviation=" + angleDeviation +
				", endDegreeRange=" + endDegreeRange +
				", cost=" + cost +
				", source=" + source.getId() +
				", target=" + target.getId() +
				", lineType=" + lineType +
				", ref=" + ref +
				'}';
	}
}
