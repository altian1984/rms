package com.dao.webhook.dto;

import com.dao.entity.device.DeviceStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceMessagePushDTO {
    private Integer siteId;

    private DeviceStatus deviceStatus;

    private String deviceId;

    private Map<String,Object> statusMap;

    private long reportTime;//最近上报时间
}
