package com.dao.charger.vo;

import com.dao.common.ChargerStatusEnum;
import com.dao.entity.charger.Charger;
import com.dao.matrixMap.entity.ChargerCell;
import com.dao.matrixMap.entity.charger.MapCharger;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 充电桩前端展示数据
 *
 * @author wallen
 * @date 2022/6/13 10:22
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChargerVO {
    private String id;
    private String chargerId;

    /**
     * siteId
     */
    private Integer siteId;
    /**
     * 适配器
     */
    private String adapterType;
    /**
     * 充电桩类型
     */
    private Integer type;
    private LocalDateTime lastTime;
    private LocalDateTime addTime;

    /**
     * 电池类型
     */
    private Integer batteryType;
    /**
     * 状态：ChargerStatus
     */
    private ChargerStatusEnum chargerStatus;
    /**
     * 合并的状态：ChargerStatus
     */
    private ChargerStatusEnum chargerMergeStatus;
    /**
     * 充电桩内部温度
     */
    private Integer temperature;
    /**
     * 当前电流
     */
    private BigDecimal currentElectricity;
    /**
     * 当前电压
     */
    private BigDecimal currentVoltage;
    /**
     * 设备连接ip
     */
    private String ip;
    /**
     * 设备连接端口
     */
    private Integer port;

    private Map<String, Object> otherProperties = new HashMap<>();
    /**
     * 是否可用
     */
    private Boolean disabled = true;
    /**
     * 是否离线
     */
    private Boolean offlineStatus = false;
    /**
     * 是否注册
     */
    private Boolean register = false;
    /**
     * 绑定的地图充电桩code
     */
    private String mapChargerCode;
    /**
     * 充电点位列表
     */
    private List<ChargerCell> chargingCells;

    /**
     * 开始充电下发的充电电流
     */
    private BigDecimal distributeElectricity;
    /**
     * 开始充电下发的充电电压
     */
    private BigDecimal distributeVoltage;
    /**
     * 开始充电下发时间
     */
    private LocalDateTime distributeTime;
    /**
     * 绑定的小车ID
     */
    private String vehicleCode;
    /**
     * 充电次数
     */
    private Long chargingRecordCount;
    /**
     * 故障次数
     */
    private Long errorCount;
    /**
     * 对接失败后重试的次数
     */
    private Long retryCount;

    //分组 当前储位属于哪个分组(前端用)
    private List<String> groupNames;

    /**
     * PO转VO
     *
     * @param charger
     * @param mapChargerMap
     * @return
     */
    public static ChargerVO transferPO2VO(Charger charger, Map<String, MapCharger> mapChargerMap) {
        ChargerVO chargerVO = new ChargerVO();
        BeanUtils.copyProperties(charger, chargerVO);
        if (!StringUtils.isEmpty(charger.getMapChargerCode())) {
            MapCharger mapCharger = mapChargerMap.get(charger.getMapChargerCode());
            if (null != mapCharger) {
                chargerVO.setChargingCells(mapCharger.getChargingCells());
            }
        }
        chargerVO.setChargerMergeStatus(charger.getMergeStatus());
        return chargerVO;
    }
}
