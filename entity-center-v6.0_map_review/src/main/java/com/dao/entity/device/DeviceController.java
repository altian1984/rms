package com.dao.entity.device;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 设备控制器类
 * 对应界面：控制器管理 & 新建控制器
 */
@Data
public class DeviceController {
    private String id;              // 内部唯一ID
    private String name;            // 控制器名称 (如: 主PLC-01)
    private String code;            // 控制器编码 (如: PLC-M-01)
    private ProtocolType protocol;  // 连接协议 (MODBUS TCP, S7, MQTT等)
    //private ControllerStatus status; // 状态 (ONLINE, OFFLINE)
    private String description;     // 描述

    // 连接协议的具体参数 (IP, Port, SlaveID等)
    private ConnectionConfig connectionConfig;

    // 动作定义列表 (IO映射)
    private List<ActionDefinition> actions;
}