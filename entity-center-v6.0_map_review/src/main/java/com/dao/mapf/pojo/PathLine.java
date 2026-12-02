package com.dao.mapf.pojo;

import com.dao.mapf.inter.Action;
import com.dao.mapf.pojo.map.Line;

import java.util.List;

public abstract class PathLine {
	protected Line line;
	protected List<Action> actions; 	//锁格形状，  不包含起点，只包含线上和终点的形状，TODO 放线上不合适，线是不变的
	protected boolean isFinished = false;
	boolean isFirstLine = false; //是否是起点， 只有起点包含了起点动作
}
