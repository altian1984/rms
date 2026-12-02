package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * 基础信息
 *
 * @author wallen
 * @date 2022/11/22 15:51
 */
@Data
public class GeneralVehicleBase {
    /**
     * required
     */
    private String version;
    /**
     * required
     */
    private String manufacturer;
    /**
     * required
     */
    private String serialNumber;
    /**
     * 获取topic的中间拼接字符串
     * interfaceName/majorVersion/manufacturer/vehicleCode/topic
     *
     * @return
     */
    public String getMiddleTopic() {
        return "/" + this.getVersion() + "/" + this.getManufacturer() + "/" + this.getSerialNumber() + "/";
    }
}
