package com.dao.mapf.inter;

import com.dao.entity.lock.LockCell;
import lombok.Data;

import java.util.List;

/**
 *动作是机器人运动的最小执行单元
 *  TODO 改成interface
 *
 * @Author Wesley Xiao
 */
@Data
public abstract class Action {

	LockCell lockShape;//TODO  锁格形状，谭杰更新
	/*
	预估动作会占用的时间，单位毫秒ms
	 */
	int opTime;
	/*
	   开始占用的时间窗口
	 */
	int startTimeStep; //这个在路径计算中才能得出
	/*
		结束占用的时间窗口
	*/
	int endTimeStep; //这个在路径计算中才能得出

	long startTime; // 实预测的时间戳，开始时间

	long endTime; // 真实预测的时间戳，结束时间

	boolean isFinished =false;

	List<Action> depActions;// 有干涉的动作，只有等这些动作完成了，才能执行这个动作。 这个值的获取要在A*中，通过算得约束获取。不同CBSNode 的依赖还不一样
    //TODO 添加 actionID ， agentId ， stepStaskID。否则反查问题，不知道哪个action
}
