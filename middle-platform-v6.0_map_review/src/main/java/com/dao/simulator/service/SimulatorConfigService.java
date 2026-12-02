package com.dao.simulator.service;

/**
 * @author Wallen
 * @date 2024/9/24 15:57
 */
public interface SimulatorConfigService {
    /**
     * 获取仿真倍速
     *
     * @param siteId
     * @return
     */
    Integer getSpeedValue(Integer siteId);
}
