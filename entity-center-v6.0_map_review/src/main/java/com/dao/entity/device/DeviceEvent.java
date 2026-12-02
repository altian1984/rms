package com.dao.entity.device;

import lombok.Data;

import java.util.Map;

@Data
public class DeviceEvent {
    private Integer siteId;
    private String deviceId;
    private String deviceActionCode;
    private Map<String,Object> params;
}
