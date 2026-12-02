package com.dao.task.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 定义三种优先级，支持紧急插队的情况，一般情况下用DEFAULT值即可
 * Created by Theo Zhang on 2018/10/29.
 */
@AllArgsConstructor
@Getter
public enum JobPriority {

	/**
	 * 最高优先级
	 */
	MAX(12),

	/**
	 * 高优先级
	 */
	URGENT(9),

	/**
	 * 普通
	 */
	DEFAULT(5),

	/**
	 * 低优先级
	 */
	LOW(0);

	private Integer value;

}
