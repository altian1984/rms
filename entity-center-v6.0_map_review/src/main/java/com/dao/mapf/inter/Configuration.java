package com.dao.mapf.inter;

public interface Configuration {

	/*
	转弯成本
	 */
	double TURN_COEFFICIENT = 10;

	double WAIT_COST = 0.002; //等待成本，用于time step计算成本，0.002表示一秒扣2分，

	//是否按照连续几何形状来判定
	//是否按几何形状判断，false为用点

	int MAX_CBS_PROCESSES = 10;//

}
