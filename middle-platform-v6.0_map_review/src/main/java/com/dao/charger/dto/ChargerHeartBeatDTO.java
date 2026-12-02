package com.dao.charger.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 心跳包
 *
 * @author wallen
 * @date 20210616
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class ChargerHeartBeatDTO {
    /**
     * 充电桩状态
     */
    private String status;
    /**
     * 电池类型(电池曲线)
     */
    private Integer batteryType;
    /**
     * 充电桩内部温度
     */
    private Integer chargerTemperature;
    /**
     * 当前电流
     */
    private Integer currentElectricity;
    /**
     * 最大充电电流
     */
    private Integer maxChargerElectricity;
    /**
     * 充电桩类型
     */
    private Integer type;
    /**
     * 充电桩ID
     */
    private Integer number;
    /**
     * 设备连接ip
     */
    private String ip;
    /**
     * 设备连接端口
     */
    private Integer port;

    /**
     * 充电桩硬件版本
     */
    private String hardwareVersion;
    /**
     * 充电桩软件版本
     */
    private String softwareVersion;

    private Integer siteId;
    private String clusterIndex;
}
