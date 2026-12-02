package com.dao.mapf.inter;

import com.dao.mapf.pojo.map.Line;

import java.util.List;

/**
 * 生成路径动作
 * @Author Wesley Xiao
 */
public interface ActionBuilderInter {
	/**
	 *   返回当前线路上生成的路径
	 * @param siteId
	 * @param preLine
	 * @param currentLine
	 * @return
	 */
	 List<Action> build(int siteId, String robotId, Line preLine, Line currentLine);

	/**
	 *   返回当前线路上生成的路径
	 * @param taskStepId
	 * @param preLine
	 * @param currentLine
	 * @return
	 */
	List<Action> build(String taskStepId, Line preLine, Line currentLine);
}
