package com.dao.entity.device;

import lombok.Data;

/**
 * 动作定义 (IO 映射)
 */
@Data
public class ActionDefinition {
    private String actionAlias;     // 动作别名 (e.g. 读取状态)
    private DeviceActionType type;        // 类型: Read / Write
    private RegisterType register;  // 寄存器类型: Holding, Input, Coil, Discrete
    private String address;         // 寄存器地址 (e.g. 40001)
    private String dataType;        // 数据类型: Int16, Boolean, String
    private String bindDeviceId;    // 绑定设备 (下拉框选择的设备)
}
