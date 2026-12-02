package com.dao.entity.device;

import java.util.Map;

public class ConnectionConfig {

    // 基础 TCP 属性 (针对 Modbus TCP / S7)
    private String ipAddress;       // IP 地址
    private Integer port;           // 端口

    // Modbus 专用
    private Integer slaveId;        // 从站 ID

    // 其他扩展参数可以放在 Map 中，或通过子类实现
    private Map<String, Object> extraParams;
}
