package com.dao.charger.service;

import com.dao.dto.base.ResultDTO;
import com.dao.dto.adapter.charger.ChargerAdapterLoginDTO;
import com.dao.dto.adapter.charger.ChargerStatusDTO;

/**
 * 充电服务通用抽象方法
 *
 * @author: Wallen
 * @date: 2022/5/7 10:42
 */
public interface AbstractChargerService {
    /**
     * 注册充电服务
     *
     * @param chargerAdapterLoginDTO
     * @return
     */
    ResultDTO<Object> chargerAdapterRegister(ChargerAdapterLoginDTO chargerAdapterLoginDTO);

    /**
     * 发现充电桩
     *
     * @param chargerStatusDTO
     * @return
     */
    ResultDTO findCharger(ChargerStatusDTO chargerStatusDTO);

    /**
     * 充电桩状态改变
     *
     * @param chargerStatusDTO
     * @return
     */
    ResultDTO changeChargerStatus(ChargerStatusDTO chargerStatusDTO);

    /**
     * 根据chargerId查询绑定的site
     *
     * @param chargerId
     * @return
     */
    Integer getSiteIdByChargerId(String chargerId);

    /**
     * 更新充电任务
     *
     * @param chargerId
     * @param timeType:1进入对接状态时间(充电桩上报对接中),2对接完成时间(充电桩上报对接完成),3开始充电时间(充电桩上报开始充电),
     *                4有充电电流时间（默认电流大于1A为开始放电）,5实际充电结束时间（充电中变为可用）
     * @return
     */
    ResultDTO updateChargingRecord(String chargerId,int timeType);
}
