package com.dao.dto.adapter.charger;

import com.dao.common.ChargerStatusEnum;
import com.dao.dto.base.BaseDTO;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/4/27 7:48 PM
 */
@Data
public class ChargerStatusDTO extends BaseDTO {
    /**
     * 充电桩类型(版本号)
     */
    private Integer type;
    /**
     * 充电桩ID
     */
    private String chargerId;
    /**
     * 设备连接ip
     */
    private String ip;
    /**
     * 设备连接端口
     */
    private Integer port;
    /**
     * 状态：ChargerStatus
     */
    private ChargerStatusEnum chargerStatus;
    /**
     * 电池类型(电池曲线)
     */
    private Integer batteryType;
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
     * 其他字段
     */
    private Map<String, Object> others;

    private String adapterType;

}
