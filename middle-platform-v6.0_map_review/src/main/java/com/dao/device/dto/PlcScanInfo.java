package com.dao.device.dto;

import com.dao.entity.device.connect.ConnectionType;
import lombok.Data;

import java.util.Map;

@Data
public class PlcScanInfo {
    private ConnectionType connectionType;
    private String code;
    private Map<String,Object> params;//当前
    private Integer siteId;
}
