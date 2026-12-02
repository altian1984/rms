package com.dao.statistic.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

@Data
@EqualsAndHashCode
public class DashboardVehiclePowerDTO implements Serializable {
	/**
	 * AGV总数量
	 */
	private Integer total = 0;

	/**
	 * 电量为[80-100]的AGV数量
	 */
	private Integer full = 0;

	/**
	 * 电量为[60-80)的AGV数量
	 */
	private Integer good = 0;

	/**
	 * 电量为[30-60)的AGV数量
	 */
	private Integer normal = 0;

	/**
	 * 电量为[20-30)的AGV数量
	 */
	private Integer low = 0;

	/**
	 * 电量为[0-20)的AGV数量
	 */
	private Integer danger = 0;

}
