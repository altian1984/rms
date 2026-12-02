package com.dao.entity.charger;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 充电桩类型
 *
 * @author: Wallen
 * @date: 2022/5/9 14:09
 */
@Data
public class ChargerAdapterType implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * 唯一编码
     */
    private String code;
    /**
     * 名称
     */
    private String name;
    private String key;
    /**
     * 厂商
     */
    private String manufacturer;
    /**
     * 类型
     */
    private String type;
    /**
     * 连接方式
     */
    private String connectionType;
    /**
     * 最大电流
     */
    private BigDecimal maxElectricity;
    /**
     * 最大电压
     */
    private BigDecimal maxVoltage;
    /**
     * 是否可以添加发现
     */
    private Boolean addDiscovery;
    /**
     * 添加发现的参数
     */
    private Map<String,String> discoveryParameterMap;
}
