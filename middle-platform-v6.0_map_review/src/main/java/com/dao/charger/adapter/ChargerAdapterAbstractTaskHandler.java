package com.dao.charger.adapter;

import com.dao.charger.repository.ChargingRecordRepository;
import com.dao.common.ChargerStatusChangeConstant;
import com.dao.dto.adapter.charger.ChargerStatusChangeDTO;
import com.dao.dto.base.ResultDTO;
import com.dao.entity.charger.Charger;
import com.dao.entity.charger.ChargingRecord;
import com.dao.memory.GlobalMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

/**
 * 充电桩适配器关于任务的抽象类
 * 部分中台需要执行的操作的实现方法
 *
 * @author wallen
 * @date 2022/8/26 13:45
 */
@Slf4j
@Component
public abstract class ChargerAdapterAbstractTaskHandler implements ChargerAdapterTaskHandler{
    @Autowired
    private ChargingRecordRepository chargingRecordRepository;

    @Override
    public ResultDTO handleChargerStatusChange(ChargerStatusChangeDTO statusChangeDTO) {
        if (statusChangeDTO != null && !StringUtils.isEmpty(statusChangeDTO.getChargerId())
                && Objects.equals(statusChangeDTO.getStatusChange(), ChargerStatusChangeConstant.START_CHARGING)) {
            //记录下发开始充电的电压/电流
            Charger charger = GlobalMemory.chargerMap.values().stream()
                    .filter(item -> statusChangeDTO.getChargerId().equals(item.getChargerId())).findFirst().orElse(null);
            if (charger != null) {
                charger.setDistributeElectricity(statusChangeDTO.getElectricity());
                charger.setDistributeVoltage(statusChangeDTO.getVoltage());
                charger.setDistributeTime(LocalDateTime.now());
            }
            //记录充电记录
            if(StringUtils.hasText(statusChangeDTO.getChargerTaskId())) {
                //如果有一条未完成的，更新成完成
                if(GlobalMemory.chargingRecordMap.containsKey(statusChangeDTO.getChargerId())) {
                    ChargingRecord chargingRecord = GlobalMemory.chargingRecordMap.get(statusChangeDTO.getChargerId());
                    chargingRecord.setUpdateTime(LocalDateTime.now());
                    chargingRecordRepository.save(chargingRecord);
                }
                ChargingRecord chargingRecord = new ChargingRecord();
                chargingRecord.setChargerId(statusChangeDTO.getChargerId());
                chargingRecord.setChargerTaskId(statusChangeDTO.getChargerTaskId());
                chargingRecord.setCreateTime(LocalDateTime.now());
                ChargingRecord save = chargingRecordRepository.save(chargingRecord);
                GlobalMemory.chargingRecordMap.put(statusChangeDTO.getChargerId(), save);
            }
        }
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("0");
        return resultDTO;
    }

    @Override
    public ResultDTO updateChargerStatus(String statusChange, String chargerId, Map<String, Object> otherParameters){
        if (!otherParameters.isEmpty() && !StringUtils.isEmpty(chargerId)
                && Objects.equals(statusChange, ChargerStatusChangeConstant.START_CHARGING)) {
            //记录下发开始充电的电压/电流
            Charger charger = GlobalMemory.chargerMap.values().stream()
                    .filter(item -> chargerId.equals(item.getChargerId())).findFirst().orElse(null);
            if (charger != null) {
                charger.setDistributeElectricity(new BigDecimal(otherParameters.get("electricity").toString()));
                charger.setDistributeVoltage(new BigDecimal(otherParameters.get("voltage").toString()));
                charger.setDistributeTime(LocalDateTime.now());
            }
            //记录充电记录
            if(otherParameters.containsKey("chargerTaskId")) {
                //如果有一条未完成的，更新成完成
                if(GlobalMemory.chargingRecordMap.containsKey(chargerId)) {
                    ChargingRecord chargingRecord = GlobalMemory.chargingRecordMap.get(chargerId);
                    chargingRecord.setUpdateTime(LocalDateTime.now());
                    chargingRecordRepository.save(chargingRecord);
                }
                ChargingRecord chargingRecord = new ChargingRecord();
                chargingRecord.setChargerId(chargerId);
                chargingRecord.setChargerTaskId(otherParameters.get("chargerTaskId").toString());
                chargingRecord.setCreateTime(LocalDateTime.now());
                ChargingRecord save = chargingRecordRepository.save(chargingRecord);
                GlobalMemory.chargingRecordMap.put(chargerId, save);
            }
        }
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("0");
        return resultDTO;
    }
}
