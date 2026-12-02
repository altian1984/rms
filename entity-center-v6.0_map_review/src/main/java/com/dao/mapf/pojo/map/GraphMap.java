package com.dao.mapf.pojo.map;


import com.dao.matrixMap.entity.Relation;
import lombok.Data;
import java.util.LinkedHashMap;
import java.util.Map;


@Data
public class GraphMap {

	Map<String, Point> pointMap = new LinkedHashMap<>();

	public Point findPoint(String pointId){
		return pointMap.get(pointId);
	}
	/**
	 *  添加直线（箭头）
	 * @param source
	 * @param target
	 * @param cost
	 */
	public void addLine(Point source, Point target, Double cost){
		this.addLine(source,target,cost,-1,-1,source.getId()+"_"+target.getId(), LineType.STRAIGHT_LINE,null,null);
	}

	/**
	 * 添加线（箭头）
	 * @param source
	 * @param target
	 * @param lineType
	 * @param cost
	 */
	public void addLine(Point source, Point target, LineType lineType, Double cost){
		this.addLine(source,target,cost, -1, -1,source.getId()+"_"+target.getId(),lineType, null,null);
	}

	/**
	 *  添加线（箭头方向）
	 * @param source
	 * @param target
	 * @param cost
	 * @param startDegree
	 * @param endDegree
	 * @param lineId
	 * @param angleDeviation
	 */
	public void addLine(Point source, Point target, Double cost, int startDegree, int endDegree, String lineId, LineType lineType, Integer angleDeviation, Relation relation){
		Point s = pointMap.get(source.getId());
		if(s == null){
			s = source;
			pointMap.put(s.getId(),s);
		}
		Point t = pointMap.get(target.getId());
		if(t == null){
			t = target;
			pointMap.put(t.getId(),t);
		}
		Line line = new Line(lineId, startDegree, endDegree, s, t,lineType, cost, angleDeviation);
		//TODO 是否需要根据line的ID判断重复添加了 line？
		line.setRef(relation);
		s.getOutLines().add(line);
		t.getInLines().add(line);
	}

	/**
	 * 删除线
	 * @param line
	 */
	public void removeLine(Line line){
		line.getSource().getOutLines().remove(line);
		line.getSource().getInLines().remove(line);
	}

	/**
	 * 是否包含指定点
	 * @param point
	 * @return
	 */
	public boolean containsPoint(Point point){
		return pointMap.containsKey(point.getId());
	}

}
