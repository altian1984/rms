package com.dao.charger.service;

import com.dao.common.ChargerStatusEnum;
import com.dao.entity.charger.Charger;

/**
 * 充电桩异常处理
 *
 * @author wallen
 * @date 2022/8/30 14:44
 */
public interface AbstractChargerErrorService {
    /**
     * 充电桩异常
     *
     * @param charger
     * @param chargerStatus
     */
    void chargerException(Charger charger, ChargerStatusEnum chargerStatus);
}
