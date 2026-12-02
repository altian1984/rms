package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * 解析mqtt topic name的信息
 * interfaceName/majorVersion/manufacturer/vehicleCode/topic
 *
 * @author wallen
 * @date 2022/11/22 15:10
 */
@Data
public class GeneralMqttTopicName {
    private String interfaceName;
    private String version;
    private String manufacturer;
    private String serialNumber;
    private String topic;
}
