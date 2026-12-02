package com.dao.dto.adapter.charger;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 登陆
 *
 * @author wallen
 * @date 20210706
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class ChargerLoginDTO {
    /**
     * 充电桩类型
     */
    private Integer type;
    /**
     * 充电桩ID
     */
    private Integer number;
    /**
     * 充电桩硬件版本
     */
    private String hardwareVersion;
    /**
     * 充电桩软件版本
     */
    private String softwareVersion;
    /**
     * 设备连接ip
     */
    private String ip;
    /**
     * 设备连接端口
     */
    private Integer port;

    private Long siteId;
}
