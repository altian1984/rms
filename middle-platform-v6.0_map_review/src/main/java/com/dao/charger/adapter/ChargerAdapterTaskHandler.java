package com.dao.charger.adapter;

import com.dao.common.ChargerStatusChangeConstant;
import com.dao.dto.adapter.charger.ChargerDiscoveryDTO;
import com.dao.dto.adapter.charger.ChargerStatusChangeDTO;
import com.dao.dto.base.ResultDTO;

import java.util.Map;

/**
 * 充电桩适配器关于任务的抽象类
 *
 * @author: Wallen
 * @date: 2022/5/12 10:33
 */
public interface ChargerAdapterTaskHandler {
    /**
     * 发送状态更新命令给充电桩(废弃)
     *
     * @param statusChange
     * @return
     */
    ResultDTO handleChargerStatusChange(ChargerStatusChangeDTO statusChange);

    /**
     * 处理发现充电桩
     *
     * @param chargerDiscovery
     * @return
     */
    ResultDTO handleChargerAddDiscovery(ChargerDiscoveryDTO chargerDiscovery);

    /**
     * 更新充电桩状态
     *
     * @param statusChange 状态更新类型 {@link ChargerStatusChangeConstant}
     * @param chargerId 充电桩id
     * @param otherParameters 其他参数
     * @return
     */
    ResultDTO updateChargerStatus(String statusChange, String chargerId, Map<String, Object> otherParameters);
}
