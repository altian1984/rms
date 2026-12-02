package com.dao.mapf.inter;

import com.dao.entity.lock.LockCell;
import com.dao.mapf.pojo.Agent;
import com.dao.mapf.pojo.map.GraphMap;

import java.util.List;
import java.util.Map;

public interface Mapf {

	/**
	 *
	 * @param agentList AGV代理，包含AGV相关信息
	 * @param actionBuilder 生成动作形状的工厂方法
	 * @param blockPointIDs 临时不可走点
	 * @param blockedLineIDs 临时不可走线
	 * @param pointExtraCost 点上额外cost
	 * @param lineExtraCost  线上额外cost
	 * @param controlShapes 管控区域  TODO LockCell对象不合适
	 * @param configuration 配置
	 */
	public void refresh(List<Agent> agentList, ActionBuilderInter actionBuilder,
                        List<String> blockPointIDs, List<String> blockedLineIDs, Map<String,Double> pointExtraCost,
                        Map<String,Double> lineExtraCost, List<LockCell> controlShapes, Configuration configuration);

	//TODO 提供 查询 例如 当前计算后热度分布，等其他内部过程信息
}
